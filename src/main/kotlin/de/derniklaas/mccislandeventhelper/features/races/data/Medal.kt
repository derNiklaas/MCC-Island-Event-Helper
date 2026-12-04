package de.derniklaas.mccislandeventhelper.features.races.data

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import java.util.Locale

enum class Medal(val color: Int, val icon: String) {
    GOLD(0xFFBE19, "parkour_warrior/medal_gold"),
    SILVER(0xD2D3E4, "parkour_warrior/medal_silver"),
    BRONZE(0xEA7148, "parkour_warrior/medal_bronze");

    val translationKey: String
        get() = "hud.$MOD_ID.races.medal.${name.lowercase(Locale.ROOT)}"

    companion object {
        fun byColor(rgb: Int): Medal? = entries.firstOrNull { it.color == rgb }

        fun earned(millis: Long, thresholds: Map<Medal, Long>): Medal? =
            entries.firstOrNull { medal -> thresholds[medal]?.let { millis <= it } == true }
    }
}
