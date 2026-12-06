package de.derniklaas.mccislandeventhelper.features.races

import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.config.FeatureCategory

object RaceFeatures : FeatureCategory("races") {
    val splits = toggle("splits", EventHelperConfig::raceSplits)
    val splitsCompact = toggle("splits_compact", EventHelperConfig::raceSplitsCompact, parent = splits)
    val splitSubtitle = toggle("split_subtitle", EventHelperConfig::raceSplitSubtitle)
    val finishMessage = toggle("finish_message", EventHelperConfig::raceFinishMessage)
}
