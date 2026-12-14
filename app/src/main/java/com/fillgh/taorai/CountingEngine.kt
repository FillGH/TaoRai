package com.fillgh.taorai

import kotlin.math.*

/** Experimental bright-ridge detector. No inference of physical thickness or probability.
 *  Requires a visible, regularly spaced, nearly axis-aligned stack, and abstains on ambiguity.
 *  Thresholds are engineering defaults, not field calibrated.
 */
object CountingEngine {
    data class Mark(val x: Float, val y: Float)
    data class Result(val marks: List<Mark>, val score: Int)
    private data class Axis(val positions: List<Int>, val score: Int)
    fun analyze(size: Int, pixels: IntArray): Result? {
        if (size < 64 || pixels.size != size * size) return null
        fun luminance(c: Int): Double =
            (((c shr 16) and 255) * 0.299 + ((c shr 8) and 255) * 0.587 + (c and 255) * 0.114)
        fun axis(vertical: Boolean): Axis? {
            // Five separated strips, each averaged across 17 sample lines.
            val profiles = (0..4).map { strip ->
                val center = size * (strip + 2) / 8
                DoubleArray(size) { i ->
                    var total = 0.0
                    for (j in -8..8) {
                        val cross = (center + j * max(1, size / 240)).coerceIn(0, size - 1)
                        total += luminance(pixels[if (vertical) cross * size + i else i * size + cross])
                    }
                    total / 17.0
                }
            }
            val perStrip = profiles.map { peaks(it) ?: return null }
            val n = perStrip[2].size
            if (n !in 3..200 || perStrip.any { it.size != n }) return null
            val positions = perStrip[2]
            val gaps = positions.zipWithNext { a,b -> (b-a).toDouble() }
            val pitch = median(gaps)
            if (pitch < 5.0) return null
            val spread = median(gaps.map { abs(it - pitch) }) / pitch
            if (spread > .22 || gaps.any { it < pitch * .48 || it > pitch * 1.8 }) return null
            // Corresponding peaks must agree across the image; otherwise reject skew/occlusion.
            val shifts = perStrip.flatMap { p -> p.indices.map { abs(p[it] - positions[it]).toDouble() } }
            val shift = shifts.maxOrNull() ?: return null
            if (shift > max(2.0, pitch * .30)) return null
            // Reject potential clipping: no complete band can be inferred at a cropped boundary.
            if (positions.first() < pitch * .40 || size - 1 - positions.last() < pitch * .40) return null
            val contrast = median(profiles.map { p ->
                val sorted = p.sorted()
                sorted[(size * .90).toInt()] - sorted[(size * .10).toInt()]
            })
            if (contrast < 18) return null
            // Evidence index, deliberately not a calibrated probability.
            val score = (40.0 + min(20.0, contrast / 4.0) +
                12.0 * (1.0 - spread / .22).coerceIn(0.0,1.0) +
                8.0 * (1.0 - shift / max(2.0,pitch*.30)).coerceIn(0.0,1.0)).roundToInt().coerceIn(0,80)
            return Axis(positions, score)
        }
        val vertical = axis(true)
        val horizontal = axis(false)
        // Conflicting orientations are ambiguous. Never average counts.
        if ((vertical == null) == (horizontal == null)) return null
        val a = vertical ?: horizontal ?: return null
        return Result(a.positions.map { p ->
            if (vertical != null) Mark(p.toFloat(), size / 2f) else Mark(size / 2f, p.toFloat())
        }, a.score)
    }
    private fun median(x: List<Double>): Double {
        val s = x.sorted()
        val m = s.size/2
        return if (s.size % 2 == 0) (s[m-1]+s[m])/2 else s[m]
    }
    private fun peaks(raw: DoubleArray): List<Int>? {
        val n = raw.size
        val sm = DoubleArray(n) { i ->
            (raw[max(0,i-1)] + 2*raw[i] + raw[min(n-1,i+1)])/4
        }
        val sorted = sm.sorted()
        val range = sorted[(n*.90).toInt()] - sorted[(n*.10).toInt()]
        if (range < 18) return null
        val threshold = max(8.0, range*.18)
        val radius = max(6, n/70)
        val candidates = mutableListOf<Pair<Int,Double>>()
        var i = 2
        while (i < n-2) {
            if (sm[i] > sm[i-1] && sm[i] >= sm[i+1]) {
                var end = i
                while (end+1 < n-1 && abs(sm[end+1]-sm[i]) < .001) end++
                if (end+1 < n && sm[end] > sm[end+1]) {
                    val p = (i+end)/2
                    val l = (max(0,p-radius) until p).minOf { sm[it] }
                    val r = (p+1..min(n-1,p+radius)).minOf { sm[it] }
                    val prominence = sm[p] - max(l,r)
                    if (prominence >= threshold) candidates.add(p to prominence)
                }
                i = end
            }
            i++
        }
        // Suppress near-duplicate peaks without assuming two edges per sheet.
        val selected = mutableListOf<Int>()
        for ((p,_) in candidates.sortedByDescending { it.second }) {
            if (selected.none { abs(it-p) < 4 }) selected.add(p)
            if (selected.size > 200) return null
        }
        return selected.sorted().takeIf { it.size >= 3 }
    }
}
