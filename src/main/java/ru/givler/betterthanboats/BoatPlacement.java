package ru.givler.betterthanboats;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.Nullable;
import org.joml.primitives.AABBd;
import ru.givler.betterthanboats.entity.EntityBTBBoat;
import ru.givler.betterthanboats.entity.EntityBTBChestBoat;

/** Shared placement for the vanilla boat item and the mod boat items. */
public final class BoatPlacement {
    private BoatPlacement() {}

    /** @param chestKind chest kind for a chest boat, or -1 for a plain boat */
    public static EntityBTBBoat create(World world, int type, int chestKind, double x, double y, double z) {
        if (chestKind < 0) return new EntityBTBBoat(world, x, y, z, type);
        EntityBTBChestBoat boat = new EntityBTBChestBoat(world, x, y, z, type);
        boat.setChestKind(chestKind);
        return boat;
    }

    public static boolean place(ItemStack stack, World world, @Nullable Player player, TilePosc blockPos, int type, int chestKind) {
        TilePos pos = new TilePos(blockPos);
        if (world.getBlockType(pos) == Blocks.LAYER_SNOW) pos.y--;
        EntityBTBBoat boat = create(world, type, chestKind, pos.x + 0.5, pos.y + 1.0, pos.z + 0.5);
        float yaw = player != null ? player.yRot : 0F;
        boat.moveTo(boat.x, boat.y, boat.z, yaw, 0F);
        if (!world.getCubes(boat, MathHelper.aabbGrow(boat.bb, -0.1, -0.1, -0.1, new AABBd())).isEmpty()) return false;
        if (!world.isClientSide) world.entityJoinedWorld(boat);
        stack.consumeItem(player);
        return true;
    }

    public static void dispense(ItemStack stack, World world, TilePosc blockPos, Direction direction,
                                double offX, double offY, double offZ, int type, int chestKind) {
        double x = blockPos.x() + offX + direction.offsetX();
        double y = blockPos.y() + offY + direction.offsetY();
        double z = blockPos.z() + offZ + direction.offsetZ();
        stack.consumeItem(null);
        EntityBTBBoat boat = create(world, type, chestKind, x, y, z);
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.offsetX(), direction.offsetZ()));
        boat.moveTo(x, y, z, yaw, 0F);
        world.entityJoinedWorld(boat);
    }
}
