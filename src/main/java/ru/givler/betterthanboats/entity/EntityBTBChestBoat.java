package ru.givler.betterthanboats.entity;

import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.InventorySorter;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.givler.betterthanboats.BetterThanBoats;

/**
 * Single-seat boat with a 27-slot chest. Like the vanilla chest minecart, it keeps the chest that was put in:
 * sneak-right-click with an empty hand takes the chest out with its contents.
 */
public class EntityBTBChestBoat extends EntityBTBBoat implements Container {
    private static final int DATA_CHEST_PAINTED = 26, DATA_CHEST_META = 27;
    private ItemStack[] items = new ItemStack[27];

    public EntityBTBChestBoat(World world) {
        super(world);
    }

    public EntityBTBChestBoat(World world, double x, double y, double z, int type) {
        super(world, x, y, z, type);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CHEST_PAINTED, (byte) 0, Byte.class);
        entityData.define(DATA_CHEST_META, (byte) 0, Byte.class);
    }

    public void setChest(boolean painted, int meta) {
        entityData.set(DATA_CHEST_PAINTED, (byte) (painted ? 1 : 0));
        entityData.set(DATA_CHEST_META, (byte) (meta & 240));
    }

    public boolean isChestPainted() {
        return entityData.getByte(DATA_CHEST_PAINTED) != 0;
    }

    public int getChestMeta() {
        return entityData.getByte(DATA_CHEST_META) & 240;
    }

    public Block<?> getChestBlock() {
        return isChestPainted() ? Blocks.CHEST_PLANKS_OAK_PAINTED : Blocks.CHEST_PLANKS_OAK;
    }

    @Override
    protected boolean hasSecondSeat() {
        return false;
    }

    @Override
    protected ItemStack getBoatDrop() {
        if (!isChestPainted()) return BetterThanBoats.boatStack(getBoatType(), true);
        // The chest boat item has an oak chest, so a painted chest drops separately.
        dropItem(new ItemStack(getChestBlock(), 1, getChestMeta()), 0F);
        return BetterThanBoats.boatStack(getBoatType(), false);
    }

    /**
     * Sneak with an empty hand: take the chest out (vanilla minecart mechanic). Sneak while holding something,
     * or right-click while the seat is taken: open the chest. Otherwise sit down.
     */
    @Override
    public boolean interact(@NotNull Player player) {
        boolean emptyHand = player.inventory.getCurrentItem() == null && player.getHeldObject() == null;
        if (player.isSneaking() && emptyHand) {
            if (!world.isClientSide && isEmpty()) takeChest(player);
            return true;
        }
        if (player.isSneaking() || passenger != null) {
            if (!world.isClientSide) player.displayChestScreen(this, x, y, z);
            return true;
        }
        return super.interact(player);
    }

    private void takeChest(Player player) {
        TileEntityChest chest = new TileEntityChest();
        for (int i = 0; i < items.length; i++) {
            chest.setItem(i, items[i]);
            items[i] = null;
        }
        chest.worldObj = null;
        chest.carriedBlock = chest.getCarriedEntry(world, player, getChestBlock(), getChestMeta());
        player.setHeldObject(chest.carriedBlock);
        replaceWith(new EntityBTBBoat(world, x, y, z, getBoatType()));
    }

    @Override
    public void remove() {
        if (!world.isClientSide) {
            for (int i = 0; i < items.length; i++) {
                ItemStack stack = items[i];
                if (stack == null) continue;
                items[i] = null;
                EntityItem item = new EntityItem(world,
                    x + random.nextFloat() * 0.7 - 0.35, y + 0.3 + random.nextFloat() * 0.4, z + random.nextFloat() * 0.7 - 0.35,
                    stack);
                item.xd *= 0.5;
                item.yd *= 0.5;
                item.zd *= 0.5;
                world.entityJoinedWorld(item);
            }
        }
        super.remove();
    }

    @Override
    public int getContainerSize() {
        return items.length;
    }

    @Nullable
    @Override
    public ItemStack getItem(int slot) {
        return items[slot];
    }

    @Nullable
    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = items[slot];
        if (stack == null) return null;
        if (stack.stackSize <= amount) {
            items[slot] = null;
            return stack;
        }
        ItemStack split = stack.splitStack(amount);
        if (stack.stackSize <= 0) items[slot] = null;
        return split;
    }

    @Override
    public void setItem(int slot, @Nullable ItemStack stack) {
        items[slot] = stack;
        if (stack != null && stack.stackSize > getMaxStackSize()) stack.stackSize = getMaxStackSize();
    }

    @NotNull
    @Override
    public String getNameTranslationKey() {
        return "container.betterthanboats.chest_boat.name";
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public void setChanged() {}

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !removed && player.distanceToSqr(this) <= 64.0;
    }

    @Override
    public void sort() {
        InventorySorter.sortInventory(items);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("ChestPainted", (byte) (isChestPainted() ? 1 : 0));
        tag.putByte("ChestMeta", (byte) getChestMeta());
        ListTag list = new ListTag();
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null) continue;
            CompoundTag item = new CompoundTag();
            item.putByte("Slot", (byte) i);
            items[i].writeToNBT(item);
            list.addTag(item);
        }
        tag.put("Items", list);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setChest(tag.getByte("ChestPainted") != 0, tag.getByte("ChestMeta") & 255);
        items = new ItemStack[27];
        ListTag list = tag.getList("Items");
        for (int i = 0; i < list.tagCount(); i++) {
            CompoundTag item = (CompoundTag) list.tagAt(i);
            int slot = item.getByte("Slot") & 255;
            if (slot < items.length) items[slot] = ItemStack.readItemStackFromNbt(item);
        }
    }
}
