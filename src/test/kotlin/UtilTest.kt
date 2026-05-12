package me.tmat

import kotlin.io.path.createTempFile
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UtilTest {
    @Test
    fun `splitIntoRanges returns no ranges for empty content`() {
        assertEquals(emptyList(), splitIntoRanges(length = 0, parts = 4))
    }

    @Test
    fun `splitIntoRanges splits content into contiguous byte ranges`() {
        assertEquals(
            listOf(0L..3L, 4L..7L, 8L..9L),
            splitIntoRanges(length = 10, parts = 3),
        )
    }

    @Test
    fun `splitIntoRanges drops extra parts when content is shorter than part count`() {
        assertEquals(
            listOf(0L..0L, 1L..1L, 2L..2L),
            splitIntoRanges(length = 3, parts = 5),
        )
    }

    @Test
    fun `splitIntoRanges rejects invalid arguments`() {
        assertFailsWith<IllegalArgumentException> {
            splitIntoRanges(length = -1, parts = 1)
        }

        assertFailsWith<IllegalArgumentException> {
            splitIntoRanges(length = 1, parts = 0)
        }
    }

    @Test
    fun `outputFileName uses the last URL path segment`() {
        assertEquals(
            "archive.zip",
            outputFileName("https://example.com/releases/archive.zip?token=abc"),
        )
    }

    @Test
    fun `outputFileName falls back when URL path has no file name`() {
        assertEquals("download.out", outputFileName("https://example.com/downloads/"))
        assertEquals("download.out", outputFileName("https://example.com"))
    }

    @Test
    fun `writeChunks writes every chunk in order`() {
        val outputPath = createTempFile()

        writeChunks(
            outputPath,
            listOf(
                byteArrayOf(1, 2),
                byteArrayOf(3),
                byteArrayOf(4, 5, 6),
            ),
        )

        assertContentEquals(byteArrayOf(1, 2, 3, 4, 5, 6), outputPath.readBytes())
    }
}
