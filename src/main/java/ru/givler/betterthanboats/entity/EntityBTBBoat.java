package ru.givler.betterthanboats.entity;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.Global;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicFluid;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.block.motion.CarriedBlock;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobAnimal;
import net.minecraft.core.entity.animal.MobChicken;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.entity.vehicle.EntityBoat;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.packet.PacketVehicleControl;
import net.minecraft.core.player.gamemode.Gamemodes;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.LightIndexHelper;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import ru.givler.betterthanboats.BetterThanBoats;
import ru.givler.betterthanboats.BoatWood;

import java.util.List;

/**
 * 1.9-style boat ported from MoreBeyondOrdinary. It extends the vanilla boat so that BTA code that checks for
 * boats (algae, cactus, hot worlds, statistics, the local player's controls) keeps working.
 * <p>
 * Yaw follows the player convention: forward is {@code (-sin yaw, cos yaw)}. The client that drives the boat
 * simulates it and sends its position to the server, which validates and accepts it. Everyone else interpolates.
 */
public class EntityBTBBoat extends EntityBoat {
    public static final float VISUAL_Y_OFFSET = 0.1875F;
    private static final double ROW_STEP = 0.3926991F;
    private static final int DATA_HIT = 17, DATA_FORWARD = 18, DATA_DAMAGE = 19, DATA_TYPE = 21;
    private static final int DATA_PADDLE_LEFT = 24, DATA_PADDLE_RIGHT = 25;

    private final float[] paddlePositions = new float[2];
    private float deltaRotation, landFriction;
    private int outOfControlTicks;
    private double waterLevel;
    private Status status, previousStatus;
    private boolean leftInput, rightInput, forwardInput, backInput;
    private EntityBTBBoatSeat secondSeat;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw, lerpPitch;
    private int lerpSteps;
    /** Distance of the last accepted driver packet, used to allow acceleration. */
    private double lastAcceptedDistance;
    private final TilePos queryPos = new TilePos();

    public EntityBTBBoat(World world) {
        super(world);
        setSize(1.375F, 0.5625F);
        heightOffset = 0F;
        sendAdditionalData = false;
        setPos(x, y, z);
    }

