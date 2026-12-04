package de.derniklaas.mccislandeventhelper

import com.noxcrew.noxesium.core.fabric.mcc.MccNoxesiumEntrypoint
import de.derniklaas.mccislandeventhelper.debug.CaptureLogger
import de.derniklaas.mccislandeventhelper.features.races.Races

class EventHelperNoxesiumEntrypoint : MccNoxesiumEntrypoint() {

    override fun initialize() {
        MccLocation.registerNoxesiumListener()
        CaptureLogger.registerNoxesiumListeners()
        Races.registerNoxesiumListener()
    }
}
