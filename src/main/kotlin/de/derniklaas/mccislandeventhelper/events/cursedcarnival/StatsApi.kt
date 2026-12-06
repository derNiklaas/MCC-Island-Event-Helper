package de.derniklaas.mccislandeventhelper.events.cursedcarnival

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.derniklaas.mccislandeventhelper.events.cursedcarnival.data.ScrapColor
import de.derniklaas.mccislandeventhelper.util.StatsHttp
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.CompletableFuture

object StatsApi {

    private const val PATH = "/api/player/inventory"

    sealed interface Result {
        data class Counts(val counts: Map<ScrapColor, Int>) : Result

        data object Hidden : Result
    }

    fun fetchScraps(username: String): CompletableFuture<Result> {
        val body = JsonObject().apply { addProperty("username", username) }.toString()
        val request = StatsHttp.request(PATH)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()
        return StatsHttp.client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply { response ->
            check(response.statusCode() == 200) { "${StatsHttp.HOST} answered ${response.statusCode()}" }
            parse(response.body())
        }
    }

    internal fun parse(body: String): Result {
        val data = JsonParser.parseString(body).asJsonObject.get("data")
        if (data == null || data.isJsonNull) return Result.Hidden
        val counts = ScrapColor.entries.associateWith { 0 }.toMutableMap()
        for (entry in data.asJsonObject.getAsJsonArray("infinibag")) {
            val item = entry.asJsonObject
            val color = ScrapColor.byAssetId(item.get("id").asString) ?: continue
            counts[color] = counts.getValue(color) + item.get("amount").asInt
        }
        return Result.Counts(counts)
    }
}
