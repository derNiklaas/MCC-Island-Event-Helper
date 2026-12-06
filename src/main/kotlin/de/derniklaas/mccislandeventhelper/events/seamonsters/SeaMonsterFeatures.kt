package de.derniklaas.mccislandeventhelper.events.seamonsters

import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.config.FeatureCategory

object SeaMonsterFeatures : FeatureCategory("sea_monsters") {
    val locationHearts = toggle("location_hearts", EventHelperConfig::seaMonstersLocationHearts)
}
