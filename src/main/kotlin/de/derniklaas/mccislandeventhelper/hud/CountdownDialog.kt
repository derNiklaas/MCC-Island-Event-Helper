package de.derniklaas.mccislandeventhelper.hud

import com.noxcrew.sheeplib.layout.linear
import de.derniklaas.mccislandeventhelper.util.SlotSchedule
import java.time.Instant
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.layouts.LinearLayout
import net.minecraft.network.chat.Component

class CountdownDialog<T>(
    x: Int,
    y: Int,
    title: Component,
    private val schedule: SlotSchedule<T>,
    private val nextKey: String,
    private val runningKey: String,
    private val name: (T) -> Component,
) : EventHelperDialog(x, y, title) {

    override fun content() = linear(LinearLayout.Orientation.VERTICAL) {
        val font = Minecraft.getInstance().font
        val widest = schedule.entries.maxOf { entry ->
            maxOf(
                font.width(next(entry, schedule.longestWait, soon = false)),
                font.width(running(entry)),
            )
        }
        +LiveTextWidget(widest) {
            val now = Instant.now()
            schedule.running(now)?.let { return@LiveTextWidget running(it.entry) }
            val upcoming = schedule.upcoming(now) ?: return@LiveTextWidget Component.empty()
            val remaining = upcoming.playsAt.toEpochMilli() - now.toEpochMilli()
            next(upcoming.entry, SlotSchedule.formatRemaining(now, upcoming.playsAt), soon = remaining <= SOON_MILLIS)
        }
    }

    private fun next(entry: T, time: String, soon: Boolean): Component =
        Component.translatable(
            nextKey,
            name(entry).copy().withStyle(ChatFormatting.WHITE),
            Component.literal(time).withStyle(if (soon) ChatFormatting.YELLOW else ChatFormatting.WHITE),
        ).withStyle(ChatFormatting.GRAY)

    private fun running(entry: T): Component =
        Component.translatable(runningKey, name(entry).copy().withStyle(ChatFormatting.WHITE))
            .withStyle(ChatFormatting.GRAY)

    private companion object {
        const val SOON_MILLIS = 60_000L
    }
}
