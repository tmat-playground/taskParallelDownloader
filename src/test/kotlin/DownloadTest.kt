package me.tmat

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.io.path.createTempDirectory
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

class DownloadTest {
    @Test
    fun `fetchContentLength returns parsed content length`() = runBlocking {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Head, request.method)
                respond(
                    content = "",
                    headers = headersOf(HttpHeaders.ContentLength, "42"),
                )
            },
        )

        client.use {
            assertEquals(42L, it.fetchContentLength("https://example.com/file.bin"))
        }
    }

    @Test
    fun `fetchContentLength fails when header is missing`() = runBlocking {
        val client = HttpClient(
            MockEngine {
                respond(content = "")
            },
        )

        client.use {
            val exception = assertFailsWith<IllegalStateException> {
                it.fetchContentLength("https://example.com/file.bin")
            }

            assertEquals("Missing Content-Length", exception.message)
        }
    }

    @Test
    fun `fetchRange sends byte range header and returns response body`() = runBlocking {
        val responseBody = byteArrayOf(10, 11, 12)
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("bytes=10-12", request.headers[HttpHeaders.Range])
                respond(
                    content = ByteReadChannel(responseBody),
                    status = HttpStatusCode.PartialContent,
                )
            },
        )

        client.use {
            assertContentEquals(responseBody, it.fetchRange("https://example.com/file.bin", 10L..12L))
        }
    }

    @Test
    fun `fetchRange fails when server does not return partial content`() = runBlocking {
        val client = HttpClient(
            MockEngine {
                respond(
                    content = ByteReadChannel(byteArrayOf(1, 2, 3)),
                    status = HttpStatusCode.OK,
                )
            },
        )

        client.use {
            val exception = assertFailsWith<IllegalStateException> {
                it.fetchRange("https://example.com/file.bin", 0L..2L)
            }

            assertEquals("Server did not support range request: bytes=0-2", exception.message)
        }
    }

    @Test
    fun `fetchChunks returns chunks in input range order`() = runBlocking {
        val bodies = mapOf(
            "bytes=0-1" to byteArrayOf(0, 1),
            "bytes=2-3" to byteArrayOf(2, 3),
            "bytes=4-5" to byteArrayOf(4, 5),
        )
        val client = HttpClient(
            MockEngine { request ->
                val range = request.headers[HttpHeaders.Range] ?: error("Missing range header")
                if (range == "bytes=0-1") {
                    delay(25.milliseconds)
                }

                respond(
                    content = ByteReadChannel(bodies.getValue(range)),
                    status = HttpStatusCode.PartialContent,
                )
            },
        )

        client.use {
            val chunks = it.fetchChunks(
                "https://example.com/file.bin",
                listOf(0L..1L, 2L..3L, 4L..5L),
            )

            assertEquals(3, chunks.size)
            assertContentEquals(byteArrayOf(0, 1), chunks[0])
            assertContentEquals(byteArrayOf(2, 3), chunks[1])
            assertContentEquals(byteArrayOf(4, 5), chunks[2])
        }
    }

    @Test
    fun `download writes fetched chunks to the output file`() = runBlocking {
        val chunksByRange = mapOf(
            "bytes=0-2" to byteArrayOf(1, 2, 3),
            "bytes=3-5" to byteArrayOf(4, 5, 6),
        )
        val client = HttpClient(
            MockEngine { request ->
                when (request.method) {
                    HttpMethod.Head -> respond(
                        content = "",
                        headers = headersOf(HttpHeaders.ContentLength, "6"),
                    )

                    HttpMethod.Get -> {
                        val range = request.headers[HttpHeaders.Range] ?: error("Missing range header")
                        respond(
                            content = ByteReadChannel(chunksByRange.getValue(range)),
                            status = HttpStatusCode.PartialContent,
                        )
                    }

                    else -> error("Unexpected method: ${request.method}")
                }
            },
        )
        val outputDir = createTempDirectory()

        client.use {
            val result = it.download(
                url = "https://example.com/files/result.bin",
                parts = 2,
                outputDir = outputDir,
            )

            assertEquals(6L, result.bytes)
            assertEquals("result.bin", result.outputPath.fileName.toString())
            assertContentEquals(byteArrayOf(1, 2, 3, 4, 5, 6), result.outputPath.readBytes())
        }
    }
}
