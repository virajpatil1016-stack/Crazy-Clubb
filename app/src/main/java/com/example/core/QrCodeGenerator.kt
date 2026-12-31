package com.example.core

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Byte mode, ECC Level L, Versions 1..4).
 * Encodes up to 78 UTF-8 bytes into a scannable square Boolean matrix without external deps.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenters: IntArray
    )

    private val specs = listOf(
        VersionSpec(1, 21, 19, 7, intArrayOf()),
        VersionSpec(2, 25, 34, 10, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, intArrayOf(6, 26)),
    )

    // Precomputed format info bits for ECC Level L (01) and Mask 0 (000) -> 0x77C4
    private const val FORMAT_INFO_L_MASK0 = 0x77C4

    // GF(256) exp/log tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun computeReedSolomon(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val remainder = IntArray(ecLen)
        for (b in data) {
            val factor = b xor remainder[0]
            System.arraycopy(remainder, 1, remainder, 0, ecLen - 1)
            remainder[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                remainder[j] = remainder[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return remainder
    }

    fun encode(content: String): Array<BooleanArray> {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val bytes = if (rawBytes.size > 78) rawBytes.copyOf(78) else rawBytes
        val spec = specs.firstOrNull { bytes.size <= it.dataCodewords - 2 } ?: specs.last()

        // Build bitstream: mode (0100), byte count (8 bits), data, terminator, padding
        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value shr i) and 1)
        }

        appendBits(0b0100, 4) // Byte mode
        appendBits(bytes.size, 8)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)

        val capacityBits = spec.dataCodewords * 8
        val terminatorLen = minOf(4, capacityBits - bits.size)
        appendBits(0, terminatorLen)
        while (bits.size % 8 != 0) bits.add(0)

        val dataCodewords = IntArray(spec.dataCodewords)
        var idx = 0
        var bitPos = 0
        while (bitPos < bits.size && idx < dataCodewords.size) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[bitPos++]
            }
            dataCodewords[idx++] = v
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        var p = 0
        while (idx < dataCodewords.size) {
            dataCodewords[idx++] = padBytes[p % 2]
            p++
        }

        val ecCodewords = computeReedSolomon(dataCodewords, spec.ecCodewords)
        val allCodewords = IntArray(dataCodewords.size + ecCodewords.size)
        System.arraycopy(dataCodewords, 0, allCodewords, 0, dataCodewords.size)
        System.arraycopy(ecCodewords, 0, allCodewords, dataCodewords.size, ecCodewords.size)

        val size = spec.size
        val matrix = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun setModule(r: Int, c: Int, dark: Boolean, isFunc: Boolean = true) {
            if (r in 0 until size && c in 0 until size) {
                matrix[r][c] = dark
                if (isFunc) reserved[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until size || cc !in 0 until size) continue
                    val dark = r in 0..6 && c in 0..6 && (
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    )
                    setModule(rr, cc, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setModule(6, i, dark)
            setModule(i, 6, dark)
        }

        // Alignment patterns (Versions 2+)
        for (ar in spec.alignmentCenters) {
            for (ac in spec.alignmentCenters) {
                val overlapsFinder =
                    (ar == 6 && ac == 6) ||
                        (ar == 6 && ac == size - 7) ||
                        (ar == size - 7 && ac == 6)
                if (overlapsFinder) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setModule(ar + dr, ac + dc, dist != 1)
                    }
                }
            }
        }

        // Dark module
        setModule(size - 8, 8, true)

        // Reserve format info strips
        for (i in 0..8) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in 0..7) {
            reserved[8][size - 1 - i] = true
            reserved[size - 1 - i][8] = true
        }

        // Place data bits in zig-zag columns
        var byteIdx = 0
        var bitInByte = 7
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col-- // Skip vertical timing column
            for (step in 0 until size) {
                val row = if (upward) size - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!reserved[row][c]) {
                        val rawBit = if (byteIdx < allCodewords.size) {
                            (allCodewords[byteIdx] shr bitInByte) and 1
                        } else 0
                        bitInByte--
                        if (bitInByte < 0) {
                            bitInByte = 7
                            byteIdx++
                        }
                        // Mask 0: (row + col) % 2 == 0
                        val masked = if ((row + c) % 2 == 0) rawBit xor 1 else rawBit
                        matrix[row][c] = masked == 1
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Write format information bits (ECC L, Mask 0)
        for (i in 0..14) {
            val dark = ((FORMAT_INFO_L_MASK0 shr i) and 1) == 1
            // Top-left & bottom-left vertical
            when {
                i < 6 -> matrix[i][8] = dark
                i < 8 -> matrix[i + 1][8] = dark
                else -> matrix[size - 15 + i][8] = dark
            }
            // Top-right & top-left horizontal
            when {
                i < 8 -> matrix[8][size - 1 - i] = dark
                i < 9 -> matrix[8][15 - i] = dark
                else -> matrix[8][14 - i] = dark
            }
        }

        return matrix
    }
}
