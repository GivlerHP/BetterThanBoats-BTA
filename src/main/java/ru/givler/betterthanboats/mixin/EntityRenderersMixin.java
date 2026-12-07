package ru.givler.betterthanboats.mixin;

import net.minecraft.client.render.EntityRendererDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.client.BoatRenderer;
import ru.givler.betterthanboats.client.SeatRenderer;
import ru.givler.betterthanboats.entity.EntityBTBBoat;
import ru.givler.betterthanboats.entity.EntityBTBBoatSeat;
import ru.givler.betterthanboats.entity.EntityBTBChestBoat;

@Mixin(EntityRendererDispatcher.class)
abstract class EntityRenderersMixin {
    @Inject(method = "reload", at = @At("RETURN"))
    private void betterthanboats$register(CallbackInfo ci) {
        var dispatcher = (EntityRendererDispatcher) (Object) this;
        dispatcher.assignRenderer(EntityBTBBoat.class, new BoatRenderer());
        dispatcher.assignRenderer(EntityBTBChestBoat.class, new BoatRenderer());
        dispatcher.assignRenderer(EntityBTBBoatSeat.class, new SeatRenderer());
    }
}
