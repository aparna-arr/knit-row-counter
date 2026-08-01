package com.aparna.knitrowcounter.data

import android.content.Context
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File

actual class AppStorageDirFactory(private val context: Context) {
    actual fun patternsDir(): Path =
        File(context.applicationContext.filesDir, "patterns").toOkioPath()
}
