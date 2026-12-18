package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.SlashEntity;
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

/** Dibuja tres medias lunas animadas y brillantes. */
public class SlashRenderer extends EntityRenderer<SlashEntity> {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[6];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = JJKMod.id("textures/entity/slash_" + i + ".png");
        }
    }

    public SlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SlashEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        float[] roll = {-80f, -15f, -115f}; // la textura ya viene inclinada 45°
        for (int i = 0; i < roll.length; i++) {
            float local = age - i * 1.5f;
            if (local < 0) {
                continue;
            }
            int frame = Math.min(FRAMES.length - 1, (int) (local * FRAMES.length / SlashEntity.LIFETIME));
            float size = 1.3f * (1.6f + 1.4f * Math.min(1f, local / 4f)) * (i == 0 ? 1f : 0.7f);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
            pose.translate(0, 0, -i * 0.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(roll[i]));
            pose.mulPose(Axis.XP.rotationDegrees(35));
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(FRAMES[frame]));
            PoseStack.Pose last = pose.last();
            vertex(buffer, last, -size, -size, 0, 1);
            vertex(buffer, last, size, -size, 1, 1);
            vertex(buffer, last, size, size, 1, 0);
            vertex(buffer, last, -size, size, 0, 0);
            pose.popPose();
        }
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
    public boolean shouldRender(SlashEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SlashEntity entity) {
        return FRAMES[0];
    }
}
