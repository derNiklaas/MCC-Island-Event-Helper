package de.derniklaas.mccislandeventhelper.events.cursedcarnival

import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.config.FeatureCategory
import de.derniklaas.mccislandeventhelper.config.GeneralFeatures

object CarnivalFeatures : FeatureCategory("cursed_carnival") {
    val countdown = toggle("countdown", EventHelperConfig::cursedCarnivalCountdown)
    val countdownInGames =
        toggle("countdown_in_games", EventHelperConfig::cursedCarnivalCountdownInGames, parent = countdown)
    val scraps = toggle("scraps", EventHelperConfig::cursedCarnivalScraps)
    val scrapGames = toggle("scrap_games", EventHelperConfig::cursedCarnivalScrapGames, parent = scraps)
    val statsApi = toggle("stats_api", EventHelperConfig::cursedCarnivalStatsApi, parent = GeneralFeatures.remoteData)

    override val isActive: Boolean
        get() = super.isActive && CursedCarnival.isRunning()
}
