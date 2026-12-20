package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.LapseOrbEntity;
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

/**
 * Esfera de Azul: dos capas que miran a la cámara (núcleo y halo) con el pulso del efecto Lapse_Blue67:
 * el tamaño oscila cada 40 ticks entre 0,34 y 0,67 de su valor máximo.
 */
public class LapseOrbRenderer extends EntityRenderer<LapseOrbEntity> {
    private static final ResourceLocation CORE = JJKMod.id("textures/entity/lapse_core.png");
    private static final ResourceLocation HALO = JJKMod.id("textures/entity/lapse_halo.png");

    public LapseOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static float smooth(float x) {
        return x * x * (3 - 2 * x);
    }

    /** Curva de tamaño del efecto, normalizada para que el máximo valga 1. */
    private static float pulse(float age) {
        float t = (age % 40f) / 40f;
        float f = t < 0.5f ? 0.343f + (0.673f - 0.343f) * smooth(t * 2) : 0.673f + (0.377f - 0.673f) * smooth((t - 0.5f) * 2);
        return f / 0.673f;
    }

    @Override
    public void render(LapseOrbEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        float radius = entity.orbSize();
        float p = pulse(age);
        draw(pose, buffers, HALO, radius * 1.9f * (0.8f + 0.2f * p), age * 3f, 200);
        draw(pose, buffers, CORE, radius * (0.55f + 0.45f * p), 0f, 255);
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float size, float rollDegrees, int alpha) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(rollDegrees));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
        PoseStack.Pose last = pose.last();
        vertex(buffer, last, -size, -size, 0, 1, alpha);
        vertex(buffer, last, size, -size, 1, 1, alpha);
        vertex(buffer, last, size, size, 1, 0, alpha);
        vertex(buffer, last, -size, size, 0, 0, alpha);
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v, int alpha) {
        buffer.addVertex(pose, x, y, 0)
                .setColor(255, 255, 255, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public boolean shouldRender(LapseOrbEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(LapseOrbEntity entity) {
        return CORE;
    }
}
