package ru.givler.betterthanboats.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.vehicle.EntityBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BoatWood;
import ru.givler.betterthanboats.entity.EntityBTBBoat;

/** Replaces vanilla boats from older saves with oak boats from this mod. */
@Mixin(EntityBoat.class)
abstract class EntityBoatMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void betterthanboats$replace(CallbackInfo ci) {
        EntityBoat self = (EntityBoat) (Object) this;
        if (self.getClass() != EntityBoat.class || self.world.isClientSide || self.removed) return;
        EntityBTBBoat boat = new EntityBTBBoat(self.world, self.x, self.bb.minY, self.z, BoatWood.OAK);
        // Vanilla boats face along their yaw; the new boats use the player convention.
        boat.moveTo(self.x, self.bb.minY, self.z, self.yRot + 90F, 0F);
        Entity rider = self.passenger;
        if (rider != null) rider.startRiding(null);
        self.remove();
        self.world.entityJoinedWorld(boat);
        if (rider != null) rider.startRiding(boat);
        ci.cancel();
    }
}
