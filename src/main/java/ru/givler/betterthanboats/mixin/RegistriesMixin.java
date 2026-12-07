package ru.givler.betterthanboats.mixin;

import net.minecraft.core.data.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;

@Mixin(Registries.class)
abstract class RegistriesMixin {
    @Inject(method = "init", at = @At("RETURN"))
    private void betterthanboats$registerNamespace(CallbackInfo ci) {
        // Also makes the entity model manifest in assets/betterthanboats visible to Dragonfly.
        if (Registries.NAMESPACES.getItem(BetterThanBoats.ID) == null) {
            Registries.NAMESPACES.register(BetterThanBoats.ID, BetterThanBoats.ID);
        }
    }
}
