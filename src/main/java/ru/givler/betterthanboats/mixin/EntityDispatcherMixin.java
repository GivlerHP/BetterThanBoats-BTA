package ru.givler.betterthanboats.mixin;

import net.minecraft.core.entity.EntityDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;

@Mixin(EntityDispatcher.class)
abstract class EntityDispatcherMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void betterthanboats$registerEntities(CallbackInfo ci) {
        BetterThanBoats.registerEntities((EntityDispatcher) (Object) this);
    }
}
