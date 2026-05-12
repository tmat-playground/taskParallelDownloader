package me.tmat

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.nio.file.Path

data class DownloadResult(
    val bytes: Long,
    val outputPath: Path,
)

suspend fun HttpClient.download(
    url: String,
    parts: Int,
    outputDir: Path,
): DownloadResult {
    val length = fetchContentLength(url)
    val ranges = splitIntoRanges(length, parts)
    val chunks = fetchChunks(url, ranges)

    val outputPath = outputDir.resolve(outputFileName(url))
    writeChunks(outputPath, chunks)

    return DownloadResult(length, outputPath)
}

suspend fun HttpClient.fetchContentLength(url: String): Long =
    head(url).headers[HttpHeaders.ContentLength]
        ?.toLongOrNull()
        ?: error("Missing Content-Length")

suspend fun HttpClient.fetchRange(url: String, range: LongRange): ByteArray {
    val response = get(url) {
        header(HttpHeaders.Range, "bytes=${range.first}-${range.last}")
    }

    if (response.status != HttpStatusCode.PartialContent) {
        error("Server did not support range request: bytes=${range.first}-${range.last}")
    }

    return response.bodyAsBytes()
}

suspend fun HttpClient.fetchChunks(
    url: String,
    ranges: List<LongRange>,
): List<ByteArray> = coroutineScope {
    ranges
        .mapIndexed { index, range ->
            async {
                index to fetchRange(url, range)
            }
        }
        .awaitAll()
        .sortedBy { it.first }
        .map { it.second }
}
