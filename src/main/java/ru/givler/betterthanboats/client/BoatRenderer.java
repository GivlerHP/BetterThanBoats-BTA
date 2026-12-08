package ru.givler.betterthanboats.client;

import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.util.helper.MathHelper;
import org.jetbrains.annotations.NotNull;
import org.joml.Math;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;
import ru.givler.betterthanboats.BoatWood;
import ru.givler.betterthanboats.entity.EntityBTBBoat;
import ru.givler.betterthanboats.entity.EntityBTBChestBoat;
import net.minecraft.client.render.entity.EntityRenderer;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the 1.9 boat model (converted from MBO to a Dragonfly geometry) with animated paddles, a tint per
 * wood type and an optional chest. After all entities are drawn, a depth-only plane hides the water surface
 * inside each boat.
 */
public final class BoatRenderer extends EntityRenderer<EntityBTBBoat> {
    private static final String TEXTURE = "/assets/betterthanboats/textures/entity/boat.png";
    private static final String[] HULL = {"bottom", "back", "front", "right", "left"};
    private static final List<WaterMask> masks = new ArrayList<>();
    private static int maskCount;

    private static final class WaterMask {
        BoatRenderer renderer;
        EntityBTBBoat boat;
        double x, y, z;
        float yaw, partial;
    }

    public BoatRenderer() {
        super(0.5F);
    }

    @Override
    public void render(@NotNull TessellatorGeneral tessellator, @NotNull EntityBTBBoat boat, double x, double y, double z,
                       float yaw, float partial) {
        GLRenderer.pushFrame();
        applyBoatTransform(boat, x, y, z, yaw, partial);
        GLRenderer.setLightmapCoord1i(boat.getLightIndex(partial));

        StaticEntityModel model = getModel("main");
        model.resetBones();
        model.getTransform("water_mask").visible = false;
        setPaddle(model.getTransform("paddle_left"), boat, 0, partial);
        setPaddle(model.getTransform("paddle_right"), boat, 1, partial);
        float[] tint = BoatWood.entityTint(boat.getBoatType());
        GLRenderer.setColor4f(tint[0], tint[1], tint[2], 1F);
        bindTexture(TEXTURE);
        GLRenderer.pushFrame();
        GLRenderer.modelM4f().rotateY(Math.toRadians(90F));
        GLRenderer.modelM4f().scale(0.0625F, 0.0625F, -0.0625F);
        model.render();
        GLRenderer.popFrame();
        GLRenderer.setColor4f(1F, 1F, 1F, 1F);

        if (boat instanceof EntityBTBChestBoat chestBoat) {
            TextureRegistry.worldAtlas.bind();
            GLRenderer.modelM4f().rotateY((float) java.lang.Math.PI);
            GLRenderer.modelM4f().scale(0.8F, 0.8F, 0.8F);
            GLRenderer.modelM4f().translate(0F, 0.3F, -0.6F);
            BlockModelDispatcher.getInstance().getDispatch(chestBoat.getChestBlock())
                .renderStandalone(tessellator, chestBoat.getChestMeta(), boat.getLightIndex(partial));
        }
        GLRenderer.popFrame();
        queueWaterMask(boat, x, y, z, yaw, partial);
    }

    /** Matches MBO: origin at the hull bottom, raised while floating, with the hit wobble. */
    private static void applyBoatTransform(EntityBTBBoat boat, double x, double y, double z, float yaw, float partial) {
        GLRenderer.modelM4f().translate((float) x, (float) y + 0.375F + boat.getVisualYOffset(), (float) z);
        GLRenderer.modelM4f().rotateY(Math.toRadians(180F - yaw));
        float hit = boat.getTimeSinceHit() - partial;
        float damage = java.lang.Math.max(0F, boat.getDamageTaken() - partial);
        if (hit > 0) {
            GLRenderer.modelM4f().rotateX(Math.toRadians(MathHelper.sin(hit) * hit * damage / 10F * boat.getForwardDirection()));
        }
    }

    private static void setPaddle(BoneTransform paddle, EntityBTBBoat boat, int side, float partial) {
        float rowing = boat.getRowingTime(side, partial);
        paddle.rotX = MathHelper.lerp(-1.0471976F, -0.2617994F, (MathHelper.sin(-rowing) + 1F) / 2F);
        double turn = MathHelper.lerp((float) (-java.lang.Math.PI / 4), (float) (java.lang.Math.PI / 4),
            (MathHelper.sin(-rowing + 1F) + 1F) / 2F);
        paddle.rotY = side == 1 ? java.lang.Math.PI - turn : turn;
        paddle.rotZ = 0.19634955F;
    }

    private void queueWaterMask(EntityBTBBoat boat, double x, double y, double z, float yaw, float partial) {
        if (maskCount == masks.size()) masks.add(new WaterMask());
        WaterMask mask = masks.get(maskCount++);
        mask.renderer = this;
        mask.boat = boat;
        mask.x = x;
        mask.y = y;
        mask.z = z;
        mask.yaw = yaw;
        mask.partial = partial;
    }

    /** Draws the queued masks into the depth buffer before translucent terrain. */
    public static void finishWaterMasks() {
        if (maskCount == 0) return;
        try {
            GLRenderer.setColorMask(false, false, false, false);
            GLRenderer.setDepthMask(true);
            for (int i = 0; i < maskCount; i++) {
                WaterMask mask = masks.get(i);
                mask.renderer.renderWaterMask(mask);
            }
        } finally {
            GLRenderer.setColorMask(true, true, true, true);
            for (int i = 0; i < maskCount; i++) {
                masks.get(i).renderer = null;
                masks.get(i).boat = null;
            }
            maskCount = 0;
        }
    }

    private void renderWaterMask(WaterMask mask) {
        if (mask.boat.removed) return;
        StaticEntityModel model = getModel("main");
        model.resetBones();
        for (String bone : HULL) model.getTransform(bone).visible = false;
        model.getTransform("paddle_left").visible = false;
        model.getTransform("paddle_right").visible = false;
        bindTexture(TEXTURE);
        GLRenderer.pushFrame();
        applyBoatTransform(mask.boat, mask.x, mask.y, mask.z, mask.yaw, mask.partial);
        GLRenderer.modelM4f().rotateY(Math.toRadians(90F));
        GLRenderer.modelM4f().scale(0.0625F, 0.0625F, -0.0625F);
        model.render();
        GLRenderer.popFrame();
        model.resetBones();
    }
}
