package de.derniklaas.mccislandeventhelper.util

import java.util.concurrent.CopyOnWriteArrayList
import net.minecraft.network.chat.Component

// MCC Island sends its action bar as ClientboundSetActionBarTextPacket, which Fabric's ClientReceiveMessageEvents doesn't cover.
object ActionBar {
    private val listeners = CopyOnWriteArrayList<(Component) -> Unit>()

    fun onReceive(listener: (Component) -> Unit) {
        listeners += listener
    }

    internal fun receive(text: Component) {
        listeners.forEach { it(text) }
    }
}
