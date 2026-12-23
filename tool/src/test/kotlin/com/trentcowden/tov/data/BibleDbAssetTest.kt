package com.trentcowden.tov.data

import java.io.File
import java.io.RandomAccessFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards the bundled bible.bin against drifting from [BibleDb.VERSION]. If they differ,
 * Room treats the asset as needing a migration. Fix by rerunning
 * scripts/build_bible_db.py, which stamps the current VERSION into the file.
 */
class BibleDbAssetTest {

    // Unit tests run with the module directory (tool/) as the working directory.
    private val asset = File("src/main/assets/bible.bin")

    @Test fun `asset is a SQLite database`() {
        val magic = ByteArray(16).also { RandomAccessFile(asset, "r").use { f -> f.readFully(it) } }
        assertTrue(String(magic, Charsets.US_ASCII).startsWith("SQLite format 3"))
    }

    @Test fun `assets are ones Light's build server accepts`() {
        // From ALLOWED_ASSET_EXTENSIONS and MAX_FILE_SIZE_BYTES in builder/lightbuilder/allowlist.py.
        // A local build doesn't check these, so a bad asset only shows up once submitted.
        val allowed = setOf(
            "png", "jpg", "jpeg", "webp", "gif", "svg", "wav", "mp3", "ttf", "otf",
            "json", "txt", "md", "csv", "html", "css", "bin", "dat",
        )
        val files = File("src/main/assets").walk().filter { it.isFile && it.name != ".DS_Store" }.toList()
        assertEquals(emptyList(), files.filter { it.extension !in allowed || it.length() > 5 * 1024 * 1024 })
    }

    @Test fun `asset user_version matches BibleDb VERSION`() {
        // SQLite stores user_version as a big-endian Int at byte offset 60 of the header.
        val userVersion = RandomAccessFile(asset, "r").use { f -> f.seek(60); f.readInt() }
        assertEquals(BibleDb.VERSION, userVersion, "Rerun scripts/build_bible_db.py")
    }
}
