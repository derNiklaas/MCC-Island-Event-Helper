package de.derniklaas.mccislandeventhelper.features.races

import de.derniklaas.mccislandeventhelper.MccLocation
import de.derniklaas.mccislandeventhelper.features.races.data.Comparison
import de.derniklaas.mccislandeventhelper.features.races.data.RaceResult
import de.derniklaas.mccislandeventhelper.features.races.data.RaceRun
import de.derniklaas.mccislandeventhelper.util.ActionBar
import kotlin.math.abs
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.minecraft.client.Minecraft

object RaceTracker {
    private const val MILLIS_PER_TICK = 50L
    private const val STATISTIC_WAIT_NANOS = 2_000_000_000L
    private const val RESULT_SHOWN_NANOS = 10_000_000_000L

    var run: RaceRun? = null
        private set

    private var statistic: Pair<String, Long>? = null
    private var unlinked: Pair<String, Long>? = null

    private val changeListeners = mutableListOf<() -> Unit>()
    private val finishListeners = mutableListOf<(RaceResult) -> Unit>()
    private val splitListeners = mutableListOf<(RaceRun, Int) -> Unit>()

    val isShowing: Boolean
        get() = run != null

    fun onChange(listener: () -> Unit) {
        changeListeners += listener
    }

    fun onSplit(listener: (RaceRun, Int) -> Unit) {
        splitListeners += listener
    }

    fun onFinish(listener: (RaceResult) -> Unit) {
        finishListeners += listener
    }

    fun register() {
        ClientReceiveMessageEvents.GAME.register { message, overlay ->
            if (overlay || !RaceFeatures.isActive) return@register
            RaceParsers.parseChat(message.string)?.let { handle(it, System.nanoTime()) }
        }
        ActionBar.onReceive { text ->
            if (!RaceFeatures.isActive) return@onReceive
            RaceParsers.parseTimer(text.string)?.let { onTimer(it, System.nanoTime()) }
        }
        ClientTickEvents.END_CLIENT_TICK.register { tick(System.nanoTime()) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> reset() }
        MccLocation.onChange { _, _ -> Minecraft.getInstance().execute(::changeServer) }
    }

    fun onStatistic(name: String, ticks: Int) {
        Minecraft.getInstance().execute {
            val millis = ticks * MILLIS_PER_TICK
            unlinked?.takeIf { (_, finish) -> abs(millis - finish) < MILLIS_PER_TICK }?.let { (course, _) ->
                unlinked = null
                RaceRecords.link(course, name)
                return@execute
            }
            statistic = name to millis
            val current = run ?: return@execute
            if (current.isFinished && current.result == null) tryComplete(current)
        }
    }

    private fun handle(message: RaceMessage, now: Long) {
        when (message) {
            is RaceMessage.Started -> {
                run?.takeIf { it.isFinished && it.result == null }?.let { complete(it, null) }
                run = RaceRun(message.course, now, Comparison.of(RaceRecords.record(message.course)))
                statistic = null
                RaceRecords.countAttempt(message.course)
            }

            is RaceMessage.Ended -> if (run?.course == message.course) run = null else return
            is RaceMessage.Captured -> {
                val current = run?.takeUnless { it.isFinished } ?: return
                val floor = message.seconds * 1000
                current.splits[message.checkpoint] = current.elapsedMillis(now).coerceIn(floor, floor + 999)
                splitListeners.forEach { it(current, message.checkpoint) }
            }

            is RaceMessage.Finished -> {
                val current = run?.takeIf { it.course == message.course && !it.isFinished } ?: return
                current.finishMillis = message.millis
                current.finishedAt = now
                tryComplete(current)
            }
        }
        changeListeners.forEach { it() }
    }

    private fun onTimer(timer: RaceTimer, now: Long) {
        val current = run?.takeUnless { it.isFinished } ?: return
        current.timerZero = now - timer.millis * 1_000_000
        if (current.checkpoints != timer.checkpoints) {
            current.checkpoints = timer.checkpoints
            changeListeners.forEach { it() }
        }
    }

    private fun tick(now: Long) {
        val current = run ?: return
        val finishedAt = current.finishedAt ?: return
        if (current.result == null && now - finishedAt > STATISTIC_WAIT_NANOS) complete(current, null)
        if (current.result != null && now - finishedAt > RESULT_SHOWN_NANOS) {
            run = null
            changeListeners.forEach { it() }
        }
    }

    private fun tryComplete(current: RaceRun) {
        val (name, millis) = statistic ?: return
        val finish = current.finishMillis ?: return
        if (abs(millis - finish) < MILLIS_PER_TICK) complete(current, name)
    }

    private fun complete(current: RaceRun, statisticName: String?) {
        val finish = current.finishMillis ?: return
        val result = RaceRecords.finish(current.course, statisticName, finish, current.completeSplits())
        current.result = result
        statistic = null
        unlinked = if (statisticName == null) current.course to finish else null
        finishListeners.forEach { it(result) }
        changeListeners.forEach { it() }
    }

    private fun changeServer() {
        MedalTimes.clear()
        val current = run ?: return
        if (current.isFinished && current.result == null) complete(current, null)
        run = null
        statistic = null
        changeListeners.forEach { it() }
    }

    private fun reset() {
        run = null
        statistic = null
        unlinked = null
        MedalTimes.clear()
    }
}
