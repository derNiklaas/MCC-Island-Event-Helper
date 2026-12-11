package de.derniklaas.mccislandeventhelper.util

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import net.minecraft.client.Minecraft
import net.minecraft.client.Options
import net.minecraft.client.gui.Gui

object GuiVisibility {
    private val lookup = MethodHandles.publicLookup()

    private val onOptions: MethodHandle? = try {
        lookup.findGetter(Options::class.java, "hideGui", java.lang.Boolean.TYPE)
    } catch (_: NoSuchFieldException) {
        null
    }

    private val onHud: MethodHandle? = if (onOptions == null) findOnHud() else null

    init {
        check(onOptions != null || onHud != null) { "Found neither Options.hideGui nor Hud.isHidden" }
    }

    fun isHidden(client: Minecraft): Boolean = if (onOptions != null) {
        onOptions.invokeWithArguments(client.options) as Boolean
    } else {
        onHud!!.invokeWithArguments(client.gui) as Boolean
    }

    private fun findOnHud(): MethodHandle? = try {
        val hud = Class.forName("net.minecraft.client.gui.Hud")
        MethodHandles.filterReturnValue(
            lookup.findGetter(Gui::class.java, "hud", hud),
            lookup.findVirtual(hud, "isHidden", MethodType.methodType(java.lang.Boolean.TYPE)),
        )
    } catch (_: ReflectiveOperationException) {
        null
    }
}
