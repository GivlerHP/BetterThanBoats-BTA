package ru.givler.betterthanboats;

import net.minecraft.core.data.registry.recipe.RecipeSymbol;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCraftingShapeless;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;

import java.util.ArrayList;
import java.util.List;

/** Boat + any plank chest. The chest boat remembers which chest went in. */
public final class ChestBoatRecipe extends RecipeEntryCraftingShapeless {
    private final int type;

    public ChestBoatRecipe(int type) {
        super(List.of(new RecipeSymbol(BetterThanBoats.boatStack(type, false)), new RecipeSymbol(allChests())),
            BetterThanBoats.chestBoatStack(type, BoatWood.OAK));
        this.type = type;
    }

    private static List<ItemStack> allChests() {
        List<ItemStack> chests = new ArrayList<>();
        for (int kind = 0; kind < BoatWood.COUNT; kind++) chests.add(BoatWood.chest(kind));
        return chests;
    }

    @Override
    public ItemStack getCraftingResult(ContainerCrafting grid) {
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            int kind = BoatWood.chestKind(grid.getItem(slot));
            if (kind >= 0) return BetterThanBoats.chestBoatStack(type, kind);
        }
        return super.getCraftingResult(grid);
    }
}
