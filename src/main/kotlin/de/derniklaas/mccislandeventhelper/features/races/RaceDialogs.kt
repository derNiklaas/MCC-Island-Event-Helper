package de.derniklaas.mccislandeventhelper.features.races

import com.noxcrew.sheeplib.LayoutConstants
import com.noxcrew.sheeplib.layout.grid
import com.noxcrew.sheeplib.layout.linear
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.features.races.data.Comparison
import de.derniklaas.mccislandeventhelper.features.races.data.Medal
import de.derniklaas.mccislandeventhelper.features.races.data.RaceRun
import de.derniklaas.mccislandeventhelper.glyphs.IconGlyphs
import de.derniklaas.mccislandeventhelper.hud.EventHelperDialog
import de.derniklaas.mccislandeventhelper.hud.LiveTextWidget
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.StringWidget
import net.minecraft.client.gui.layouts.LinearLayout
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent

private const val KEY = "hud.$MOD_ID.races.splits"

fun medalName(medal: Medal): MutableComponent =
    IconGlyphs.icon(medal.icon)?.copy() ?: Component.translatable(medal.translationKey).withColor(medal.color)

private fun currentCourse(): String? = RaceTracker.run?.course ?: MedalTimes.nearbyCourse

private fun splitsTitle(course: String?): Component =
    if (course == null) Component.translatable("$KEY.title") else Component.translatable("$KEY.title.course", course)

private fun splitTime(run: RaceRun, checkpoint: Int, count: Int): Long? =
    if (checkpoint > count) run.finishMillis else run.splits[checkpoint]

private fun pbTime(comparison: Comparison, checkpoint: Int, count: Int): Long? =
    if (checkpoint > count) comparison.pbMillis else comparison.pbSplits.takeIf { it.size == count }
        ?.get(checkpoint - 1)

private fun segment(run: RaceRun, checkpoint: Int, count: Int): Long? {
    val time = splitTime(run, checkpoint, count) ?: return null
    val previous = (if (checkpoint == 1) 0L else run.splits[checkpoint - 1]) ?: return null
    return time - previous
}

fun splitDelta(run: RaceRun, checkpoint: Int, count: Int): Component? {
    val time = splitTime(run, checkpoint, count) ?: return null
    val pb = pbTime(run.comparison, checkpoint, count) ?: return null
    val delta = time - pb
    val segment = segment(run, checkpoint, count)
    val bestSegment = run.comparison.bestSegments.takeIf { it.size == count + 1 }?.get(checkpoint - 1)
    val color = when {
        segment != null && bestSegment != null && segment < bestSegment -> ChatFormatting.GOLD
        delta < 0 -> ChatFormatting.GREEN
        else -> ChatFormatting.RED
    }
    return Component.literal(RaceParsers.formatDelta(delta)).withStyle(color)
}

