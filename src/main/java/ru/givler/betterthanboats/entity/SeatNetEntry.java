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

/** Spawns back seats on clients; the seat finds its boat through synced data. */
public final class SeatNetEntry implements IVehicleEntry<EntityBTBBoatSeat>, ITrackedEntry<EntityBTBBoatSeat> {
    @NotNull
    @Override
    public Class<EntityBTBBoatSeat> getAppliedClass() {
        return EntityBTBBoatSeat.class;
    }

    @Override
    public int getTrackingDistance() {
        return 160;
    }

    @Override
    public int getMovementPacketDelay() {
        return 20;
    }

    @Override
    public boolean sendMotionUpdates() {
        return false;
    }

    @Override
    public void onEntityTracked(EntityTracker tracker, EntityTrackerEntry entry, EntityBTBBoatSeat seat) {}

    @Override
    public Entity getEntity(World world, double x, double y, double z, int metadata, boolean hasVelocity,
                            double xd, double yd, double zd, Entity owner, @Nullable CompoundTag tag) {
        EntityBTBBoatSeat seat = new EntityBTBBoatSeat(world);
        seat.setPos(x, y, z);
        return seat;
    }

    @Override
    public PacketAddEntity getSpawnPacket(EntityTrackerEntry tracker, EntityBTBBoatSeat seat) {
        return new PacketAddEntity(seat);
    }
}
