package de.derniklaas.mccislandeventhelper.remote

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.util.StatsHttp
import java.net.http.HttpResponse
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.concurrent.CompletableFuture
import net.fabricmc.loader.api.SemanticVersion
import net.fabricmc.loader.api.Version
import net.fabricmc.loader.api.VersionParsingException
import org.slf4j.LoggerFactory

object RemoteApi {
    private const val PATH = "/api/events/schedule.json"
    private const val FORMAT_VERSION = 1

    private val logger = LoggerFactory.getLogger(MOD_ID)

    fun fetch(): CompletableFuture<JsonElement> {
        val request = StatsHttp.request(PATH).header("Accept", "application/json").GET().build()
        return StatsHttp.client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply { response ->
            check(response.statusCode() == 200) { "${StatsHttp.HOST} answered ${response.statusCode()}" }
            JsonParser.parseString(response.body())
        }
    }

    fun parse(root: JsonElement, running: Version?, target: String?): RemoteData? {
        if (!root.isJsonObject) return null
        val json = root.asJsonObject
        val version = json.get("version")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt
        if (version == null || version > FORMAT_VERSION) {
            logger.info("Ignoring remote data with format version {}", version)
            return null
        }
        return RemoteData(
            events = parseEvents(json),
            disabled = parseDisabled(json, running),
            latestVersion = target?.let { json.objectOrNull("latestVersion")?.string(it) }?.let(::parseVersion),
        )
    }

    private fun parseEvents(json: JsonObject): Map<String, EventDates> {
        val events = mutableMapOf<String, EventDates>()
        for (element in json.arrayOrEmpty("events")) {
            val entry = element.takeIf { it.isJsonObject }?.asJsonObject
            val id = entry?.string("id")
            val startsAt = entry?.string("startsAt")?.let(::parseInstant)
            val endsAt = entry?.string("endsAt")?.let(::parseInstant)
            if (id == null || startsAt == null || endsAt == null) {
                logger.warn("Skipping remote event entry {}", element)
                continue
            }
            events[id] = EventDates(startsAt, endsAt)
        }
        return events
    }

    private fun parseDisabled(json: JsonObject, running: Version?): List<DisabledFeature> {
        val disabled = mutableListOf<DisabledFeature>()
        for (element in json.arrayOrEmpty("disabled")) {
            val entry = element.takeIf { it.isJsonObject }?.asJsonObject
            val feature = entry?.string("feature")
            val fixedInText = entry?.string("fixedIn")
            val fixedIn = fixedInText?.let(::parseVersion)
            if (feature == null || (fixedInText != null && fixedIn == null)) {
                logger.warn("Skipping remote disabled entry {}", element)
                continue
            }
            if (fixedIn != null && running != null && running >= fixedIn) continue
            disabled += DisabledFeature(feature, fixedIn)
        }
        return disabled
    }

    private fun parseInstant(text: String): Instant? =
        try {
            Instant.parse(text)
        } catch (_: DateTimeParseException) {
            null
        }

    private fun parseVersion(text: String): Version? =
        try {
            SemanticVersion.parse(text)
        } catch (_: VersionParsingException) {
            null
        }

    private fun JsonObject.string(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun JsonObject.objectOrNull(name: String): JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonObject.arrayOrEmpty(name: String): List<JsonElement> =
        get(name)?.takeIf { it.isJsonArray }?.asJsonArray?.toList().orEmpty()
}
