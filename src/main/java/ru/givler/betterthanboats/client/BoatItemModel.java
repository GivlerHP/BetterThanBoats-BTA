package ru.givler.betterthanboats.client;

import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.givler.betterthanboats.BoatWood;
import ru.givler.betterthanboats.item.ItemBTBBoat;

/** Tinted grayscale boat icon. Chest boats draw the chest on top: oak as is, painted chests tinted to their color. */
public final class BoatItemModel extends ItemModelStandard {
    private final boolean chest;
    @Nullable
    private final IconCoordinate overlay, paintedOverlay;

    public BoatItemModel(@NotNull Item item, boolean chest) {
        super(item, false);
        this.chest = chest;
        icon = TextureRegistry.getTexture(chest ? "betterthanboats:item/chest_boat" : "betterthanboats:item/boat");
        overlay = chest ? TextureRegistry.getTexture("betterthanboats:item/chest_boat_overlay") : null;
        paintedOverlay = chest ? TextureRegistry.getTexture("betterthanboats:item/chest_boat_overlay_painted") : null;
    }

    private static int type(ItemStack stack) {
        return stack.getItem() instanceof ItemBTBBoat boat ? boat.type(stack) : BoatWood.OAK;
    }

    @Override
    public int getColor(ItemStack stack) {
        return 0xFF000000 | BoatWood.itemTint(type(stack));
    }

    @Override
    protected void renderSingle(@NotNull TessellatorGeneral tessellator, @Nullable Entity holder, @NotNull ItemStack itemStack,
                                boolean items3d, byte lightIndex, int color, float partialTick, boolean mirrorX) {
        super.renderSingle(tessellator, holder, itemStack, items3d, lightIndex, color, partialTick, mirrorX);
        if (!chest || overlay == null || paintedOverlay == null) return;
        int kind = itemStack.getItem() instanceof ItemBTBBoat boat ? boat.chestKind(itemStack) : BoatWood.OAK;
        if (BoatWood.isPainted(kind)) {
            renderCoordinate(tessellator, paintedOverlay, lightIndex, 0xFF000000 | BoatWood.itemTint(kind), items3d, mirrorX);
        } else {
            renderCoordinate(tessellator, overlay, lightIndex, 0xFFFFFFFF, items3d, mirrorX);
        }
    }
}
