package com.aparna.knitrowcounter.pattern

import com.aparna.knitrowcounter.data.RowMapping

/**
 * Matches a written-instruction row marker at the start of a text line: "Row 12:", "Rows 3-5:",
 * "Rnd 7", "Round 3 (RS):", and the bare abbreviated form "R1:"/"R12" some patterns use. Only the
 * first number of a range is captured here - a counter maps to one line, and a "Rows 3-5" block is
 * where row 3 (and 4, and 5) live; see [EXTRA_ROW_TOKEN] below for how 3 and 5 (or any comma-
 * separated extra row numbers) still get their own mapping.
 *
 * The bare-`R` branch (`R(?=\d)`) requires a digit immediately after `R` with no separator, so it
 * doesn't false-positive on "RS" (right-side) or "Rep" (repeat) - both have a letter, not a digit,
 * right after the `R`.
 */
private val LEADING_MARKER = Regex(
    """^\s*(?:R(?:ow|nd|ound)s?\.?\s*|R(?=\d))(\d+)(?:\s*[-–]\s*\d+)?""",
    RegexOption.IGNORE_CASE,
)

/**
 * Matches one more ", N" or ", N-M" row token immediately following [LEADING_MARKER] (or a
 * previous match of this same pattern) - the ", 3, 5" in "Row 1, 3, 5: k2, p2" or the ", 8" in
 * "Rows 1-5, 8:". Anchored via [Regex.matchAt] at an exact index rather than `^`/`\G`, so it only
 * matches immediately where the previous token left off, not anywhere later in the line (which
 * would otherwise also match unrelated comma-separated numbers deeper in the instructions).
 */
private val EXTRA_ROW_TOKEN = Regex("""\s*,\s*(\d+)(?:\s*[-–]\s*\d+)?""")

/**
 * Scans one page's [TextLine]s for row markers and builds [RowMapping] rows - one per distinct row
 * number found on a line, including any comma-separated extras after the leading marker. Returns
 * an empty list if no markers are found - the caller (D4/D5 UI) falls through to the chart-grid
 * path in that case, since a chart-only or image-only page has no row text at all.
 */
fun detectRowMappings(assetId: Long, page: Int, lines: List<TextLine>): List<RowMapping> =
    lines.flatMap { line ->
        val leading = LEADING_MARKER.find(line.text) ?: return@flatMap emptyList<RowMapping>()
        val rowNumbers = LinkedHashSet<Int>()
        leading.groupValues[1].toIntOrNull()?.let { rowNumbers += it }

        var searchStart = leading.range.last + 1
        while (searchStart <= line.text.length) {
            val extra = EXTRA_ROW_TOKEN.matchAt(line.text, searchStart) ?: break
            extra.groupValues[1].toIntOrNull()?.let { rowNumbers += it }
            searchStart = extra.range.last + 1
        }

        rowNumbers.map { rowNumber ->
            RowMapping(
                assetId = assetId,
                page = page,
                rowNumber = rowNumber,
                lineRectTop = line.top,
                lineRectBottom = line.bottom,
            )
        }
    }
