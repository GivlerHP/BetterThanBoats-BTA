package ru.givler.betterthanboats.entity;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.net.entity.EntityTracker;
import net.minecraft.core.net.entity.EntityTrackerEntry;
import net.minecraft.core.net.entity.ITrackedEntry;
import net.minecraft.core.net.entity.IVehicleEntry;
import net.minecraft.core.net.entity.entries.NetEntryBoat;
import net.minecraft.core.net.packet.PacketAddEntity;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Spawns mod boats and back seats on clients. Custom network type ids can clash with other mods, so everything
 * goes under the vanilla boat type: vanilla boats send no metadata, ours send the boat type plus flags.
 */
public final class BoatNetEntry implements IVehicleEntry<EntityBTBBoat>, ITrackedEntry<EntityBTBBoat> {
    /** Network type of the vanilla boat in {@link net.minecraft.core.net.entity.NetEntityHandler}. */
    public static final int VANILLA_BOAT_TYPE = 10;
    static final int CHEST = 32, SEAT = 64;
    private final NetEntryBoat vanilla = new NetEntryBoat();

    @NotNull
    @Override
    public Class<EntityBTBBoat> getAppliedClass() {
        return EntityBTBBoat.class;
    }

    @Override
    public int getTrackingDistance() {
        return 160;
    }

    @Override
    public int getMovementPacketDelay() {
        return 1;
    }

    @Override
    public boolean sendMotionUpdates() {
        return false;
    }

    @Override
    public void onEntityTracked(EntityTracker tracker, EntityTrackerEntry entry, EntityBTBBoat boat) {}

    @Override
    public Entity getEntity(World world, double x, double y, double z, int metadata, boolean hasVelocity,
                            double xd, double yd, double zd, Entity owner, @Nullable CompoundTag tag) {
        if (metadata < 0) return vanilla.getEntity(world, x, y, z, metadata, hasVelocity, xd, yd, zd, owner, tag);
        if ((metadata & SEAT) != 0) {
            EntityBTBBoatSeat seat = new EntityBTBBoatSeat(world);
            seat.setPos(x, y, z);
            return seat;
        }
        int type = metadata;
        return (type & CHEST) != 0
            ? new EntityBTBChestBoat(world, x, y, z, type & ~CHEST)
            : new EntityBTBBoat(world, x, y, z, type);
    }

    @Override
    public PacketAddEntity getSpawnPacket(EntityTrackerEntry tracker, EntityBTBBoat boat) {
        int type = boat.getBoatType();
        return new PacketAddEntity(boat, boat instanceof EntityBTBChestBoat ? type | CHEST : type);
    }
}
