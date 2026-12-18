package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.CleaveCutEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Dibuja un corte corto (línea negra con borde blanco) con una inclinación distinta según la entidad. */
public class CleaveCutRenderer extends EntityRenderer<CleaveCutEntity> {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[6];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = JJKMod.id("textures/entity/cleave_cut_" + i + ".png");
        }
    }

    public CleaveCutRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CleaveCutEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        int frame = Math.min(FRAMES.length - 1, (int) (age * FRAMES.length / CleaveCutEntity.LIFETIME));
        float size = 0.75f + 0.3f * Math.min(1f, age / 3f);
        float roll = (entity.getId() * 67 % 180) - 90f;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(FRAMES[frame]));
        PoseStack.Pose last = pose.last();
        vertex(buffer, last, -size, -size, 0, 1);
        vertex(buffer, last, size, -size, 1, 1);
        vertex(buffer, last, size, size, 1, 0);
        vertex(buffer, last, -size, size, 0, 0);
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public boolean shouldRender(CleaveCutEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(CleaveCutEntity entity) {
        return FRAMES[0];
    }
}
