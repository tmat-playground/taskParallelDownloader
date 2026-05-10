package me.tmat

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*

suspend fun main() {
    val client = HttpClient(CIO)
    val url = "http://localhost:8080/.gitignore"
    val head = client.head(url)
    println(head.headers)
}