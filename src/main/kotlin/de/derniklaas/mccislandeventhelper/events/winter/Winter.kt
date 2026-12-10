package de.derniklaas.mccislandeventhelper.events.winter

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.events.winter.data.HubRaceCourse
import de.derniklaas.mccislandeventhelper.hud.CountdownDialog
import de.derniklaas.mccislandeventhelper.hud.EventHelperDialog
import de.derniklaas.mccislandeventhelper.hud.HudWidget
import de.derniklaas.mccislandeventhelper.hud.HudWidgets
import de.derniklaas.mccislandeventhelper.remote.Remote
import de.derniklaas.mccislandeventhelper.util.SlotSchedule
import java.time.Instant
import net.minecraft.network.chat.Component

object Winter {

    const val SCHEDULE_ID = "winter_2026"

    val FALLBACK_ENDS_AT: Instant = Instant.parse("2027-01-14T14:00:00Z")

    private const val KEY = "hud.$MOD_ID.winter.hub_race"

    fun endsAt(): Instant = Remote.endsAt(SCHEDULE_ID, FALLBACK_ENDS_AT)

    fun isRunning(now: Instant = Instant.now()): Boolean = now.isBefore(endsAt())

    val hubRaces = SlotSchedule(15, HubRaceCourse.BY_MINUTE, ::endsAt, gatherMinutes = 1, runMinutes = 5)

    private val hubRaceCountdown = object : HudWidget() {
        override fun shouldShow() = WinterFeatures.hubRaceCountdown.isActive && hubRaces.hasSlot(Instant.now())

        override fun create(x: Int, y: Int): EventHelperDialog = CountdownDialog(
            x,
            y,
            Component.translatable("$KEY.title"),
            hubRaces,
            "$KEY.next",
            "$KEY.running",
        ) { Component.translatable("$KEY.${it.key}") }

        override var x: Int
            get() = EventHelperConfig.instance.winterHubRaceCountdownX
            set(value) {
                EventHelperConfig.instance.winterHubRaceCountdownX = value
            }

        override var y: Int
            get() = EventHelperConfig.instance.winterHubRaceCountdownY
            set(value) {
                EventHelperConfig.instance.winterHubRaceCountdownY = value
            }
    }

    fun register() {
        HudWidgets.add(hubRaceCountdown)
    }
}
