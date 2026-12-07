package ru.givler.betterthanboats.mixin;

import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.client.BoatRenderer;

/** Water is drawn after entities, so the depth masks go in right after the entity pass. */
@Mixin(RenderGlobal.class)
abstract class RenderGlobalMixin {
    @Inject(method = "renderEntities", at = @At("RETURN"))
    private void betterthanboats$waterMasks(ICamera camera, float partialTick, CallbackInfo ci) {
        BoatRenderer.finishWaterMasks();
    }
}
