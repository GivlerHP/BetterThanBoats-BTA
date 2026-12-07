package ru.givler.betterthanboats.entity;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.primitives.AABBdc;

/**
 * Invisible back seat. BTA entities carry a single passenger, so the second passenger rides this entity,
 * which follows its boat and is never saved.
 */
public class EntityBTBBoatSeat extends Entity {
    private static final int DATA_BOAT = 17;
    @Nullable
    private EntityBTBBoat boat;

    public EntityBTBBoatSeat(World world) {
        super(world);
        setSize(0.01F, 0.01F);
        heightOffset = 0F;
        setNoPhysics(true);
    }

    public EntityBTBBoatSeat(World world, EntityBTBBoat boat) {
        this(world);
        setBoat(boat);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_BOAT, 0, Integer.class);
    }

    private void setBoat(@Nullable EntityBTBBoat value) {
        boat = value;
        if (value != null) {
            entityData.set(DATA_BOAT, value.id);
            value.setSecondSeat(this);
        }
    }

    @Nullable
    public EntityBTBBoat getBoat() {
        return boat;
    }

    private void findBoat() {
        if (boat != null || !world.isClientSide) return;
        int boatId = entityData.getInt(DATA_BOAT);
        for (Entity entity : world.entities) {
            if (entity.id == boatId && entity instanceof EntityBTBBoat found) {
                setBoat(found);
                return;
            }
        }
    }

    void copyFromBoat() {
        if (boat == null) return;
        setPos(boat.x, boat.y, boat.z);
        xo = boat.xo;
        yo = boat.yo;
        zo = boat.zo;
        yRot = boat.yRot;
        xRot = boat.xRot;
        yRotO = boat.yRotO;
        xRotO = boat.xRotO;
    }

    @Override
    public void tick() {
        findBoat();
        if (boat == null) {
            // The client may receive the seat a moment before its boat.
            if (!world.isClientSide || tickCount++ > 100) remove();
            return;
        }
        if (boat.removed || boat.getSecondSeat() != this || !boat.hasSecondSeat()) {
            if (!world.isClientSide) {
                if (passenger != null) passenger.startRiding(null);
                remove();
            }
            return;
        }
        baseTick();
        copyFromBoat();
    }

    @Override
    public void positionRider() {
        if (boat != null && passenger != null) boat.positionSecondPassenger(passenger);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        copyFromBoat();
    }

    @Override
    public void lerpMotion(double xd, double yd, double zd) {}

    @Override
    public float getYRotDelta() {
        return boat != null ? boat.getYRotDelta() : 0F;
    }

    @Override
    public void moveExitingEntity(@NotNull Entity entity) {
        if (boat != null) boat.placeDismounted(entity);
        else super.moveExitingEntity(entity);
    }

    @Override
    public Entity ejectRider() {
        Entity entity = passenger;
        if (entity == null) return null;
        passenger = null;
        entity.vehicle = null;
        moveExitingEntity(entity);
        return entity;
    }

    @Override
    public boolean hurt(Entity attacker, int damage, DamageType type) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABBdc getCollisionAABB() {
        return null;
    }

    @Override
    public boolean save(@NotNull CompoundTag tag) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance, double viewDistanceModifier) {
        return false;
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {}
}
