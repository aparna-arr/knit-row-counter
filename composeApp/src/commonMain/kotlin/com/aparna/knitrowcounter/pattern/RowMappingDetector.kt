package com.aparna.knitrowcounter.pattern

import com.aparna.knitrowcounter.data.RowMapping

/**
 * Matches written-instruction row markers at the start of a text line, e.g.
 * "Row 12:", "Rows 3-5:", "Rnd 7", "Round 3 (RS):". Only the first number of a range is used -
 * a counter maps to one line, and a "Rows 3-5" block is where row 3 (and 4, and 5) live.
 */
private val ROW_MARKER = Regex(
    """^\s*R(?:ow|nd|ound)s?\.?\s*(\d+)(?:\s*[-–]\s*\d+)?\s*[:.)]?""",
    RegexOption.IGNORE_CASE,
)

/**
 * Scans one page's [TextLine]s for row markers and builds [RowMapping] rows. Returns an empty
 * list if no markers are found - the caller (D4/D5 UI) falls through to the chart-grid path in
 * that case, since a chart-only or image-only page has no row text at all.
 */
fun detectRowMappings(assetId: Long, page: Int, lines: List<TextLine>): List<RowMapping> =
    lines.mapNotNull { line ->
        val match = ROW_MARKER.find(line.text) ?: return@mapNotNull null
        val rowNumber = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
        RowMapping(
            assetId = assetId,
            page = page,
            rowNumber = rowNumber,
            lineRectTop = line.top,
            lineRectBottom = line.bottom,
        )
    }
