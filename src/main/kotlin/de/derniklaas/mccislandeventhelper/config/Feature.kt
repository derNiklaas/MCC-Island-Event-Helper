package de.derniklaas.mccislandeventhelper.config

import de.derniklaas.mccislandeventhelper.MccIsland
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.remote.Remote
import kotlin.reflect.KMutableProperty1

open class FeatureCategory(val id: String, val remoteSwitchable: Boolean = true) {
    val features: List<Feature>
        field = mutableListOf()

    val langKey: String
        get() = "config.$MOD_ID.$id"

    open val isActive: Boolean
        get() = EventHelperConfig.instance.enabled && MccIsland.isConnected && !isSwitchedOff(id)

    internal fun isSwitchedOff(id: String): Boolean = remoteSwitchable && Remote.isDisabled(id)

    protected fun toggle(
        option: String,
        setting: KMutableProperty1<EventHelperConfig, Boolean>,
        parent: Feature? = null,
    ): Feature = Feature(this, option, setting, parent).also { features += it }
}

class Feature internal constructor(
    val category: FeatureCategory,
    val option: String,
    val setting: KMutableProperty1<EventHelperConfig, Boolean>,
    val parent: Feature?,
) {
    val id: String = "${category.id}.$option"

    val langKey: String
        get() = "config.$MOD_ID.$id"

    val isOn: Boolean
        get() = setting.get(EventHelperConfig.instance)

    val isAvailable: Boolean
        get() = category.isActive && parent?.isActive != false && !category.isSwitchedOff(id)

    val isActive: Boolean
        get() = isAvailable && isOn
}
