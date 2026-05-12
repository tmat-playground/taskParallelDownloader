package me.tmat

import java.net.URI
import java.nio.file.Path
import kotlin.io.path.outputStream

fun splitIntoRanges(length: Long, parts: Int): List<LongRange> {
    require(length >= 0)
    require(parts > 0)

    if (length == 0L) {
        return emptyList()
    }

    val partSize = (length - 1) / parts + 1
    return (0 until parts).mapNotNull { index ->
        val start = index * partSize
        val endExclusive = minOf(start + partSize, length)
        if (start >= length) null else start..<endExclusive
    }
}

fun outputFileName(url: String): String =
    URI(url).path.substringAfterLast('/').ifBlank { "download.out" }

fun writeChunks(outputPath: Path, chunks: List<ByteArray>) {
    outputPath.outputStream().use { output ->
        chunks.forEach(output::write)
    }
}
