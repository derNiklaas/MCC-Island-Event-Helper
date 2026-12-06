package de.derniklaas.mccislandeventhelper.util

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.time.Duration

object StatsHttp {
    private val BASE_URI: URI = URI.create("https://mccistats.com")

    val HOST: String = BASE_URI.host

    val client: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private val userAgent = "MCCIslandEventHelper/${ModInfo.versionString}"

    fun request(path: String): HttpRequest.Builder =
        HttpRequest.newBuilder(BASE_URI.resolve(path))
            .timeout(Duration.ofSeconds(10))
            .header("User-Agent", userAgent)
}
