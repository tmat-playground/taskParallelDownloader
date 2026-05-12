package me.tmat

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import kotlinx.cli.*
import java.nio.file.Path

suspend fun main(args: Array<String>) {
    val parser = ArgParser("taskParallelDownloader")
    val url by parser.argument(ArgType.String, description = "URL to download")
    val parts by parser.option(ArgType.Int).default(4)
    parser.parse(args)

    HttpClient(CIO).use { client ->
        val result = client.download(url, parts, outputDir = Path.of("."))
        println("Downloaded ${result.bytes} bytes to ${result.outputPath.fileName}")
    }
}
