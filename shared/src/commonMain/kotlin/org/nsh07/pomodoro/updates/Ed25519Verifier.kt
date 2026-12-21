/*
 * Copyright (c) 2026 Haoke Tools Community Contributors
 *
 * This file is part of Tomato - a minimalist pomodoro timer for Android.
 *
 * Tomato is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * Tomato is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Tomato.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package org.nsh07.pomodoro.updates

import java.math.BigInteger
import java.security.MessageDigest

/**
 * Self-contained pure-Kotlin RFC 8032 Ed25519 signature verifier.
 * Zero external cryptography library dependencies; works identically on Android API 26+ and JVM.
 */
object Ed25519Verifier {
    const val ALGORITHM_NAME = "Ed25519"

    private val TWO = BigInteger.valueOf(2)
    private val P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    private val L = BigInteger.ONE.shiftLeft(252)
        .add(BigInteger("27742317777372353535851937790883648493"))
    private val D = BigInteger.valueOf(-121665)
        .multiply(BigInteger.valueOf(121666).modInverse(P))
        .mod(P)
    private val TWO_D = D.multiply(TWO).mod(P)
    private val P_MINUS_5_DIV_8 = P.subtract(BigInteger.valueOf(5)).shiftRight(3)
    private val SQRT_MINUS_1 = TWO.modPow(P.subtract(BigInteger.ONE).shiftRight(2), P)

    private val BX = BigInteger("15112221349535400772501151409588531511454012693041857206046113283949847762202")
    private val BY = BigInteger("46316835694926478169428394003475163141307993866256225615783033603165251855960")

    private data class ExtPoint(
        val x: BigInteger,
        val y: BigInteger,
        val z: BigInteger,
        val t: BigInteger
    )

    private val IDENTITY = ExtPoint(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO)
    private val BASE_POINT = ExtPoint(BX, BY, BigInteger.ONE, BX.multiply(BY).mod(P))

    fun verify(message: ByteArray, signature: ByteArray, publicKey: ByteArray): Boolean {
        if (signature.size != 64 || publicKey.size != 32) return false
        val rBytes = signature.copyOfRange(0, 32)
        val sBytes = signature.copyOfRange(32, 64)

        val s = fromLittleEndian(sBytes)
        if (s < BigInteger.ZERO || s >= L) return false

        val pointA = decodePoint(publicKey) ?: return false
        val pointR = decodePoint(rBytes) ?: return false

        val digest = MessageDigest.getInstance("SHA-512")
        digest.update(rBytes)
        digest.update(publicKey)
        digest.update(message)
        val h = fromLittleEndian(digest.digest()).mod(L)

        val left = scalarMultiply(BASE_POINT, s)
        val right = addPoints(pointR, scalarMultiply(pointA, h))
        return pointsEqual(left, right)
    }

    private fun decodePoint(encoded: ByteArray): ExtPoint? {
        if (encoded.size != 32) return null
        val signBit = (encoded[31].toInt() ushr 7) and 1
        val yBytes = encoded.copyOf()
        yBytes[31] = (yBytes[31].toInt() and 0x7F).toByte()
        val y = fromLittleEndian(yBytes)
        if (y >= P) return null

        val y2 = y.multiply(y).mod(P)
        val u = y2.subtract(BigInteger.ONE).mod(P)
        val v = D.multiply(y2).add(BigInteger.ONE).mod(P)
        if (v == BigInteger.ZERO) return null

        val v3 = v.multiply(v).mod(P).multiply(v).mod(P)
        val v7 = v3.multiply(v3).mod(P).multiply(v).mod(P)
        val uv7 = u.multiply(v7).mod(P)
        var x = u.multiply(v3).mod(P).multiply(uv7.modPow(P_MINUS_5_DIV_8, P)).mod(P)

        val vx2 = v.multiply(x).mod(P).multiply(x).mod(P)
        if (vx2 != u) {
            val negU = P.subtract(u).mod(P)
            if (vx2 == negU) {
                x = x.multiply(SQRT_MINUS_1).mod(P)
            } else {
                return null
            }
        }

        if (x == BigInteger.ZERO && signBit == 1) return null
        val isOdd = if (x.testBit(0)) 1 else 0
        if (isOdd != signBit) {
            x = P.subtract(x).mod(P)
        }
        return ExtPoint(x, y, BigInteger.ONE, x.multiply(y).mod(P))
    }

    private fun addPoints(p1: ExtPoint, p2: ExtPoint): ExtPoint {
        val a = p1.y.subtract(p1.x).mod(P).multiply(p2.y.subtract(p2.x).mod(P)).mod(P)
        val b = p1.y.add(p1.x).mod(P).multiply(p2.y.add(p2.x).mod(P)).mod(P)
        val c = TWO_D.multiply(p1.t).mod(P).multiply(p2.t).mod(P)
        val d = TWO.multiply(p1.z).mod(P).multiply(p2.z).mod(P)
        val e = b.subtract(a).mod(P)
        val f = d.subtract(c).mod(P)
        val g = d.add(c).mod(P)
        val h = b.add(a).mod(P)
        val x3 = e.multiply(f).mod(P)
        val y3 = g.multiply(h).mod(P)
        val t3 = e.multiply(h).mod(P)
        val z3 = f.multiply(g).mod(P)
        return ExtPoint(x3, y3, z3, t3)
    }

    private fun scalarMultiply(base: ExtPoint, scalar: BigInteger): ExtPoint {
        var result = IDENTITY
        var addend = base
        var k = scalar
        while (k > BigInteger.ZERO) {
            if (k.testBit(0)) {
                result = addPoints(result, addend)
            }
            addend = addPoints(addend, addend)
            k = k.shiftRight(1)
        }
        return result
    }

    private fun pointsEqual(p1: ExtPoint, p2: ExtPoint): Boolean {
        val xEq = p1.x.multiply(p2.z).mod(P) == p2.x.multiply(p1.z).mod(P)
        val yEq = p1.y.multiply(p2.z).mod(P) == p2.y.multiply(p1.z).mod(P)
        return xEq && yEq
    }

    private fun fromLittleEndian(bytes: ByteArray): BigInteger {
        val reversed = ByteArray(bytes.size)
        for (i in bytes.indices) {
            reversed[i] = bytes[bytes.size - 1 - i]
        }
        return BigInteger(1, reversed)
    }
}
