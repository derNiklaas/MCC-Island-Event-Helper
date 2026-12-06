package de.derniklaas.mccislandeventhelper.config

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import dev.isxander.yacl3.api.OptionDescription
import dev.isxander.yacl3.dsl.OptionRegistrar
import dev.isxander.yacl3.dsl.YetAnotherConfigLib
import dev.isxander.yacl3.dsl.binding
import dev.isxander.yacl3.dsl.controller
import dev.isxander.yacl3.dsl.tickBox
import kotlin.reflect.KMutableProperty0
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

object ConfigScreen {

    fun create(parent: Screen?): Screen {
        val config = EventHelperConfig.instance
        val defaults = EventHelperConfig.defaults

        return YetAnotherConfigLib(MOD_ID) {
            title(Component.translatable("config.$MOD_ID.title"))
            save { EventHelperConfig.save() }

            categories.register("general") {
                name(Component.translatable("config.$MOD_ID.general"))
                rootOptions.toggle("general", "enabled", config::enabled, defaults.enabled)
                rootOptions.toggle("general", "remote_data", config::remoteData, defaults.remoteData)
                rootOptions.toggle("general", "update_notices", config::updateNotices, defaults.updateNotices)
            }

            categories.register("races") {
                name(Component.translatable("config.$MOD_ID.races"))
                rootOptions.toggle("races", "splits", config::raceSplits, defaults.raceSplits)
                rootOptions.toggle(
                    "races",
                    "splits_compact",
                    config::raceSplitsCompact,
                    defaults.raceSplitsCompact,
                )
                rootOptions.toggle(
                    "races",
                    "split_subtitle",
                    config::raceSplitSubtitle,
                    defaults.raceSplitSubtitle,
                )
                rootOptions.toggle("races", "finish_message", config::raceFinishMessage, defaults.raceFinishMessage)
            }

            categories.register("sea_monsters") {
                name(Component.translatable("config.$MOD_ID.sea_monsters"))
                rootOptions.toggle(
                    "sea_monsters",
                    "location_hearts",
                    config::seaMonstersLocationHearts,
                    defaults.seaMonstersLocationHearts,
                )
            }

            categories.register("cursed_carnival") {
                name(Component.translatable("config.$MOD_ID.cursed_carnival"))
                rootOptions.toggle(
                    "cursed_carnival",
                    "countdown",
                    config::cursedCarnivalCountdown,
                    defaults.cursedCarnivalCountdown,
                )
                rootOptions.toggle(
                    "cursed_carnival",
                    "countdown_in_games",
                    config::cursedCarnivalCountdownInGames,
                    defaults.cursedCarnivalCountdownInGames,
                )
                rootOptions.toggle(
                    "cursed_carnival",
                    "scraps",
                    config::cursedCarnivalScraps,
                    defaults.cursedCarnivalScraps,
                )
                rootOptions.toggle(
                    "cursed_carnival",
                    "scrap_games",
                    config::cursedCarnivalScrapGames,
                    defaults.cursedCarnivalScrapGames,
                )
                rootOptions.toggle(
                    "cursed_carnival",
                    "stats_api",
                    config::cursedCarnivalStatsApi,
                    defaults.cursedCarnivalStatsApi,
                )
            }
        }.generateScreen(parent)
    }

private fun OptionRegistrar.toggle(
        category: String,
        option: String,
        property: KMutableProperty0<Boolean>,
        default: Boolean,
    ) {
        val key = "config.$MOD_ID.$category.$option"
        register(option) {
            name(Component.translatable(key))
            description(OptionDescription.of(Component.translatable("$key.description")))
            binding(property, default)
            controller = tickBox()
        }
    }
}
