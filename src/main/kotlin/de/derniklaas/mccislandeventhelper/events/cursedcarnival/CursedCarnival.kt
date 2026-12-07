package de.derniklaas.mccislandeventhelper.events.cursedcarnival

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import de.derniklaas.mccislandeventhelper.config.EventHelperConfig
import de.derniklaas.mccislandeventhelper.events.cursedcarnival.data.CarnivalActivity
import de.derniklaas.mccislandeventhelper.events.cursedcarnival.data.ScrapColor
import de.derniklaas.mccislandeventhelper.hud.EventHelperDialog
import de.derniklaas.mccislandeventhelper.hud.HudWidget
import de.derniklaas.mccislandeventhelper.hud.HudWidgets
import de.derniklaas.mccislandeventhelper.remote.Remote
import de.derniklaas.mccislandeventhelper.util.SlotSchedule
import de.derniklaas.mccislandeventhelper.util.StatsHttp
import java.time.Instant
import java.util.EnumMap
import kotlin.jvm.optionals.getOrNull
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack
import org.slf4j.LoggerFactory

object CursedCarnival {

    const val SCHEDULE_ID = "cursed_carnival"

    val FALLBACK_ENDS_AT: Instant = Instant.parse("2026-11-09T14:00:00Z")

    private val logger = LoggerFactory.getLogger(MOD_ID)

    private var apiRequested = false

    fun endsAt(): Instant = Remote.endsAt(SCHEDULE_ID, FALLBACK_ENDS_AT)

    fun isRunning(now: Instant = Instant.now()): Boolean = now.isBefore(endsAt())

    val schedule = SlotSchedule(
        15,
        CarnivalActivity.entries.associateBy(CarnivalActivity::minute),
        ::endsAt,
        gatherMinutes = 1,
        runMinutes = 5,
    )

    private val countdown = object : HudWidget() {
        override fun shouldShow() =
            CarnivalFeatures.countdown.isActive && schedule.hasSlot(Instant.now())

        override fun showInGames() = CarnivalFeatures.countdownInGames.isActive

        override fun create(x: Int, y: Int): EventHelperDialog = carnivalCountdownDialog(x, y)

        override var x: Int
            get() = EventHelperConfig.instance.cursedCarnivalCountdownX
            set(value) {
                EventHelperConfig.instance.cursedCarnivalCountdownX = value
            }

        override var y: Int
            get() = EventHelperConfig.instance.cursedCarnivalCountdownY
            set(value) {
                EventHelperConfig.instance.cursedCarnivalCountdownY = value
            }
    }

    private val scraps = object : HudWidget() {
        override fun shouldShow() = CarnivalFeatures.scraps.isActive

        override fun create(x: Int, y: Int): EventHelperDialog = ScrapDialog(x, y)

        override var x: Int
            get() = EventHelperConfig.instance.cursedCarnivalScrapsX
            set(value) {
                EventHelperConfig.instance.cursedCarnivalScrapsX = value
            }

        override var y: Int
            get() = EventHelperConfig.instance.cursedCarnivalScrapsY
            set(value) {
                EventHelperConfig.instance.cursedCarnivalScrapsY = value
            }
    }

    fun register() {
        HudWidgets.add(countdown)
        HudWidgets.add(scraps)
        ScrapTracker.onChange(scraps::refresh)
        ScrapRotation.onChange(scraps::refresh)
        ClientTickEvents.END_CLIENT_TICK.register { ScrapRotation.expire(Instant.now()) }

        ClientPlayConnectionEvents.JOIN.register { _, _, client -> startTracking(client) }
        Remote.onChange {
            scraps.refresh()
            startTracking(Minecraft.getInstance())
        }
        EventHelperConfig.onSave {
            scraps.refresh()
            if (CarnivalFeatures.scraps.isAvailable) requestApiCounts(Minecraft.getInstance())
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            apiRequested = false
            ScrapTracker.endSession()
        }

        ClientReceiveMessageEvents.GAME.register { message, overlay ->
            if (overlay || !CarnivalFeatures.scraps.isAvailable) return@register
            val gain = ScrapParsers.parseGain(message.string) ?: return@register
            ScrapTracker.add(gain.color, gain.amount)
        }

        ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
            if (!CarnivalFeatures.scraps.isAvailable || screen !is AbstractContainerScreen<*>) return@register
            val title =
                screen.title.string.filterNot { it.isSurrogate() || Character.getType(it) == Character.PRIVATE_USE.toInt() }
            if (title.startsWith("NAVIGATOR")) {
                ScreenEvents.afterTick(screen)
                    .register { ScrapRotation.readNavigator(menuItems(screen), Instant.now()) }
                return@register
            }
            val infinibag = title.startsWith("INFINIBAG")
            ScreenEvents.afterTick(screen).register { readMenu(screen, infinibag) }
        }
    }

    private fun menuItems(screen: AbstractContainerScreen<*>): List<ItemStack> =
        screen.menu.slots.filter { it.container !is Inventory }.map { it.item }

    private fun startTracking(client: Minecraft) {
        if (!CarnivalFeatures.scraps.isAvailable) return
        ScrapTracker.startSession(client.user.profileId)
        requestApiCounts(client)
    }

    private fun readMenu(screen: AbstractContainerScreen<*>, infinibag: Boolean) {
        val bagged = EnumMap(ScrapColor.entries.associateWith { 0 })
        var sawScrap = false
        for (stack in menuItems(screen)) {
            val model = stack.get(DataComponents.ITEM_MODEL) ?: continue
            if (model == ScrapColor.TICKET_MODEL) {
                val owned = stack.get(DataComponents.LORE)?.lines().orEmpty()
                    .mapNotNull { ScrapParsers.parseCostLine(it.string) }
                    .toMap()
                if (owned.size == ScrapColor.entries.size) ScrapTracker.setFromMenu(owned)
            } else if (infinibag) {
                val color = ScrapColor.byModel(model) ?: continue
                val amount = infinibagAmount(stack) ?: continue
                bagged.merge(color, amount, Int::plus)
                sawScrap = true
            }
        }
        if (sawScrap) ScrapTracker.setFromMenu(bagged)
    }

    private fun infinibagAmount(stack: ItemStack): Int? =
        stack.get(DataComponents.CUSTOM_DATA)?.copyTag()
            ?.getCompound("PublicBukkitValues")?.getOrNull()
            ?.getInt("mcc:amount")?.getOrNull()

    private fun requestApiCounts(client: Minecraft) {
        if (apiRequested || !CarnivalFeatures.statsApi.isActive) return
        apiRequested = true
        StatsApi.fetchScraps(client.user.name).whenComplete { result, error ->
            client.execute {
                when {
                    error != null -> logger.warn("Couldn't load ticket scrap from {}", StatsHttp.HOST, error)
                    result is StatsApi.Result.Counts -> ScrapTracker.setFromApi(result.counts)
                    else -> logger.info("Ticket scrap not available from the API; the Infinibag API setting is off")
                }
            }
        }
    }
}
