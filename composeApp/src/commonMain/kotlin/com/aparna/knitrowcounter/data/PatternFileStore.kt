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

    /** All current callers pass app-generated names (e.g. `pattern-$id.pdf`), never a user- or
     * server-derived string - but that's caller discipline, not an enforced contract. Reject
     * anything that could escape [AppStorageDirFactory.patternsDir] (path separators, `..`, a
     * leading `/`) here so a future caller can't accidentally turn this into a path traversal. */
    fun save(bytes: ByteArray, filename: String): String {
        require(filename.isNotBlank() && filename != "." && filename != ".." &&
            !filename.contains('/') && !filename.contains('\\')) {
            "Invalid pattern filename: $filename"
        }
        val dir = dirFactory.patternsDir()
        fileSystem.createDirectories(dir)
        val path = dir / filename
        fileSystem.write(path) { write(bytes) }
        return path.toString()
    }

    /** Reads back a file previously written by [save] (or any absolute path), e.g. a
     * [com.aparna.knitrowcounter.data.PatternAsset.localPath] for handing to a PDF/image reader. */
    fun read(path: String): ByteArray = fileSystem.read(path.toPath()) { readByteArray() }

    /** Deletes a file previously written by [save]. Best-effort: a missing file (already gone,
     * or the DB row's path was never actually written) is not an error - callers use this to
     * clean up after a DB row (PatternAsset / Project.photoPath) is deleted, and the row being
     * gone matters more than the file already being gone. */
    fun delete(path: String) {
        runCatching { fileSystem.delete(path.toPath(), mustExist = false) }
    }
}
