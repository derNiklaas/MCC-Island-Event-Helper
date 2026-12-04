package de.derniklaas.mccislandeventhelper.features.races.data

data class Comparison(
    val pbMillis: Long? = null,
    val pbSplits: List<Long> = emptyList(),
    val bestSegments: List<Long> = emptyList(),
) {
    companion object {
        fun of(record: CourseRecord?): Comparison =
            if (record == null) Comparison() else Comparison(record.bestMillis, record.bestSplits, record.bestSegments)
    }
}
