package ru.givler.betterthanboats.entity;

import net.minecraft.core.net.entity.EntityTracker;
import net.minecraft.core.net.entity.EntityTrackerEntry;
import net.minecraft.core.net.entity.ITrackedEntry;
import net.minecraft.core.net.entity.IPacketEntry;
import net.minecraft.core.net.packet.PacketAddEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Tracks back seats. The spawn packet reuses the vanilla boat type with the seat flag, and {@link BoatNetEntry}
 * creates the seat on the client; the seat then finds its boat through synced data.
 */
public final class SeatNetEntry implements IPacketEntry<EntityBTBBoatSeat>, ITrackedEntry<EntityBTBBoatSeat> {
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
    public PacketAddEntity getSpawnPacket(EntityTrackerEntry tracker, EntityBTBBoatSeat seat) {
        return new PacketAddEntity(seat, BoatNetEntry.SEAT).setType(BoatNetEntry.VANILLA_BOAT_TYPE);
    }
}
