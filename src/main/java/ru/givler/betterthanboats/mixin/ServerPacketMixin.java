package ru.givler.betterthanboats.mixin;

import net.minecraft.core.net.packet.PacketVehicleControl;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.net.handler.PacketHandlerServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.entity.EntityBTBBoat;

/** Boat controls carry the driver's position; rejected moves send the server position back. */
@Mixin(PacketHandlerServer.class)
abstract class ServerPacketMixin {
    @Shadow private PlayerServer playerEntity;

    @Inject(method = "handleVehicleControl", at = @At("HEAD"), cancellable = true)
    private void betterthanboats$boatMove(PacketVehicleControl packet, CallbackInfo ci) {
        if (!(playerEntity.vehicle instanceof EntityBTBBoat boat)) return;
        ci.cancel();
        if (packet.entityId != boat.id || !playerEntity.canInteract()) return;
        if (!boat.acceptDriverMove(playerEntity, packet.targetXD, packet.targetYD, packet.targetZD,
            packet.targetYRot, (int) packet.fallDistance)) {
            playerEntity.playerNetServerHandler.sendPacket(
                new PacketVehicleControl(boat.id, boat.x, boat.y, boat.z, boat.yRot, 0F));
        }
    }
}
