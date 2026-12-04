package de.derniklaas.mccislandeventhelper.features.races.data

data class RaceResult(
    val millis: Long,
    val previousBest: Long?,
    val newBestSegments: Int,
    val medal: Medal?,
) {
    val isPersonalBest: Boolean
        get() = previousBest == null || millis < previousBest
}