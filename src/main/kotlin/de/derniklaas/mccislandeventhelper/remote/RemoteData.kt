package de.derniklaas.mccislandeventhelper.remote

import java.time.Instant
import net.fabricmc.loader.api.Version

data class EventDates(val startsAt: Instant, val endsAt: Instant)

data class DisabledFeature(val feature: String, val fixedIn: Version?)

data class RemoteData(
    val events: Map<String, EventDates>,
    val disabled: List<DisabledFeature>,
    val latestVersion: Version?,
)
