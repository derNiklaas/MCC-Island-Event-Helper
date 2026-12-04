package de.derniklaas.mccislandeventhelper.features.races.data

class RaceRun(
    val course: String,
    startedAt: Long,
    val comparison: Comparison = Comparison(),
) {
    var checkpoints: Int? = null

    val splits = sortedMapOf<Int, Long>()

    var timerZero: Long = startedAt

    var finishMillis: Long? = null
    var finishedAt: Long? = null
    var result: RaceResult? = null

    val isFinished: Boolean
        get() = finishMillis != null

    fun elapsedMillis(now: Long): Long = finishMillis ?: ((now - timerZero) / 1_000_000).coerceAtLeast(0)

    fun checkpointCount(): Int = checkpoints ?: maxOf(splits.keys.maxOrNull() ?: 0, comparison.pbSplits.size)

    fun completeSplits(): List<Long>? {
        val count = checkpoints ?: splits.keys.maxOrNull() ?: 0
        return (1..count).map { splits[it] ?: return null }
    }
}
