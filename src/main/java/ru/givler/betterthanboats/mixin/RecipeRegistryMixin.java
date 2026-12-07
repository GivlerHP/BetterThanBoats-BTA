package ru.givler.betterthanboats.mixin;

import net.minecraft.core.data.registry.recipe.RecipeGroup;
import net.minecraft.core.data.registry.recipe.RecipeNamespace;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCrafting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;

@Mixin(RecipeRegistry.class)
abstract class RecipeRegistryMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void betterthanboats$registerRecipeGroup(CallbackInfo ci) {
        // The client creates an empty registry at login and fills it with server recipes.
        RecipeRegistry registry = (RecipeRegistry) (Object) this;
        RecipeNamespace namespace = new RecipeNamespace();
        namespace.register("workbench", new RecipeGroup<RecipeEntryCrafting<?, ?>>(registry.WORKBENCH.getMachine()));
        registry.register(BetterThanBoats.ID, namespace);
    }
}
