package com.aparna.knitrowcounter.pattern

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.abs

data class DetectedGrid(val topPx: Float, val bottomPx: Float, val rowCount: Int)

/**
 * Hand-written grid detector for knitting charts (lace/cable/colorwork), operating on a decoded
 * bitmap. No CV library exists for Kotlin Multiplatform, so this is deliberately the simplest
 * thing that can work on a plain ruled grid, per the user's decision 3:
 *
 * 1. Per-scanline dark-pixel fraction (a cheap proxy for grayscale + binarize + horizontal
 *    projection profile).
 * 2. Keep scanlines above a threshold derived from the profile's own peak, and collapse runs of
 *    consecutive dark rows into one peak (a ruled gridline is a few px thick, not one px).
 * 3. Reject the result unless peak-to-peak spacing is near-uniform - that's what separates a real
 *    grid from body text, which also produces periodic peaks but with irregular line spacing and
 *    much wider bands.
 *
 * Returns null rather than a low-confidence guess - manual correction (mandatory per the user's
 * decision, not optional) is the only fallback, since charts vary too much for any single
 * heuristic: shaded no-stitch cells, thick repeat-boundary lines, borderless charts, colorwork
 * with no gridlines at all.
 */
fun detectChartGrid(
    bitmap: ImageBitmap,
    darkThreshold: Float = 0.5f,
    spacingTolerance: Float = 0.25f,
): DetectedGrid? {
    val pixels = bitmap.toPixelMap()
    val width = pixels.width
    val height = pixels.height
    if (width < 4 || height < 4) return null

    val darkFraction = FloatArray(height)
    for (y in 0 until height) {
        var darkCount = 0
        for (x in 0 until width) {
            val c = pixels[x, y]
            val luminance = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
            if (luminance < darkThreshold) darkCount++
        }
        darkFraction[y] = darkCount.toFloat() / width
    }

    val peak = darkFraction.maxOrNull() ?: return null
    if (peak <= 0f) return null
    val peakThreshold = (peak * 0.6f).coerceAtLeast(0.15f)
    val aboveThreshold = darkFraction.indices.filter { darkFraction[it] >= peakThreshold }
    if (aboveThreshold.isEmpty()) return null

    val peaks = mutableListOf<Int>()
    var i = 0
    while (i < aboveThreshold.size) {
        var j = i
        while (j + 1 < aboveThreshold.size && aboveThreshold[j + 1] == aboveThreshold[j] + 1) j++
        peaks += (aboveThreshold[i] + aboveThreshold[j]) / 2
        i = j + 1
    }
    // Need at least 2 gaps to judge whether spacing is uniform.
    if (peaks.size < 3) return null

    val spacings = peaks.zipWithNext { a, b -> (b - a).toFloat() }
    val meanSpacing = spacings.average().toFloat()
    if (meanSpacing <= 0f) return null
    val uniform = spacings.all { abs(it - meanSpacing) / meanSpacing <= spacingTolerance }
    if (!uniform) return null

    return DetectedGrid(
        topPx = peaks.first().toFloat(),
        bottomPx = peaks.last().toFloat(),
        rowCount = peaks.size - 1,
    )
}
