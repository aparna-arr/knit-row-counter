package com.aparna.knitrowcounter.pattern

import androidx.compose.ui.graphics.ImageBitmap

// Deferred with the rest of iOS (see CLAUDE.md "Open decisions") - keeps
// :composeApp:compileKotlinIosSimulatorArm64 passing without a real decoder.
actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap =
    throw NotImplementedError("Chart screenshot import not yet implemented on iOS")
