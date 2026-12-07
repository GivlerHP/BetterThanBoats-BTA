package ru.givler.betterthanboats.mixin;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.CreativeMenuContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;
import ru.givler.betterthanboats.BoatWood;

import java.util.List;

@Mixin(CreativeMenuContents.class)
abstract class CreativeMixin {
    @Inject(method = "populate", at = @At("RETURN"))
    private static void betterthanboats$populate(List<ItemStack> items, CallbackInfo ci) {
        CreativeMenuContents.newLine(items);
        for (int type = 1; type < BoatWood.COUNT; type++) items.add(BetterThanBoats.boatStack(type, false));
        CreativeMenuContents.newLine(items);
        for (int type = 0; type < BoatWood.COUNT; type++) items.add(BetterThanBoats.boatStack(type, true));
    }
}
