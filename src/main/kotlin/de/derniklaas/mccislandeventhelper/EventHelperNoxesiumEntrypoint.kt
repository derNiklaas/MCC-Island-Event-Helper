package de.derniklaas.mccislandeventhelper

import com.noxcrew.noxesium.core.fabric.mcc.MccNoxesiumEntrypoint
import de.derniklaas.mccislandeventhelper.debug.CaptureLogger

/** Entrypoint for the Noxesium Packet Listener. */
class EventHelperNoxesiumEntrypoint : MccNoxesiumEntrypoint() {

    override fun initialize() {
        MccLocation.registerNoxesiumListener()
        CaptureLogger.registerNoxesiumListeners()
    }
}
