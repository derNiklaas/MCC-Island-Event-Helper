package de.derniklaas.mccislandeventhelper.mixin

import de.derniklaas.mccislandeventhelper.util.ActionBar
import net.minecraft.client.multiplayer.ClientPacketListener
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(ClientPacketListener::class)
class ClientPacketListenerMixin {

    // TAIL only runs on the client thread. The first call on the network thread throws while rescheduling itself.
    @Inject(method = ["setActionBarText"], at = [At("TAIL")])
    private fun mccislandeventhelper_onActionBar(packet: ClientboundSetActionBarTextPacket, ci: CallbackInfo) {
        ActionBar.receive(packet.text())
    }
}
