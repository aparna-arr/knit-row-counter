package com.aparna.knitrowcounter.pattern

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Decodes PNG/JPEG bytes (a user-imported chart screenshot) into a Compose [ImageBitmap]. Unlike
 * PDF rendering (see docs/pattern-rendering.md), this genuinely needs a platform decoder - Compose
 * Multiplatform's `ImageBitmap` has no commonMain byte-decode constructor.
 */
expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap
