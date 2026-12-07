package de.derniklaas.mccislandeventhelper.util

import java.time.Instant
import java.time.ZoneOffset

data class Slot<T>(val entry: T, val startsAt: Instant, val playsAt: Instant, val endsAt: Instant)

class SlotSchedule<T>(
    slotMinutes: Int,
    private val byMinute: Map<Int, T>,
    private val endsAt: () -> Instant,
    gatherMinutes: Int = 0,
    runMinutes: Int = 0,
) {
    private val slotSeconds = slotMinutes * 60L

    private val gatherSeconds = gatherMinutes * 60L

    private val runSeconds = runMinutes * 60L

    val entries: List<T> = byMinute.values.distinct()

    val longestWait: String = format(slotSeconds + gatherSeconds)

    fun upcoming(now: Instant): Slot<T>? {
        val index = Math.floorDiv(now.epochSecond, slotSeconds)
        slotAt(index)?.takeIf { now.isBefore(it.playsAt) }?.let { return it }
        return slotAt(index + 1)
    }

    fun running(now: Instant): Slot<T>? =
        slotAt(Math.floorDiv(now.epochSecond, slotSeconds))
            ?.takeIf { !now.isBefore(it.playsAt) && now.isBefore(it.endsAt) }

    fun hasSlot(now: Instant): Boolean = running(now) != null || upcoming(now) != null

    private fun slotAt(index: Long): Slot<T>? {
        val startsAt = Instant.ofEpochSecond(index * slotSeconds)
        if (!startsAt.isBefore(endsAt())) return null
        val entry = byMinute[startsAt.atOffset(ZoneOffset.UTC).minute] ?: return null
        val playsAt = startsAt.plusSeconds(gatherSeconds)
        return Slot(entry, startsAt, playsAt, playsAt.plusSeconds(runSeconds))
    }

    companion object {
        fun formatRemaining(now: Instant, until: Instant): String {
            val millis = (until.toEpochMilli() - now.toEpochMilli()).coerceAtLeast(0)
            return format((millis + 999) / 1000)
        }

        private fun format(seconds: Long): String = "%d:%02d".format(seconds / 60, seconds % 60)
    }
}
