package de.derniklaas.mccislandeventhelper.config

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.util.ModFiles
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler
import dev.isxander.yacl3.config.v2.api.SerialEntry
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder
import net.minecraft.resources.Identifier

class EventHelperConfig {

    @JvmField
    @SerialEntry
    var enabled: Boolean = true

    @JvmField
    @SerialEntry
    var remoteData: Boolean = false

    @JvmField
    @SerialEntry
    var updateNotices: Boolean = true

    @JvmField
    @SerialEntry
    var seaMonstersLocationHearts: Boolean = true

    @JvmField
    @SerialEntry
    var cursedCarnivalCountdown: Boolean = true

    @JvmField
    @SerialEntry
    var cursedCarnivalCountdownInGames: Boolean = false

    @JvmField
    @SerialEntry
    var cursedCarnivalScraps: Boolean = true

    @JvmField
    @SerialEntry
    var cursedCarnivalScrapGames: Boolean = true

    @JvmField
    @SerialEntry
    var cursedCarnivalStatsApi: Boolean = false

    @JvmField
    @SerialEntry
    var cursedCarnivalCountdownX: Int = 5

    @JvmField
    @SerialEntry
    var cursedCarnivalCountdownY: Int = 5

    @JvmField
    @SerialEntry
    var cursedCarnivalScrapsX: Int = 5

    @JvmField
    @SerialEntry
    var cursedCarnivalScrapsY: Int = 60

    @JvmField
    @SerialEntry
    var raceSplits: Boolean = true

    @JvmField
    @SerialEntry
    var raceFinishMessage: Boolean = true

    @JvmField
    @SerialEntry
    var raceSplitsCompact: Boolean = false

    @JvmField
    @SerialEntry
    var raceSplitSubtitle: Boolean = true

    @JvmField
    @SerialEntry
    var raceSplitsX: Int = 5

    @JvmField
    @SerialEntry
    var raceSplitsY: Int = 120

    @JvmField
    @SerialEntry
    var winterHubRaceCountdown: Boolean = true

    @JvmField
    @SerialEntry
    var winterHubRaceCountdownX: Int = 5

    @JvmField
    @SerialEntry
    var winterHubRaceCountdownY: Int = 5

    companion object {

        val HANDLER: ConfigClassHandler<EventHelperConfig> =
            ConfigClassHandler.createBuilder(EventHelperConfig::class.java)
                .id(Identifier.fromNamespaceAndPath(MOD_ID, "config"))
                .serializer { handler ->
                    GsonConfigSerializerBuilder.create(handler)
                        .setPath(ModFiles.file("config.json5"))
                        .setJson5(true)
                        .build()
                }
                .build()

        val instance: EventHelperConfig
            get() = HANDLER.instance()

        val defaults: EventHelperConfig
            get() = HANDLER.defaults()

        fun load() {
            HANDLER.load()
        }

        private val saveListeners = mutableListOf<() -> Unit>()

        fun onSave(listener: () -> Unit) {
            saveListeners += listener
        }

        fun save() {
            HANDLER.save()
            saveListeners.forEach { it() }
        }
    }
}
