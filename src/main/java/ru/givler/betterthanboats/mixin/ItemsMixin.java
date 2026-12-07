package ru.givler.betterthanboats.mixin;

import net.minecraft.core.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;

@Mixin(Items.class)
abstract class ItemsMixin {
    @Inject(method = "setupItems", at = @At("RETURN"))
    private static void betterthanboats$registerItems(CallbackInfo ci) {
        BetterThanBoats.registerItems();
    }
}
