package ru.givler.betterthanboats;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.IPainted;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DyeColor;

/**
 * Boat wood types. Type 0 is oak, types 1..16 are painted planks in block-meta order (white first).
 * Every boat uses the same grayscale texture tinted with the average color of its planks.
 */
public final class BoatWood {
    public static final int OAK = 0;
    public static final int COUNT = 17;

    /** Average color of each plank texture in BTA 8.0.1, indexed by boat type. */
    private static final int[] PLANK_COLORS = new int[COUNT];
    /** Divisors match the scale used when the grayscale textures were generated. */
    private static final float ENTITY_DIVISOR = 0.513F * 1.8F;
    private static final float ITEM_DIVISOR = 0.513F * 1.6F;

    static {
        PLANK_COLORS[OAK] = 0x9C7F4E;
        set(DyeColor.WHITE, 0xC8C4AF);
        set(DyeColor.ORANGE, 0xD69547);
        set(DyeColor.MAGENTA, 0xBD72A1);
        set(DyeColor.LIGHT_BLUE, 0x8DBBDC);
        set(DyeColor.YELLOW, 0xE4D26C);
        set(DyeColor.LIME, 0x99CC6F);
        set(DyeColor.PINK, 0xE9BAB2);
        set(DyeColor.GRAY, 0x717171);
        set(DyeColor.SILVER, 0x999999);
        set(DyeColor.CYAN, 0x5A8888);
        set(DyeColor.PURPLE, 0x8B63A6);
        set(DyeColor.BLUE, 0x58689E);
        set(DyeColor.BROWN, 0x7D5C37);
        set(DyeColor.GREEN, 0x6D9651);
        set(DyeColor.RED, 0xC75142);
        set(DyeColor.BLACK, 0x45433F);
    }

    private BoatWood() {}

    private static void set(DyeColor color, int rgb) {
        PLANK_COLORS[typeOf(color)] = rgb;
    }

    public static int clamp(int type) {
        return type < 0 || type >= COUNT ? OAK : type;
    }

    public static boolean isPainted(int type) {
        return clamp(type) != OAK;
    }

    public static int typeOf(DyeColor color) {
        return color.blockMeta + 1;
    }

    public static DyeColor color(int type) {
        return DyeColor.colorFromBlockMeta(clamp(type) - 1);
    }

    /** Language key fragment, for example {@code oak} or {@code painted.red}. */
    public static String key(int type) {
        return isPainted(type) ? "painted." + color(type).colorID : "oak";
    }

    public static ItemStack planks(int type) {
        if (!isPainted(type)) return new ItemStack(Blocks.PLANKS_OAK);
        Block<?> planks = Blocks.PLANKS_OAK_PAINTED;
        return new ItemStack(planks, 1, ((IPainted) planks.getLogic()).toMetadata(color(type)));
    }

    public static Block<?> chestBlock(int type) {
        return isPainted(type) ? Blocks.CHEST_PLANKS_OAK_PAINTED : Blocks.CHEST_PLANKS_OAK;
    }

    public static int chestMeta(int type) {
        if (!isPainted(type)) return 0;
        return ((IPainted) Blocks.CHEST_PLANKS_OAK_PAINTED.getLogic()).toMetadata(color(type));
    }

    public static ItemStack chest(int type) {
        return new ItemStack(chestBlock(type), 1, chestMeta(type));
    }

    /** Chest kinds use the boat type numbering: 0 is the oak chest, 1..16 are painted chests. */
    public static int chestKind(int blockId, int meta) {
        if (blockId != Blocks.CHEST_PLANKS_OAK_PAINTED.id()) return OAK;
        return typeOf(((IPainted) Blocks.CHEST_PLANKS_OAK_PAINTED.getLogic()).fromMetadata(meta));
    }

    /** Chest kind of a chest item, or -1 if the stack is not a plank chest. */
    public static int chestKind(ItemStack stack) {
        if (stack == null) return -1;
        if (stack.itemID == Blocks.CHEST_PLANKS_OAK.id()) return OAK;
        if (stack.itemID == Blocks.CHEST_PLANKS_OAK_PAINTED.id()) return chestKind(stack.itemID, stack.getMetadata());
        return -1;
    }

    /** Tint for the grayscale entity texture as {r, g, b}. */
    public static float[] entityTint(int type) {
        return tint(type, ENTITY_DIVISOR);
    }

    /** Tint for the grayscale item icon as 0xRRGGBB. */
    public static int itemTint(int type) {
        float[] c = tint(type, ITEM_DIVISOR);
        return Math.round(c[0] * 255) << 16 | Math.round(c[1] * 255) << 8 | Math.round(c[2] * 255);
    }

    private static float[] tint(int type, float divisor) {
        int rgb = PLANK_COLORS[clamp(type)];
        return new float[] {
            Math.min(1F, (rgb >> 16 & 255) / 255F / divisor),
            Math.min(1F, (rgb >> 8 & 255) / 255F / divisor),
            Math.min(1F, (rgb & 255) / 255F / divisor)
        };
    }
}
