package de.derniklaas.mccislandeventhelper.config

import de.derniklaas.mccislandeventhelper.events.cursedcarnival.CarnivalFeatures
import de.derniklaas.mccislandeventhelper.events.seamonsters.SeaMonsterFeatures
import de.derniklaas.mccislandeventhelper.events.winter.WinterFeatures
import de.derniklaas.mccislandeventhelper.features.races.RaceFeatures

object Features {
    val categories: List<FeatureCategory> = listOf(RaceFeatures, SeaMonsterFeatures, CarnivalFeatures, WinterFeatures)

    fun langKey(id: String): String? {
        for (category in categories) {
            if (category.id == id) return category.langKey
            category.features.find { it.id == id }?.let { return it.langKey }
        }
        return null
    }
}
