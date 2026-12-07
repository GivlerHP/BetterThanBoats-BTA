package ru.givler.betterthanboats.mixin;

import net.minecraft.core.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.entity.EntityBTBBoat;
import ru.givler.betterthanboats.entity.EntityBTBBoatSeat;

/** Applies the boat view limit while the mouse turns the player, not only once per tick. */
@Mixin(Entity.class)
abstract class EntityTurnMixin {
    @Inject(method = "interpolateTurn", at = @At("RETURN"))
    private void betterthanboats$clampView(float yRot, float xRot, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.vehicle instanceof EntityBTBBoat boat) {
            boat.clampView(self);
        } else if (self.vehicle instanceof EntityBTBBoatSeat seat && seat.getBoat() != null) {
            seat.getBoat().clampView(self);
        }
    }
}
