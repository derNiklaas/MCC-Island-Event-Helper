package de.derniklaas.mccislandeventhelper.features.races

import com.noxcrew.noxesium.core.mcc.ClientboundMccStatisticPacket
import com.noxcrew.noxesium.core.mcc.MccPackets
import de.derniklaas.mccislandeventhelper.MccIsland
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.features.races.data.RaceResult
import de.derniklaas.mccislandeventhelper.hud.EventHelperDialog
import de.derniklaas.mccislandeventhelper.hud.HudWidget
import de.derniklaas.mccislandeventhelper.hud.HudWidgets
import de.derniklaas.mccislandeventhelper.remote.Remote
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket

object Races {
    private const val CHAT_KEY = "chat.$MOD_ID.races.finish"
    private const val SUMMARY_DELAY_TICKS = 10
    private const val SUBTITLE_FADE_IN_TICKS = 1
    private const val SUBTITLE_STAY_TICKS = 20
    private const val SUBTITLE_FADE_OUT_TICKS = 0

    private var pendingSummary: RaceResult? = null
    private var summaryTicks = 0

    private val splits = object : HudWidget() {
        override fun shouldShow() =
            with(EventHelperConfig.instance) { active("races.splits", raceSplits) } &&
                (RaceTracker.isShowing || MedalTimes.nearbyCourse != null)

        override fun create(x: Int, y: Int): EventHelperDialog = SplitsDialog(x, y)

        override var x: Int
            get() = EventHelperConfig.instance.raceSplitsX
            set(value) { EventHelperConfig.instance.raceSplitsX = value }

        override var y: Int
            get() = EventHelperConfig.instance.raceSplitsY
            set(value) { EventHelperConfig.instance.raceSplitsY = value }
    }

    fun register() {
        HudWidgets.add(splits)
        RaceTracker.register()
        MedalTimes.register()
        RaceTracker.onChange(splits::refresh)
        MedalTimes.onNearbyChange(splits::refresh)
        EventHelperConfig.onSave(splits::refresh)
        Remote.onChange(splits::refresh)
        RaceTracker.onFinish { result ->
            pendingSummary = result
            summaryTicks = SUMMARY_DELAY_TICKS
        }
        ClientTickEvents.END_CLIENT_TICK.register {
            val result = pendingSummary ?: return@register
            if (--summaryTicks > 0) return@register
            pendingSummary = null
            sendSummary(result)
        }
        RaceTracker.onSplit { run, checkpoint ->
            val config = EventHelperConfig.instance
            if (!config.active("races.split_subtitle", config.raceSplitSubtitle)) return@onSplit
            splitDelta(run, checkpoint, run.checkpointCount())?.let(::showSubtitle)
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> pendingSummary = null }
        ClientReceiveMessageEvents.MODIFY_GAME.register { message, overlay ->
            if (overlay) message else withFinishDelta(message)
        }

        ClientPlayConnectionEvents.JOIN.register { _, _, client ->
            if (MccIsland.isConnected) RaceRecords.startSession(client.user.profileId)
        }
    }

    internal fun registerNoxesiumListener() {
        MccPackets.CLIENTBOUND_MCC_STATISTIC.addListener(this, ClientboundMccStatisticPacket::class.java) { _, packet, _ ->
            RaceTracker.onStatistic(packet.statistic(), packet.value())
        }
    }

    fun isTracking(): Boolean = EventHelperConfig.instance.enabled && MccIsland.isConnected && !Remote.isDisabled("races")

    private fun showSubtitle(text: Component) {
        val connection = Minecraft.getInstance().connection ?: return
        connection.setTitlesAnimation(
            ClientboundSetTitlesAnimationPacket(SUBTITLE_FADE_IN_TICKS, SUBTITLE_STAY_TICKS, SUBTITLE_FADE_OUT_TICKS),
        )
        connection.setTitleText(ClientboundSetTitleTextPacket(Component.empty()))
        connection.setSubtitleText(ClientboundSetSubtitleTextPacket(text))
    }

    private fun withFinishDelta(message: Component): Component {
        val config = EventHelperConfig.instance
        if (!isTracking() || !config.active("races.finish_message", config.raceFinishMessage)) return message
        val finished = RaceParsers.parseChat(message.string) as? RaceMessage.Finished ?: return message
        val run = RaceTracker.run?.takeIf { it.course == finished.course } ?: return message
        val pb = run.comparison.pbMillis ?: return message
        val delta = finished.millis - pb
        val color = when {
            delta < 0 -> ChatFormatting.GREEN
            delta > 0 -> ChatFormatting.RED
            else -> ChatFormatting.GRAY
        }
        val suffix = Component.literal(" (").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(RaceParsers.formatDelta(delta)).withStyle(color))
            .append(")")
        return message.copy().append(suffix)
    }

    private fun sendSummary(result: RaceResult) {
        val config = EventHelperConfig.instance
        if (!config.active("races.finish_message", config.raceFinishMessage)) return
        val player = Minecraft.getInstance().player ?: return

        val parts = mutableListOf<Component>()
        val headline = when {
            result.previousBest == null -> Component.translatable("$CHAT_KEY.first")
            result.isPersonalBest -> Component.translatable("$CHAT_KEY.pb")
            else -> null
        }
        if (headline != null) {
            val line = headline.withStyle(ChatFormatting.GREEN)
            result.medal?.let { line.append(" ").append(medalName(it)) }
            parts += line
        }
        if (result.newBestSegments > 0) {
            val key = if (result.newBestSegments == 1) "$CHAT_KEY.segments.one" else "$CHAT_KEY.segments"
            parts += Component.translatable(key, result.newBestSegments).withStyle(ChatFormatting.GOLD)
        }
        if (parts.isEmpty()) return

        val message = Component.empty()
        parts.forEachIndexed { index, part ->
            if (index > 0) message.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
            message.append(part)
        }
        player.sendSystemMessage(message)
    }
}
