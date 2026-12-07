package ru.givler.betterthanboats.mixin;

import net.minecraft.core.sound.SoundTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;

/** BTA only registers minecraft sounds; register ours right after so numeric ids match on both sides. */
@Mixin(SoundTypes.class)
abstract class SoundTypesMixin {
    @Inject(method = "registerSounds", at = @At("RETURN"))
    private static void betterthanboats$registerSounds(CallbackInfo ci) {
        SoundTypes.loadSoundsJson(BetterThanBoats.ID);
    }
}
