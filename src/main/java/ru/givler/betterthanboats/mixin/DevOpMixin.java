package ru.givler.betterthanboats.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.net.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Development only: every player is an operator on the dev server. No effect in a normal installation. */
@Mixin(PlayerList.class)
abstract class DevOpMixin {
    @Inject(method = "isOp", at = @At("HEAD"), cancellable = true)
    private void betterthanboats$devOp(UUID uuid, CallbackInfoReturnable<Boolean> cir) {
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) cir.setReturnValue(true);
    }
}
