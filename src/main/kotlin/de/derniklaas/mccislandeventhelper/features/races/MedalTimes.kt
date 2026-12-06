package de.derniklaas.mccislandeventhelper.features.races

import de.derniklaas.mccislandeventhelper.features.races.data.Medal
import java.util.EnumMap
import java.util.Optional
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.world.entity.Display

object MedalTimes {
    private const val SCAN_INTERVAL_TICKS = 10
    private const val SCAN_RANGE = 48.0
    private const val NEARBY_RANGE = 12.0

    private var ticks = 0
    private val seen = mutableMapOf<Int, String>()
    private val courses = mutableMapOf<Int, String>()
    private val listeners = mutableListOf<() -> Unit>()

    var nearbyCourse: String? = null
        private set

    fun onNearbyChange(listener: () -> Unit) {
        listeners += listener
    }

    fun register() {
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            if (++ticks % SCAN_INTERVAL_TICKS != 0) return@register
            if (RaceFeatures.isActive) scan(client) else setNearby(null)
        }
    }

    fun clear() {
        seen.clear()
        courses.clear()
        setNearby(null)
    }

    private fun scan(client: Minecraft) {
        val level = client.level ?: return
        val player = client.player ?: return
        var nearest: String? = null
        var nearestDistance = NEARBY_RANGE
        for (entity in level.entitiesForRendering()) {
            if (entity !is Display.TextDisplay) continue
            val distance = entity.distanceTo(player).toDouble()
            if (distance > SCAN_RANGE) continue
            val text = entity.textRenderState()?.text() ?: continue
            val plain = text.string
            if (seen.put(entity.id, plain) != plain) {
                val parsed = parse(text)
                if (parsed == null) {
                    courses.remove(entity.id)
                } else {
                    courses[entity.id] = parsed.first
                    RaceRecords.setMedals(parsed.first, parsed.second)
                }
            }
            val course = courses[entity.id] ?: continue
            if (distance <= nearestDistance) {
                nearest = course
                nearestDistance = distance
            }
        }
        setNearby(nearest)
    }

    private fun setNearby(course: String?) {
        if (nearbyCourse == course) return
        nearbyCourse = course
        listeners.forEach { it() }
    }

    private fun parse(text: Component): Pair<String, Map<Medal, Long>>? {
        val lines = text.string.lines()
        if (lines.size != 2) return null
        val course = RaceParsers.stripGlyphs(lines[0]).trim()
        if (course.isEmpty()) return null

        val thresholds = EnumMap<Medal, Long>(Medal::class.java)
        text.visit(FormattedText.StyledContentConsumer<Unit> { style, content ->
            val medal = style.color?.value?.let(Medal::byColor)
            val seconds = RaceParsers.parseDurationSeconds(RaceParsers.stripGlyphs(content))
            if (medal != null && seconds != null) thresholds[medal] = seconds * 1000
            Optional.empty()
        }, Style.EMPTY)
        return if (thresholds.size == Medal.entries.size) course to thresholds else null
    }
}
