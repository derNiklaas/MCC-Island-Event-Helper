package de.derniklaas.mccislandeventhelper.features.races.data

class CourseRecord(
    var name: String,
    var bestMillis: Long? = null,
    var bestSplits: List<Long> = emptyList(),
    var bestSegments: List<Long> = emptyList(),
    var attempts: Int = 0,
    var finishes: Int = 0,
) {
    fun absorb(other: CourseRecord) {
        attempts += other.attempts
        finishes += other.finishes
        val otherBest = other.bestMillis ?: return
        if (bestMillis == null || otherBest < bestMillis!!) {
            bestMillis = otherBest
            bestSplits = other.bestSplits
        }
        bestSegments = when {
            bestSegments.isEmpty() -> other.bestSegments
            bestSegments.size != other.bestSegments.size -> bestSegments
            else -> bestSegments.zip(other.bestSegments, ::minOf)
        }
    }
}
