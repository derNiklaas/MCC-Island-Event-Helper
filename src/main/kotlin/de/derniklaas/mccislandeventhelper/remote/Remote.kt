package de.derniklaas.mccislandeventhelper.remote

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.config.Features
import de.derniklaas.mccislandeventhelper.config.GeneralFeatures
import de.derniklaas.mccislandeventhelper.util.ModFiles
import de.derniklaas.mccislandeventhelper.util.ModInfo
import de.derniklaas.mccislandeventhelper.util.StatsHttp
import java.io.IOException
import java.nio.file.Files
import java.time.Instant
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.loader.api.SemanticVersion
import net.fabricmc.loader.api.Version
import net.fabricmc.loader.api.VersionParsingException
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory

object Remote {
    private val logger = LoggerFactory.getLogger(MOD_ID)
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val file = ModFiles.file("remote.json")

    @Volatile
    var data: RemoteData? = null
        private set(value) {
            field = value
            disabled = value?.disabled?.mapTo(HashSet()) { it.feature }.orEmpty()
        }

    @Volatile
    private var disabled: Set<String> = emptySet()

    var inFlight = false
        private set

    private var loaded = false
    private var response: JsonElement? = null
    private var notifiedVersion: String? = null
    private val listeners = mutableListOf<() -> Unit>()

    fun register() {
        if (GeneralFeatures.remoteData.isOn) {
            load()
            loaded = true
        }
        ClientPlayConnectionEvents.JOIN.register { _, _, client -> refresh(client) }
        EventHelperConfig.onSave {
            val on = GeneralFeatures.remoteData.isOn
            if (on == loaded) return@onSave
            if (on) load() else clear()
            loaded = on
            listeners.forEach { it() }
            if (on) refresh(Minecraft.getInstance())
        }
        RemoteNotices.register()
    }

    fun onChange(listener: () -> Unit) {
        listeners += listener
    }

    fun endsAt(id: String, fallback: Instant): Instant = data?.events?.get(id)?.endsAt ?: fallback

    fun isDisabled(id: String): Boolean = id in disabled

    fun shouldNotify(version: Version): Boolean {
        val notified = notifiedVersion?.let(::parseVersion) ?: return true
        return version > notified
    }

    fun markNotified(version: Version) {
        notifiedVersion = version.friendlyString
        save()
    }

    private fun refresh(client: Minecraft) {
        if (!GeneralFeatures.remoteData.isActive || inFlight) return
        inFlight = true
        RemoteApi.fetch().whenComplete { json, error ->
            client.execute { finish(json, error) }
        }
    }

    private fun finish(json: JsonElement?, error: Throwable?) {
        inFlight = false
        if (!GeneralFeatures.remoteData.isOn) return
        if (error != null || json == null) {
            logger.warn("Couldn't load event data from {}", StatsHttp.HOST, error)
            return
        }
        response = json
        data = parse(json)
        disabled.filter { Features.langKey(it) == null }
            .forEach { logger.warn("Schedule file disables unknown or unswitchable feature '{}'", it) }
        save()
        listeners.forEach { it() }
    }

    private fun parse(json: JsonElement): RemoteData? = RemoteApi.parse(json, ModInfo.version, ModInfo.target)

    private fun load() {
        clear()
        if (!Files.isRegularFile(file)) return
        try {
            val root = JsonParser.parseString(Files.readString(file)).asJsonObject
            val savedResponse = root.get("response")
            notifiedVersion = root.string("notifiedVersion")
            response = savedResponse
            data = savedResponse?.let(::parse)
        } catch (exception: Exception) {
            logger.warn("Couldn't read saved remote data", exception)
            clear()
        }
    }

    private fun clear() {
        data = null
        response = null
        notifiedVersion = null
    }

    private fun save() {
        val root = JsonObject()
        notifiedVersion?.let { root.addProperty("notifiedVersion", it) }
        response?.let { root.add("response", it) }
        try {
            Files.writeString(file, gson.toJson(root))
        } catch (exception: IOException) {
            logger.warn("Couldn't save remote data", exception)
        }
    }

    private fun parseVersion(text: String): Version? = try {
        SemanticVersion.parse(text)
    } catch (_: VersionParsingException) {
        null
    }

    private fun JsonObject.string(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
}
