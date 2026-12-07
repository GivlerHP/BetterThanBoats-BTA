package ru.givler.betterthanboats.mixin;

import net.minecraft.core.data.DataLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;

@Mixin(DataLoader.class)
abstract class DataLoaderMixin {
    @Inject(method = "loadRecipesFromFile", at = @At("RETURN"))
    private static void betterthanboats$registerRecipes(String path, CallbackInfo ci) {
        if (path.endsWith("/workbench.json")) BetterThanBoats.registerRecipes();
    }
}
