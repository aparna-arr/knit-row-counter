package com.aparna.knitrowcounter.data

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/** Android needs a `Context` to locate app storage; iOS uses `NSDocumentDirectory` — same split
 * as [DatabaseBuilderFactory] / [DataStoreFactory]. */
expect class AppStorageDirFactory {
    fun patternsDir(): Path
}

/** Downloaded Ravelry PDFs and cached project photos (Phase D2/D3). Plain files, not DB blobs —
 * PatternAsset.localPath / Project.photoPath point at what this writes. */
class PatternFileStore(private val dirFactory: AppStorageDirFactory) {
    private val fileSystem = FileSystem.SYSTEM

    fun save(bytes: ByteArray, filename: String): String {
        val dir = dirFactory.patternsDir()
        fileSystem.createDirectories(dir)
        val path = dir / filename
        fileSystem.write(path) { write(bytes) }
        return path.toString()
    }

    /** Reads back a file previously written by [save] (or any absolute path), e.g. a
     * [com.aparna.knitrowcounter.data.PatternAsset.localPath] for handing to a PDF/image reader. */
    fun read(path: String): ByteArray = fileSystem.read(path.toPath()) { readByteArray() }
}