class SplitsDialog(x: Int, y: Int, private val course: String? = currentCourse()) :
    EventHelperDialog(x, y, splitsTitle(course)) {

    override fun isStale(): Boolean = super.isStale() || course != currentCourse()

    override fun content() = linear(LinearLayout.Orientation.VERTICAL) {
        val font = Minecraft.getInstance().font
        val run = RaceTracker.run
        val course = currentCourse() ?: return@linear
        val comparison = run?.comparison ?: Comparison.of(RaceRecords.record(course))
        val thresholds = RaceRecords.medals(course)

        +LiveTextWidget(font.width(RaceParsers.formatTime(TIME_TEMPLATE))) { clock(run) }

        val count = run?.checkpointCount() ?: comparison.pbSplits.size
        if (count > 0) {
            +grid {
                visibleCheckpoints(run, count).forEachIndexed { row, checkpoint ->
                    val label = if (checkpoint > count) {
                        Component.translatable("$KEY.finish").withStyle(ChatFormatting.GRAY)
                    } else {
                        checkpointLabel(checkpoint)
                    }
                    StringWidget(label, font).at(row, 0, settings = LayoutConstants.LEFT)
                    val time = run?.let { splitTime(it, checkpoint, count) }
                    val pb = pbTime(comparison, checkpoint, count)
                    StringWidget(timeText(time, pb), font).at(row, 1, settings = LayoutConstants.RIGHT)
                    if (run != null) {
                        splitDelta(run, checkpoint, count)?.let {
                            StringWidget(it, font).at(row, 2, settings = LayoutConstants.RIGHT)
                        }
                    }
                }
            }
        }

        val pbMillis = comparison.pbMillis
        when {
            run == null && pbMillis != null -> +StringWidget(
                timeWithMedal("$KEY.personal_best", pbMillis, thresholds), font
            )

            run != null && pbMillis != null && comparison.pbSplits.size == count -> +StringWidget(
                timeWithMedal(
                    "$KEY.pace",
                    pace(run, comparison, count),
                    thresholds
                ), font
            )
        }
        if ((run == null || pbMillis == null) && thresholds.isNotEmpty()) +StringWidget(medalTimes(thresholds), font)

        bestSegments(run, comparison, count)?.sum()?.let { best ->
            +StringWidget(
                Component.translatable("$KEY.sum_of_best", RaceParsers.formatTime(best)).withStyle(ChatFormatting.GRAY),
                font,
            )
        }
    }

    private fun clock(run: RaceRun?): Component {
        if (run == null) return Component.literal(RaceParsers.formatTime(0)).withStyle(ChatFormatting.DARK_GRAY)
        val text = Component.literal(RaceParsers.formatTime(run.elapsedMillis(System.nanoTime())))
        val result = run.result ?: return text.withStyle(ChatFormatting.WHITE)
        return text.withStyle(if (result.isPersonalBest) ChatFormatting.GREEN else ChatFormatting.WHITE)
    }

    private fun timeText(time: Long?, pb: Long?): Component = when {
        time != null -> Component.literal(RaceParsers.formatTime(time)).withStyle(ChatFormatting.WHITE)
        pb != null -> Component.literal(RaceParsers.formatTime(pb)).withStyle(ChatFormatting.DARK_GRAY)
        else -> Component.literal("-:--.---").withStyle(ChatFormatting.DARK_GRAY)
    }

    private fun checkpointLabel(checkpoint: Int): Component {
        val flag = IconGlyphs.icon(CHECKPOINT_ICON) ?: return Component.translatable("$KEY.checkpoint", checkpoint)
            .withStyle(ChatFormatting.GRAY)
        return Component.empty().append(flag).append(Component.literal(" $checkpoint").withStyle(ChatFormatting.GRAY))
    }

    private fun visibleCheckpoints(run: RaceRun?, count: Int): List<Int> {
        val all = (1..count + 1).toList()
        val compact = RaceFeatures.splitsCompact.isActive
        if (!compact || run?.isFinished == true) return all
        val current = (run?.splits?.keys?.maxOrNull() ?: 0) + 1
        val first = (current - 1).coerceIn(1, maxOf(1, all.size - COMPACT_ROWS + 1))
        return all.drop(first - 1).take(COMPACT_ROWS)
    }

    private fun bestSegments(run: RaceRun?, comparison: Comparison, count: Int): List<Long>? {
        val best = comparison.bestSegments.takeIf { it.size == count + 1 } ?: return null
        if (run == null) return best
        return best.mapIndexed { index, old -> segment(run, index + 1, count)?.let { minOf(old, it) } ?: old }
    }

    private fun pace(run: RaceRun, comparison: Comparison, count: Int): Long {
        val pbMillis = comparison.pbMillis ?: return 0
        run.finishMillis?.let { return it }
        val last = run.splits.keys.filter { it <= count }.maxOrNull() ?: return pbMillis
        return pbMillis + run.splits.getValue(last) - comparison.pbSplits[last - 1]
    }

    private fun timeWithMedal(key: String, millis: Long, thresholds: Map<Medal, Long>): Component {
        val line = Component.translatable(
            key, Component.literal(RaceParsers.formatTime(millis)).withStyle(ChatFormatting.WHITE)
        ).withStyle(ChatFormatting.GRAY)
        Medal.earned(millis, thresholds)?.let { line.append(" ").append(medalName(it)) }
        return line
    }

    private fun medalTimes(thresholds: Map<Medal, Long>): Component {
        val line = Component.empty()
        Medal.entries.forEach { medal ->
            val millis = thresholds[medal] ?: return@forEach
            if (line.siblings.isNotEmpty()) line.append("  ")
            line.append(medalName(medal))
                .append(Component.literal(" " + RaceParsers.formatThreshold(millis)).withStyle(ChatFormatting.WHITE))
        }
        return line
    }

    private companion object {
        const val TIME_TEMPLATE = 9 * 60_000L + 59_999L
        const val COMPACT_ROWS = 3
        const val CHECKPOINT_ICON = "flag"
    }
}
