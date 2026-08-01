package com.aparna.knitrowcounter.pattern

/**
 * One line-level text run on a PDF page. Coordinates are in PDF points (1pt = 1/72in), origin
 * bottom-left - matches dev.nucleusframework.pdfium's PageTextLayout coordinate space, so no
 * conversion is needed when overlaying onto a page rendered at renderScale = 1f.
 */
data class TextLine(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)
