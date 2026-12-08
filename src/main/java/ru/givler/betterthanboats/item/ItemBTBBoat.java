package ru.givler.betterthanboats.item;

import net.minecraft.core.block.entity.TileEntityActivator;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.givler.betterthanboats.BoatPlacement;
import ru.givler.betterthanboats.BoatWood;

import java.util.Random;

/** Painted boats and chest boats. The item metadata is the boat type, plus the chest kind shifted by 5 for chest boats. */
public final class ItemBTBBoat extends Item {
    public final boolean chest;

    public ItemBTBBoat(String translationKey, String namespaceId, int id, boolean chest) {
        super(translationKey, namespaceId, id);
        this.chest = chest;
        setMaxStackSize(1);
        setHasSubtypes(true);
    }

    public static final int CHEST_SHIFT = 5;

    public static int meta(int type, int chestKind) {
        return BoatWood.clamp(type) | BoatWood.clamp(chestKind) << CHEST_SHIFT;
    }

    /** Chest kind of a chest boat item, see {@link BoatWood#chestKind(int, int)}. */
    public int chestKind(ItemStack stack) {
        return chest ? BoatWood.clamp(stack.getMetadata() >> CHEST_SHIFT) : BoatWood.OAK;
    }

    public int type(ItemStack stack) {
        int type = BoatWood.clamp(stack.getMetadata() & (1 << CHEST_SHIFT) - 1);
        return chest || type != BoatWood.OAK ? type : BoatWood.typeOf(net.minecraft.core.util.helper.DyeColor.WHITE);
    }

    @Override
    public String getLanguageKey(@NotNull ItemStack selfStack) {
        return getKey() + "." + BoatWood.key(type(selfStack));
    }

    @NotNull
    @Override
    public String getTranslatedDescription(@NotNull ItemStack selfStack) {
        return I18n.getInstance().translateKey(getKey() + ".desc");
    }

    @Override
    public boolean interactsWithFluid(@NotNull ItemStack selfStack) {
        return true;
    }

    @Override
    public boolean onUseOnBlock(@NotNull ItemStack selfStack, @NotNull World world, @Nullable Player player,
                                @NotNull TilePosc blockPos, @NotNull Side side, double xHit, double yHit) {
        return BoatPlacement.place(selfStack, world, player, blockPos, type(selfStack), chest ? chestKind(selfStack) : -1);
    }

    @Override
    public void onUseByActivator(@NotNull ItemStack selfStack, @NotNull World world, @NotNull TileEntityActivator activator,
                                 @NotNull Random random, @NotNull TilePosc blockPos, @NotNull Direction direction,
                                 double offX, double offY, double offZ) {
        BoatPlacement.dispense(selfStack, world, blockPos, direction, offX, offY, offZ, type(selfStack), chest ? chestKind(selfStack) : -1);
    }
}
