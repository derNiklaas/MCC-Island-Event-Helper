package de.derniklaas.mccislandeventhelper.events.winter

import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.config.FeatureCategory

object WinterFeatures : FeatureCategory("winter") {
    val hubRaceCountdown = toggle("hub_race_countdown", EventHelperConfig::winterHubRaceCountdown)

    override val isActive: Boolean
        get() = super.isActive && Winter.isRunning()
}
