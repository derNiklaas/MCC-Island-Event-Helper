package de.derniklaas.mccislandeventhelper.remote

import de.derniklaas.mccislandeventhelper.MccIsland
import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.config.Features
import de.derniklaas.mccislandeventhelper.config.GeneralFeatures
import de.derniklaas.mccislandeventhelper.util.ModInfo
import java.net.URI
import java.net.URISyntaxException
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.loader.api.Version
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component

object RemoteNotices {
    private const val KEY = "chat.$MOD_ID.remote"
    private const val DELAY_TICKS = 100
    private const val WAITING = -1

    private var ticksLeft = WAITING

    private val homepage: URI? by lazy {
        ModInfo.homepage?.let {
            try {
                URI(it)
            } catch (_: URISyntaxException) {
                null
            }
        }
    }

    fun register() {
        ClientPlayConnectionEvents.JOIN.register { _, _, _ ->
            ticksLeft = if (MccIsland.isConnected) DELAY_TICKS else WAITING
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> ticksLeft = WAITING }
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            if (ticksLeft == WAITING) return@register
            if (ticksLeft > 0) {
                ticksLeft--
                return@register
            }
            if (!GeneralFeatures.remoteData.isActive || Remote.inFlight) return@register
            ticksLeft = WAITING
            show(client)
        }
    }

    private fun show(client: Minecraft) {
        val data = Remote.data ?: return
        val player = client.player ?: return
        var namedUpdate = false

        val disabled = data.disabled.distinctBy { it.feature }
            .mapNotNull { entry -> Features.langKey(entry.feature)?.let { entry to it } }
        if (disabled.isNotEmpty()) {
            val names = Component.empty()
            disabled.forEachIndexed { index, (_, key) ->
                if (index > 0) names.append(", ")
                names.append(Component.translatable(key).withStyle(ChatFormatting.WHITE))
            }
            val message = Component.translatable("$KEY.disabled", names).withStyle(ChatFormatting.GOLD)
            val fixes = disabled.map { (entry, _) -> entry.fixedIn }
            if (fixes.all { it != null }) {
                val fixedIn = fixes.filterNotNull().reduce { highest, next -> if (next > highest) next else highest }
                message.append(" ").append(Component.translatable("$KEY.disabled.update", versionLink(fixedIn)))
                namedUpdate = true
            }
            player.sendSystemMessage(message)
        }

        val latest = data.latestVersion ?: return
        val running = ModInfo.version ?: return
        if (namedUpdate || !GeneralFeatures.updateNotices.isActive) return
        if (latest <= running || !Remote.shouldNotify(latest)) return
        player.sendSystemMessage(
            Component.translatable("$KEY.update", versionLink(latest)).withStyle(ChatFormatting.GOLD)
        )
        Remote.markNotified(latest)
    }

    private fun versionLink(version: Version): Component {
        val text = Component.literal(version.friendlyString)
        val url = homepage ?: return text.withStyle(ChatFormatting.WHITE)
        return text.withStyle {
            it.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(ClickEvent.OpenUrl(url))
        }
    }
}
