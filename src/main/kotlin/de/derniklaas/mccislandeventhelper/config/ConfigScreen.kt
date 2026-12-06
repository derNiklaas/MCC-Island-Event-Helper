package de.derniklaas.mccislandeventhelper.config

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import dev.isxander.yacl3.api.OptionDescription
import dev.isxander.yacl3.dsl.OptionRegistrar
import dev.isxander.yacl3.dsl.YetAnotherConfigLib
import dev.isxander.yacl3.dsl.controller
import dev.isxander.yacl3.dsl.tickBox
import kotlin.reflect.KMutableProperty1
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

object ConfigScreen {

    fun create(parent: Screen?): Screen {
        return YetAnotherConfigLib(MOD_ID) {
            title(Component.translatable("config.$MOD_ID.title"))
            save { EventHelperConfig.save() }

            categories.register(GeneralFeatures.id) {
                name(Component.translatable(GeneralFeatures.langKey))
                rootOptions.toggle("enabled", "${GeneralFeatures.langKey}.enabled", EventHelperConfig::enabled)
                GeneralFeatures.features.forEach { rootOptions.toggle(it) }
            }

            Features.categories.forEach { category ->
                categories.register(category.id) {
                    name(Component.translatable(category.langKey))
                    category.features.forEach { rootOptions.toggle(it) }
                }
            }
        }.generateScreen(parent)
    }

    private fun OptionRegistrar.toggle(feature: Feature) {
        val parent = feature.parent
        val mentions = if (parent == null) {
            emptyArray()
        } else {
            arrayOf<Any>(Component.translatable(parent.langKey), Component.translatable(parent.category.langKey))
        }
        toggle(feature.option, feature.langKey, feature.setting, *mentions)
    }

    private fun OptionRegistrar.toggle(
        option: String,
        key: String,
        setting: KMutableProperty1<EventHelperConfig, Boolean>,
        vararg mentions: Any,
    ) {
        val config = EventHelperConfig.instance
        register(option) {
            name(Component.translatable(key))
            description(OptionDescription.of(Component.translatable("$key.description", *mentions)))
            binding(setting.get(EventHelperConfig.defaults), { setting.get(config) }, { setting.set(config, it) })
            controller = tickBox()
        }
    }
}
