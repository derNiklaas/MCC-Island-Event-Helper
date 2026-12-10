package de.derniklaas.mccislandeventhelper.features.races

import java.util.Locale
import kotlin.math.abs

sealed interface RaceMessage {
    data class Started(val course: String) : RaceMessage
    data class Ended(val course: String) : RaceMessage
    data class Captured(val checkpoint: Int, val seconds: Long) : RaceMessage
    data class Finished(val course: String, val millis: Long) : RaceMessage
}

data class RaceTimer(val checkpoints: Int, val millis: Long)

object RaceParsers {
    private val STARTED = Regex("""^\[] Started (.+)\.$""")
    private val ENDED = Regex("""^\[] Ended (.+) without finishing\.$""")
    private val CAPTURED = Regex("""^\[] Captured Checkpoint (\d+) in (.+)\.$""")
    private val FINISHED = Regex("""^\[] Finished (.+) in (\d+):(\d{2})\.(\d{3})(?:[.,].*)?$""")

    private val TIMER = Regex("""Checkpoint (\d+)/(\d+) (\d+):(\d{2})\.(\d{3})""")

    private val DURATION = Regex("""^(\d+[hms]\s*)+$""")
    private val DURATION_PART = Regex("""(\d+)([hms])""")

    fun parseChat(raw: String): RaceMessage? {
        val text = stripGlyphs(raw).trim()
        STARTED.matchEntire(text)?.let { return RaceMessage.Started(it.groupValues[1]) }
        ENDED.matchEntire(text)?.let { return RaceMessage.Ended(it.groupValues[1]) }
        CAPTURED.matchEntire(text)?.let { match ->
            val seconds = parseDurationSeconds(match.groupValues[2]) ?: return null
            return RaceMessage.Captured(match.groupValues[1].toInt(), seconds)
        }
        FINISHED.matchEntire(text)?.let { match ->
            val (course, minutes, seconds, millis) = match.destructured
            return RaceMessage.Finished(course, (minutes.toLong() * 60 + seconds.toLong()) * 1000 + millis.toLong())
        }
        return null
    }

    fun parseTimer(raw: String): RaceTimer? {
        val match = TIMER.find(raw) ?: return null
        val (_, checkpoints, minutes, seconds, millis) = match.destructured
        return RaceTimer(
            checkpoints.toInt(),
            (minutes.toLong() * 60 + seconds.toLong()) * 1000 + millis.toLong(),
        )
    }

    fun parseDurationSeconds(raw: String): Long? {
        val text = raw.trim()
        if (!DURATION.matches(text)) return null
        return DURATION_PART.findAll(text).sumOf { part ->
            val amount = part.groupValues[1].toLong()
            when (part.groupValues[2]) {
                "h" -> amount * 3600
                "m" -> amount * 60
                else -> amount
            }
        }
    }

    fun stripGlyphs(text: String): String =
        text.filterNot { it.isSurrogate() || Character.getType(it) == Character.PRIVATE_USE.toInt() }

    fun formatTime(millis: Long): String =
        String.format(Locale.ROOT, "%d:%02d.%03d", millis / 60_000, millis / 1000 % 60, millis % 1000)

    fun formatThreshold(millis: Long): String =
        String.format(Locale.ROOT, "%d:%02d", millis / 60_000, millis / 1000 % 60)

    fun formatDelta(millis: Long): String {
        val sign = if (millis < 0) "-" else "+"
        val value = abs(millis)
        val body = if (value >= 60_000) formatTime(value) else String.format(Locale.ROOT, "%d.%03d", value / 1000, value % 1000)
        return sign + body
    }
}