    public EntityBTBBoat(World world, double x, double y, double z, int type) {
        this(world);
        setPos(x, y, z);
        xo = x;
        yo = y;
        zo = z;
        setBoatType(type);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_HIT, 0, Integer.class);
        entityData.define(DATA_FORWARD, 1, Integer.class);
        entityData.define(DATA_DAMAGE, 0, Integer.class);
        entityData.define(DATA_TYPE, (byte) 0, Byte.class);
        entityData.define(DATA_PADDLE_LEFT, (byte) 0, Byte.class);
        entityData.define(DATA_PADDLE_RIGHT, (byte) 0, Byte.class);
    }

    // ---------------------------------------------------------------- synced state

    public int getBoatType() {
        return BoatWood.clamp(entityData.getByte(DATA_TYPE));
    }

    public void setBoatType(int type) {
        entityData.set(DATA_TYPE, (byte) BoatWood.clamp(type));
    }

    public int getTimeSinceHit() {
        return entityData.getInt(DATA_HIT);
    }

    public void setTimeSinceHit(int value) {
        entityData.set(DATA_HIT, value);
    }

    public int getForwardDirection() {
        return entityData.getInt(DATA_FORWARD);
    }

    public void setForwardDirection(int value) {
        entityData.set(DATA_FORWARD, value);
    }

    public int getDamageTaken() {
        return entityData.getInt(DATA_DAMAGE);
    }

    public void setDamageTaken(int value) {
        entityData.set(DATA_DAMAGE, value);
    }

    public boolean getPaddleState(int side) {
        return entityData.getByte(side == 0 ? DATA_PADDLE_LEFT : DATA_PADDLE_RIGHT) == 1 && passenger != null;
    }

    public void setPaddleState(boolean left, boolean right) {
        byte l = (byte) (left ? 1 : 0), r = (byte) (right ? 1 : 0);
        if (entityData.getByte(DATA_PADDLE_LEFT) != l) entityData.set(DATA_PADDLE_LEFT, l);
        if (entityData.getByte(DATA_PADDLE_RIGHT) != r) entityData.set(DATA_PADDLE_RIGHT, r);
    }

    public int getPaddleBits() {
        return (getPaddleState(0) ? 1 : 0) | (getPaddleState(1) ? 2 : 0);
    }

    public float getRowingTime(int side, float partial) {
        if (!getPaddleState(side)) return 0F;
        float position = paddlePositions[side];
        return (float) MathHelper.lerp(position - ROW_STEP, position, MathHelper.clamp(partial, 0F, 1F));
    }

    public float getVisualYOffset() {
        return onGround || status == Status.ON_LAND ? 0F : VISUAL_Y_OFFSET;
    }

    // ---------------------------------------------------------------- seats

    protected boolean hasSecondSeat() {
        return true;
    }

    @Nullable
    public EntityBTBBoatSeat getSecondSeat() {
        return secondSeat;
    }

    void setSecondSeat(EntityBTBBoatSeat seat) {
        secondSeat = seat;
    }

    @Nullable
    public Entity getSecondPassenger() {
        return secondSeat != null && !secondSeat.removed ? secondSeat.passenger : null;
    }

    private EntityBTBBoatSeat ensureSecondSeat() {
        if (world.isClientSide || !hasSecondSeat()) return secondSeat;
        if (secondSeat == null || secondSeat.removed) {
            EntityBTBBoatSeat seat = new EntityBTBBoatSeat(world, this);
            seat.copyFromBoat();
            world.entityJoinedWorld(seat);
        }
        return secondSeat;
    }

    public boolean isBoatPassenger(@Nullable Entity entity) {
        if (entity == null) return false;
        return entity == passenger || entity == secondSeat || entity instanceof EntityBTBBoatSeat
            || entity.vehicle == this || secondSeat != null && entity.vehicle == secondSeat;
    }

    private boolean canCarry(Mob animal) {
        return animal.bbWidth < bbWidth && animal.isAlive() && animal.isPushable()
            && animal.vehicle == null && animal.passenger == null;
    }

    /** Puts an animal into the free back seat. */
    private boolean boardAnimal(Mob animal) {
        if (outOfControlTicks >= 60 || !canCarry(animal)) return false;
        EntityBTBBoatSeat seat = ensureSecondSeat();
        if (seat == null || seat.passenger != null) return false;
        animal.startRiding(seat);
        seat.positionRider();
        return true;
    }

    private void pickUpNearbyAnimals() {
        if (!hasSecondSeat() || getSecondPassenger() != null) return;
        AABBd area = MathHelper.aabbGrow(bb, 0.2, -0.01, 0.2, new AABBd());
        for (MobAnimal animal : world.getEntitiesWithinAABB(MobAnimal.class, area)) {
            if (boardAnimal(animal)) return;
        }
    }

    @Override
    public boolean interact(@NotNull Player player) {
        if (player.isSneaking()) {
            // Vanilla BTA minecart mechanic: sneak-right-click with a carried chest puts it in.
            if (!world.isClientSide && player.getHeldObject() instanceof CarriedBlock carried
                && carried.entity instanceof TileEntityChest chest && isEmpty()) {
                EntityBTBChestBoat boat = new EntityBTBChestBoat(world, x, y, z, getBoatType());
                boat.setChest(carried.blockId == Blocks.CHEST_PLANKS_OAK_PAINTED.id(), carried.metadata & 240);
                for (int i = 0; i < boat.getContainerSize(); i++) {
                    boat.setItem(i, chest.getItem(i));
                    chest.setItem(i, null);
                }
                player.setHeldObject(null);
                replaceWith(boat);
            }
            return true;
        }
        if (outOfControlTicks >= 60 || isBoatPassenger(player)) return true;
        if (world.isClientSide) return true;
        if (passenger == null) {
            player.startRiding(this);
        } else if (hasSecondSeat()) {
            EntityBTBBoatSeat seat = ensureSecondSeat();
            if (seat != null && seat.passenger == null) player.startRiding(seat);
        }
        return true;
    }

    /** True when nobody sits in the boat. */
    protected boolean isEmpty() {
        return passenger == null && getSecondPassenger() == null;
    }

    /** Swaps this boat for another one in the same place, for adding or taking the chest. */
    protected void replaceWith(EntityBTBBoat other) {
        other.moveTo(x, y, z, yRot, xRot);
        other.xd = xd;
        other.yd = yd;
        other.zd = zd;
        remove();
        world.entityJoinedWorld(other);
    }

    // ---------------------------------------------------------------- ticking

    /** True when this game instance owns the boat physics. */
    private boolean simulatesLocally() {
        if (world.isClientSide) return passenger != null && !passenger.lerpVehicleMotion();
        // A dedicated server receives positions from the client that drives the boat.
        return !(passenger instanceof Player && passenger.lerpVehicleMotion());
    }

    private boolean isLocalDriverClient() {
        return world.isClientSide && passenger != null && !passenger.lerpVehicleMotion();
    }

    @Override
    public void tick() {
        previousStatus = status;
        status = getBoatStatus();
        if (status == Status.UNDER_WATER || status == Status.UNDER_FLOWING_WATER) outOfControlTicks++;
        else outOfControlTicks = 0;
        if (!world.isClientSide && outOfControlTicks >= 60) {
            if (passenger != null) passenger.startRiding(null);
            Entity second = getSecondPassenger();
            if (second != null) second.startRiding(null);
        }
        if (getTimeSinceHit() > 0) setTimeSinceHit(getTimeSinceHit() - 1);
        if (getDamageTaken() > 0) setDamageTaken(getDamageTaken() - 1);

        baseTick();
        tickLerp();
        if (!world.isClientSide) {
            ensureSecondSeat();
            pickUpNearbyAnimals();
        }

        if (simulatesLocally()) {
            updateMotion();
            leftInput = rightInput = forwardInput = backInput = false;
            // The local player reports its input through controlBoat().
            if (passenger != null) passenger.handleSpecialVehicleControl();
            controlBoat();
            move(xd, yd, zd);
        } else {
            xd = yd = zd = 0;
            deltaRotation = 0;
        }

        for (int side = 0; side < 2; side++) {
            float before = paddlePositions[side];
            paddlePositions[side] = getPaddleState(side) ? before + (float) ROW_STEP : 0F;
            playPaddleSound(side, before);
        }

        spawnWakeParticles();
        if (!world.isClientSide) breakBoatBreakableBlocks();
        if (passenger != null && passenger.removed) passenger = null;
        if (isLocalDriverClient()) {
            BetterThanBoats.clientSender.accept(new PacketVehicleControl(id, x, y, z, yRot, getPaddleBits()));
        }
    }

    private void tickLerp() {
        if (!world.isClientSide || lerpSteps <= 0 || isLocalDriverClient()) return;
        double nx = x + (lerpX - x) / lerpSteps;
        double ny = y + (lerpY - y) / lerpSteps;
        double nz = z + (lerpZ - z) / lerpSteps;
        yRot += MathHelper.normalizeRotation(lerpYaw - yRot) / lerpSteps;
        xRot += (lerpPitch - xRot) / lerpSteps;
        lerpSteps--;
        setPos(nx, ny, nz);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yRot;
        lerpPitch = xRot;
        lerpSteps = 5;
    }

    @Override
    public void lerpMotion(double xd, double yd, double zd) {
        // Motion is simulated by the driver only; everyone else interpolates positions.
    }

    /** Input from the local player: {@code forward} and {@code strafe} are negated by BTA. */
    @Override
    public void controlBoat(float forward, float strafe) {
        forwardInput = forward < 0;
        backInput = forward > 0;
        leftInput = strafe < 0;
        rightInput = strafe > 0;
    }

    private void controlBoat() {
        if (passenger == null) {
            setPaddleState(false, false);
            return;
        }
        float acceleration = 0;
        if (leftInput) deltaRotation -= 1;
        if (rightInput) deltaRotation += 1;
        if (rightInput != leftInput && !forwardInput && !backInput) acceleration += 0.005F;
        yRot += deltaRotation;
        if (forwardInput) acceleration += 0.04F;
        if (backInput) acceleration -= 0.005F;
        xd += MathHelper.sin(-yRot * MathHelper.DEG_TO_RAD) * acceleration;
        zd += MathHelper.cos(yRot * MathHelper.DEG_TO_RAD) * acceleration;
        setPaddleState(rightInput || forwardInput, leftInput || forwardInput);
    }

    private void updateMotion() {
        double gravity = -0.04, buoyancy = 0;
        float momentum = 0.05F;
        if (previousStatus == Status.IN_AIR && status != Status.IN_AIR && status != Status.ON_LAND) {
            setPos(x, getWaterLevelAbove() - bbHeight + 0.101, z);
            yd = 0;
            status = Status.IN_WATER;
            return;
        }
        switch (status) {
            case IN_WATER -> {
                buoyancy = (waterLevel - bb.minY) / bbHeight;
                momentum = 0.9F;
            }
            case UNDER_FLOWING_WATER -> {
                gravity = -0.0007;
                momentum = 0.9F;
            }
            case UNDER_WATER -> {
                buoyancy = 0.01;
                momentum = 0.45F;
            }
            case IN_AIR -> momentum = 0.9F;
            case ON_LAND -> momentum = landFriction;
        }
        xd *= momentum;
        zd *= momentum;
        deltaRotation *= momentum;
        yd += gravity;
        if (buoyancy > 0) {
            yd += buoyancy * 0.06153846;
            yd *= 0.75;
        }
    }

    private Status getBoatStatus() {
        Status underwater = getUnderwaterStatus();
        if (underwater != null) {
            waterLevel = bb.maxY;
            return underwater;
        }
        if (checkInWater()) return Status.IN_WATER;
        landFriction = getLandFriction();
        return landFriction > 0 ? Status.ON_LAND : Status.IN_AIR;
    }

    private float getLandFriction() {
        int y = MathHelper.floor(bb.minY - 0.01);
        int count = 0;
        float total = 0;
        for (int x = MathHelper.floor(bb.minX); x < MathHelper.ceil(bb.maxX); x++) {
            for (int z = MathHelper.floor(bb.minZ); z < MathHelper.ceil(bb.maxZ); z++) {
                Block<?> block = world.getBlock(x, y, z);
                if (block != null && block.getMaterial().isSolid()) {
                    total += block.friction;
                    count++;
                }
            }
        }
        return count == 0 ? 0 : total / count;
    }

    private boolean isWater(int x, int y, int z) {
        Material material = world.getBlockMaterial(x, y, z);
        return material == Materials.WATER;
    }

    private float liquidHeight(int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & 7) == 0 && isWater(x, y + 1, z)) return y + 1F;
        return y + 1F - BlockLogicFluid.getHeight(meta);
    }

    private boolean checkInWater() {
        int y = MathHelper.floor(bb.minY);
        waterLevel = -Double.MAX_VALUE;
        boolean inWater = false;
        for (int x = MathHelper.floor(bb.minX); x < MathHelper.ceil(bb.maxX); x++) {
            for (int z = MathHelper.floor(bb.minZ); z < MathHelper.ceil(bb.maxZ); z++) {
                if (isWater(x, y, z)) {
                    float level = liquidHeight(x, y, z);
                    waterLevel = Math.max(waterLevel, level);
                    inWater |= bb.minY < level;
                }
            }
        }
        return inWater;
    }

    @Nullable
    private Status getUnderwaterStatus() {
        double top = bb.maxY + 0.001;
        int y = MathHelper.floor(bb.maxY);
        for (int x = MathHelper.floor(bb.minX); x < MathHelper.ceil(bb.maxX); x++) {
            for (int z = MathHelper.floor(bb.minZ); z < MathHelper.ceil(bb.maxZ); z++) {
                if (isWater(x, y, z) && top < liquidHeight(x, y, z)) {
                    return world.getBlockMetadata(x, y, z) != 0 ? Status.UNDER_FLOWING_WATER : Status.UNDER_WATER;
                }
            }
        }
        return null;
    }

    private float getWaterLevelAbove() {
        int y = MathHelper.floor(bb.maxY);
        int bx = MathHelper.floor(x), bz = MathHelper.floor(z);
        for (int test = y; test < y + 5; test++) {
            if (!isWater(bx, test, bz)) return test;
        }
        return y + 5;
    }

    /**
     * 1:1 port of the splash particles in vanilla {@code EntityBoat.tick()}. Vanilla passes the boat velocity and
     * spawns at {@code y - 0.125}, which is the waterline of the vanilla boat; this boat floats deeper, so the
     * waterline is used directly. Particles are local, so every client spawns its own from the real displacement.
     */
    private void spawnWakeParticles() {
        if (status != Status.IN_WATER) return;
        double vx = x - xo, vy = y - yo, vz = z - zo;
        // ParticleSplash switches to a flat jet when the vertical speed is exactly zero; vanilla boats always bob.
        if (vy == 0) vy = 1.0E-4;
        double horizontalSpeed = Math.sqrt(vx * vx + vz * vz);
        if (horizontalSpeed <= 0.15) return;
        double vanillaYaw = yRot - 90F;
        double d12 = Math.cos(vanillaYaw * Math.PI / 180.0);
        double d15 = Math.sin(vanillaYaw * Math.PI / 180.0);
        double py = waterLevel;
        for (int i1 = 0; i1 < 1.0 + horizontalSpeed * 60.0; i1++) {
            double d18 = random.nextFloat() * 2.0F - 1.0F;
            double d20 = (random.nextInt(2) * 2 - 1) * 0.6;
            if (random.nextBoolean()) {
                double posX = x - d12 * d18 * 0.8 + d15 * d20;
                double posZ = z - d15 * d18 * 0.8 - d12 * d20;
                world.spawnParticle("splash", posX, py, posZ, vx, vy, vz, world.dimension.id, false);
            } else {
                double posX = x + d12 + d15 * d18 * 0.7;
                double posZ = z + d15 - d12 * d18 * 0.7;
                world.spawnParticle("splash", posX, py, posZ, vx, vy, vz, world.dimension.id, false);
            }
        }
    }

    /**
     * One paddle sound per stroke, as in 1.9. Played by the side that owns the world (server or singleplayer),
     * which broadcasts it to nearby players, so clients never play it twice.
     */
    private void playPaddleSound(int side, float before) {
        if (world.isClientSide || !getPaddleState(side) || status != Status.IN_WATER) return;
        double cycle = Math.PI * 2;
        if (Math.floor(before / cycle) != Math.floor(paddlePositions[side] / cycle)) {
            world.playSoundAtEntity(null, this, BetterThanBoats.ID + ":paddle", 1.0F, 0.8F + random.nextFloat() * 0.4F);
        }
    }

    private void spawnHitParticles() {
        int count = random.nextInt(8) + 1;
        net.minecraft.core.item.ItemStack planks = BoatWood.planks(getBoatType());
        int data = net.minecraft.core.util.helper.BlockParticleHelper.encodeBlockData(
            planks.itemID, planks.getMetadata(), net.minecraft.core.util.helper.Side.BOTTOM);
        for (int i = 0; i < count; i++) world.spawnParticle("block", x, bb.maxY, z, xd, yd, zd, data, false);
    }

    private void breakBoatBreakableBlocks() {
        for (int i = 0; i < 4; i++) {
            int bx = MathHelper.floor(x + (i % 2 - 0.5) * 0.8);
            int by = MathHelper.floor(y);
            int bz = MathHelper.floor(z + (i / 2 - 0.5) * 0.8);
            Block<?> block = world.getBlock(bx, by, bz);
            if (block != null && block.hasTag(BlockTags.BOAT_BREAKS)) world.setBlockWithNotify(bx, by, bz, 0);
        }
    }

    // ---------------------------------------------------------------- passengers

    protected float driverOffset() {
        return 0.2F;
    }

    @Override
    public void positionRider() {
        if (passenger != null) placePassenger(passenger, driverOffset());
    }

    void positionSecondPassenger(Entity entity) {
        placePassenger(entity, -0.6F);
    }

    private void placePassenger(Entity entity, float offset) {
        float yawRad = yRot * MathHelper.DEG_TO_RAD;
        entity.setPos(x - Math.sin(yawRad) * offset,
            y + getRideHeight() + entity.getRidingHeight() + getVisualYOffset(),
            z + Math.cos(yawRad) * offset);
        clampView(entity);
        if (entity instanceof Mob mob && !(entity instanceof Player)) {
            // Being carried is not walking.
            mob.walkAnimSpeed = mob.walkAnimSpeedO = 0;
            if (mob instanceof MobChicken chicken) {
                chicken.flap = chicken.oFlap = 0;
                chicken.flapSpeed = chicken.oFlapSpeed = 0;
            }
        }
    }

    /** Keeps passengers looking within 90 degrees of the bow and turns their body with the boat. */
    public void clampView(Entity rider) {
        if (rider.vehicle != this && (secondSeat == null || rider.vehicle != secondSeat)) return;
        float yaw = yRot + MathHelper.clamp(MathHelper.wrapDegrees(rider.yRot - yRot), -90F, 90F);
        rider.yRotO += MathHelper.wrapDegrees(yaw - rider.yRot);
        rider.yRot = yaw;
        if (rider instanceof Mob mob) mob.yBodyRot = yRot;
    }

    @Override
    public double getRideHeight() {
        return 0;
    }

    @Override
    public float getYRotDelta() {
        return (float) MathHelper.normalizeRotation((double) (yRot - yRotO));
    }

    @Override
    public void moveExitingEntity(@NotNull Entity entity) {
        placeDismounted(entity);
    }

    @Override
    public Entity ejectRider() {
        Entity entity = passenger;
        if (entity == null) return null;
        passenger = null;
        entity.vehicle = null;
        placeDismounted(entity);
        return entity;
    }

    /** Places an entity leaving the boat next to it, preferring the sides. */
    void placeDismounted(Entity entity) {
        double yawRad = Math.toRadians(yRot);
        double sideX = Math.cos(yawRad), sideZ = Math.sin(yawRad);
        double forwardX = -Math.sin(yawRad), forwardZ = Math.cos(yawRad);
        double[][] directions = {{sideX, sideZ}, {-sideX, -sideZ}, {forwardX, forwardZ}, {-forwardX, -forwardZ}};
        double distance = bbWidth / 2.0 + entity.bbWidth / 2.0 + 0.3;
        for (double[] direction : directions) {
            double tx = x + direction[0] * distance, tz = z + direction[1] * distance;
            for (double ty : new double[] {bb.minY, bb.maxY + 0.1, bb.minY + 1}) {
                entity.moveTo(tx, ty, tz, entity.yRot, entity.xRot);
                if (world.getCubes(entity, entity.bb).isEmpty() && !world.isAABBInMaterial(entity.bb, Materials.WATER)) return;
            }
        }
        entity.moveTo(x, bb.maxY + 0.1, z, entity.yRot, entity.xRot);
    }

    // ---------------------------------------------------------------- networking

    /**
     * Applies a position reported by the client that drives this boat. Returns false when the move is rejected,
     * in which case the caller sends the server position back to the driver.
     */
    public boolean acceptDriverMove(Player driver, double nx, double ny, double nz, float yaw, int paddles) {
        if (passenger != driver || removed || !Double.isFinite(nx) || !Double.isFinite(ny) || !Double.isFinite(nz)
            || !Float.isFinite(yaw)) return false;
        double dx = nx - x, dy = ny - y, dz = nz - z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        // Checked per packet: a lagging server handles several driver packets within one tick.
        double allowed = Math.max(1.25, lastAcceptedDistance * 1.5 + 0.5);
        if (distance > allowed) return false;
        AABBd target = new AABBd(bb).translate(dx, dy, dz);
        if (!world.getCubes(this, MathHelper.aabbInsetBoundingBox(target, 0.01, 0.01, 0.01, new AABBd())).isEmpty()) {
            return false;
        }
        if (!sweptPathIsClear(dx, dy, dz)) return false;
        lastAcceptedDistance = distance;
        setPos(nx, ny, nz);
        setRot(yaw, xRot);
        setPaddleState((paddles & 1) != 0, (paddles & 2) != 0);
        return true;
    }

    /** Checks the swept path with the same axis clipping as ordinary entity movement. */
    private boolean sweptPathIsClear(double dx, double dy, double dz) {
        AABBd start = MathHelper.aabbInsetBoundingBox(bb, 0.01, 0.01, 0.01, new AABBd());
        AABBd swept = MathHelper.aabbExpand(start, dx, dy, dz, new AABBd());
        List<AABBdc> obstacles = List.copyOf(world.getCubes(this, swept));
        double cy = dy, cx = dx, cz = dz;
        for (AABBdc obstacle : obstacles) cy = MathHelper.aabbClipYCollide(obstacle, start, cy);
        start.translate(0, cy, 0);
        for (AABBdc obstacle : obstacles) cx = MathHelper.aabbClipXCollide(obstacle, start, cx);
        start.translate(cx, 0, 0);
        for (AABBdc obstacle : obstacles) cz = MathHelper.aabbClipZCollide(obstacle, start, cz);
        return Math.abs(cx - dx) < 1e-6 && Math.abs(cy - dy) < 1e-6 && Math.abs(cz - dz) < 1e-6;
    }

    /** Server correction for the local driver; the server never relays boat controls. */
    @Override
    public void handleControlDirect(double x, double y, double z, float yRot) {
        if (!world.isClientSide) return;
        setPos(x, y, z);
        xo = x;
        yo = y;
        zo = z;
        setRot(yRot, xRot);
        xd = yd = zd = 0;
        lerpSteps = 0;
    }

    @Override
    public boolean relaysVehicleControl() {
        return false;
    }

    @Override
    public void handleSpecialVehicleControl() {}

    @Override
    public void sendSpecialVehiclePacket() {}

    // ---------------------------------------------------------------- damage and removal

    @Override
    public boolean hurt(Entity attacker, int damage, DamageType type) {
        spawnHitParticles();
        if (world.isClientSide || removed) return true;
        setForwardDirection(-getForwardDirection());
        setTimeSinceHit(10);
        setDamageTaken(getDamageTaken() + damage * 10);
        markHurt();
        boolean creative = attacker instanceof Player player && player.getGamemode() == Gamemodes.CREATIVE;
        if (creative || getDamageTaken() > 40) {
            if (!creative) dropItem(getBoatDrop(), 0F);
            remove();
        }
        return true;
    }

    protected ItemStack getBoatDrop() {
        return BetterThanBoats.boatStack(getBoatType(), false);
    }

    @Override
    public void animateHurt() {
        setForwardDirection(-getForwardDirection());
        setTimeSinceHit(10);
        setDamageTaken(getDamageTaken() * 11);
    }

    @Override
    public void remove() {
        if (secondSeat != null) {
            Entity second = secondSeat.passenger;
            if (second != null) second.startRiding(null);
            secondSeat.remove();
        }
        if (passenger != null) passenger.startRiding(null);
        super.remove();
    }

    @Override
    public void push(@NotNull Entity entity) {
        if (!isBoatPassenger(entity)) super.push(entity);
    }

    @Override
    protected void checkFallDamage(double yd, boolean onGround) {
        // Boats never take fall damage.
    }

    // ---------------------------------------------------------------- misc

    /** The origin is below the waterline, so take light from above the hull. */
    @Override
    public byte calcLightIndex(float partialTick) {
        if (Global.accessor != null && Global.accessor.isFullbrightEnabled()) return LightIndexHelper.lightIndex2i(15, 15);
        queryPos.set(x, bb.maxY + 0.75, z);
        return world.getSavedLightIndex(queryPos);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putByte("BTBType", (byte) getBoatType());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        setBoatType(tag.getByte("BTBType") & 255);
    }

    public enum Status {
        IN_WATER, UNDER_WATER, UNDER_FLOWING_WATER, ON_LAND, IN_AIR
    }
}
