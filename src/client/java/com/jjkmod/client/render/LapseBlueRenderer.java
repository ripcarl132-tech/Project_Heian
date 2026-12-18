package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.LapseBlueEntity;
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
import net.minecraft.util.Mth;

/**
 * Esfera de Lapse blue: capas de una misma textura (halo, remolino, núcleo y arcos de luz) apiladas.
 * La textura es un atlas 2x2: núcleo (arriba-izq.), halo (arriba-der.), remolino (abajo-izq.), arcos (abajo-der.).
 * Se genera con tools/generar_textura_lapse.py.
 */
public class LapseBlueRenderer extends EntityRenderer<LapseBlueEntity> {
    private static final ResourceLocation TEXTURE = JJKMod.id("textures/entity/lapse_blue.png");
    private static final int[] CORE = {0, 0};
    private static final int[] HALO = {1, 0};
    private static final int[] SWIRL = {0, 1};
    private static final int[] RING = {1, 1};

    public LapseBlueRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LapseBlueEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        float grow = Mth.clamp(age / 8f, 0f, 1f);
        float shrink = Mth.clamp((LapseBlueEntity.LIFETIME - age) / 6f, 0f, 1f);
        if (shrink <= 0f) {
            return;
        }
        // Crece al aparecer, late mientras dura y se contrae al terminar.
        float scale = (0.3f + 0.7f * grow) * (1f + 0.05f * (float) Math.sin(age * 0.8f)) * shrink;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        pose.pushPose();
        pose.translate(0, 0.25, 0);
        billboard(pose, buffer, HALO, 3.2f * scale, 0f, 150);
        billboard(pose, buffer, SWIRL, 2.2f * scale, age * 9f, 235);
        billboard(pose, buffer, SWIRL, 1.7f * scale, 40f - age * 14f, 150);
        ring(pose, buffer, 2.4f * scale, 0f, 70f, age * 12f, 235);
        ring(pose, buffer, 2.9f * scale, 60f, 55f, -age * 10f, 200);
        ring(pose, buffer, 2.1f * scale, 120f, 80f, age * 16f, 220);
        billboard(pose, buffer, CORE, 1.45f * scale, 0f, 255);
        pose.popPose();
    }

    /** Capa que siempre mira a la cámara. */
    private void billboard(PoseStack pose, VertexConsumer buffer, int[] cell, float half, float roll, int alpha) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        quad(buffer, pose.last(), cell, half, alpha);
        pose.popPose();
    }

    /** Arco de luz en un plano inclinado que gira: da la sensación de volumen. */
    private void ring(PoseStack pose, VertexConsumer buffer, float half, float yaw, float tilt, float spin, int alpha) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.mulPose(Axis.ZP.rotationDegrees(spin));
        quad(buffer, pose.last(), RING, half, alpha);
        pose.popPose();
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int[] cell, float half, int alpha) {
        float u0 = cell[0] * 0.5f;
        float v0 = cell[1] * 0.5f;
        float u1 = u0 + 0.5f;
        float v1 = v0 + 0.5f;
        vertex(buffer, pose, -half, -half, u0, v1, alpha);
        vertex(buffer, pose, half, -half, u1, v1, alpha);
        vertex(buffer, pose, half, half, u1, v0, alpha);
        vertex(buffer, pose, -half, half, u0, v0, alpha);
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
    public boolean shouldRender(LapseBlueEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(LapseBlueEntity entity) {
        return TEXTURE;
    }
}
