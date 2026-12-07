package ru.givler.betterthanboats.entity;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.net.entity.EntityTracker;
import net.minecraft.core.net.entity.EntityTrackerEntry;
import net.minecraft.core.net.entity.ITrackedEntry;
import net.minecraft.core.net.entity.IVehicleEntry;
import net.minecraft.core.net.packet.PacketAddEntity;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Spawns boats on clients. The metadata is the boat type, plus 32 for chest boats. */
public final class BoatNetEntry implements IVehicleEntry<EntityBTBBoat>, ITrackedEntry<EntityBTBBoat> {
    private static final int CHEST = 32;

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
        int type = Math.max(metadata, 0);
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
