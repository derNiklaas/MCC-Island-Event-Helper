package de.derniklaas.mccislandeventhelper.features.races

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.features.races.data.CourseRecord
import de.derniklaas.mccislandeventhelper.features.races.data.Medal
import de.derniklaas.mccislandeventhelper.features.races.data.RaceResult
import de.derniklaas.mccislandeventhelper.util.ModFiles
import java.nio.file.Files
import java.util.EnumMap
import java.util.UUID
import org.slf4j.LoggerFactory

object RaceRecords {
    private const val PLACEHOLDER_PREFIX = "course:"
    private val MODE_SUFFIX = Regex("_(practice|scheduled)$")

    private val logger = LoggerFactory.getLogger(MOD_ID)
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val file = ModFiles.file("races.json")

    private var playerId: UUID? = null
    private val records = mutableMapOf<String, CourseRecord>()
    private val medals = mutableMapOf<String, Map<Medal, Long>>()
    private var loadedMedals = false

    fun startSession(player: UUID) {
        if (playerId == player) return
        playerId = player
        records.clear()
        try {
            val root = readFile()
            root.getAsJsonObject("players")?.getAsJsonObject(player.toString())?.entrySet()?.forEach { (key, value) ->
                val record = readRecord(value.asJsonObject)
                val courseKey = courseKey(key)
                val existing = records[courseKey]
                if (existing == null) records[courseKey] = record else existing.absorb(record)
            }
        } catch (exception: Exception) {
            logger.warn("Couldn't read saved race records", exception)
        }
    }

    fun record(course: String): CourseRecord? = records.values.firstOrNull { it.name == course }

    fun medals(course: String): Map<Medal, Long> {
        loadMedals()
        return medals[course].orEmpty()
    }

    fun setMedals(course: String, thresholds: Map<Medal, Long>) {
        loadMedals()
        if (medals[course] == thresholds) return
        medals[course] = thresholds
        save()
    }

    fun countAttempt(course: String) {
        if (playerId == null) return
        val record = record(course) ?: CourseRecord(course).also { records[PLACEHOLDER_PREFIX + course] = it }
        record.attempts++
        save()
    }

    fun finish(course: String, statistic: String?, millis: Long, splits: List<Long>?): RaceResult {
        val record = resolve(course, statistic)
        val previousBest = record.bestMillis
        record.finishes++

        var newBestSegments = 0
        if (splits != null) {
            val segments =
                (splits + millis).let { times -> times.mapIndexed { i, time -> time - (times.getOrNull(i - 1) ?: 0) } }
            record.bestSegments = if (record.bestSegments.size != segments.size) {
                segments
            } else {
                record.bestSegments.zip(segments) { old, new -> if (new < old) new.also { newBestSegments++ } else old }
            }
        }

        if (previousBest == null || millis < previousBest) {
            record.bestMillis = millis
            record.bestSplits = splits.orEmpty()
        }
        save()
        return RaceResult(millis, previousBest, newBestSegments, Medal.earned(millis, medals(course)))
    }

    fun link(course: String, statistic: String) {
        if (playerId == null) return
        resolve(course, statistic)
        save()
    }

    private fun resolve(course: String, statistic: String?): CourseRecord {
        val placeholderKey = PLACEHOLDER_PREFIX + course
        if (statistic == null) return record(course) ?: records.getOrPut(placeholderKey) { CourseRecord(course) }
        val key = courseKey(statistic)
        val placeholder = records.remove(placeholderKey)
        val existing = records[key]
        val record = when {
            existing == null -> placeholder ?: CourseRecord(course)
            placeholder != null -> existing.also { it.absorb(placeholder) }
            else -> existing
        }
        record.name = course
        records[key] = record
        return record
    }

    private fun courseKey(statistic: String) = statistic.replace(MODE_SUFFIX, "")

    private fun loadMedals() {
        if (loadedMedals) return
        loadedMedals = true
        try {
            readFile().getAsJsonObject("medals")?.entrySet()?.forEach { (course, value) ->
                val thresholds = EnumMap<Medal, Long>(Medal::class.java)
                value.asJsonObject.entrySet().forEach { (medal, millis) ->
                    Medal.entries.firstOrNull { it.name == medal }?.let { thresholds[it] = millis.asLong }
                }
                medals[course] = thresholds
            }
        } catch (exception: Exception) {
            logger.warn("Couldn't read saved medal times", exception)
        }
    }

    private fun save() {
        try {
            val root = readFile()
            val players = root.getAsJsonObject("players") ?: JsonObject().also { root.add("players", it) }
            playerId?.let { player ->
                players.add(
                    player.toString(),
                    JsonObject().apply { records.forEach { (key, record) -> add(key, writeRecord(record)) } })
            }
            if (loadedMedals) {
                root.add("medals", JsonObject().apply {
                    medals.forEach { (course, thresholds) ->
                        add(
                            course, JsonObject().apply {
                                thresholds.forEach { (medal, millis) ->
                                    addProperty(
                                        medal.name, millis
                                    )
                                }
                            })
                    }
                })
            }
            Files.writeString(file, gson.toJson(root))
        } catch (exception: Exception) {
            logger.warn("Couldn't save race records", exception)
        }
    }

    private fun readRecord(json: JsonObject) = CourseRecord(
        name = json.get("name").asString,
        bestMillis = json.get("bestMillis")?.takeUnless { it.isJsonNull }?.asLong,
        bestSplits = json.getAsJsonArray("bestSplits")?.map { it.asLong }.orEmpty(),
        bestSegments = json.getAsJsonArray("bestSegments")?.map { it.asLong }.orEmpty(),
        attempts = json.get("attempts")?.asInt ?: 0,
        finishes = json.get("finishes")?.asInt ?: 0,
    )

    private fun writeRecord(record: CourseRecord) = JsonObject().apply {
        addProperty("name", record.name)
        record.bestMillis?.let { addProperty("bestMillis", it) }
        add("bestSplits", JsonArray().apply { record.bestSplits.forEach { add(it) } })
        add("bestSegments", JsonArray().apply { record.bestSegments.forEach { add(it) } })
        addProperty("attempts", record.attempts)
        addProperty("finishes", record.finishes)
    }

    private fun readFile(): JsonObject =
        if (Files.isRegularFile(file)) JsonParser.parseString(Files.readString(file)).asJsonObject else JsonObject()
}
