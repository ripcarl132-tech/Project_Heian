package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.CutEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Línea negra con borde blanco que siempre mira a la cámara, girada según el ángulo de la entidad. */
public class CutRenderer extends EntityRenderer<CutEntity> {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[6];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = JJKMod.id("textures/entity/cleave_cut_" + i + ".png");
        }
    }

    public CutRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CutEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        int frame = Math.min(FRAMES.length - 1, (int) (age * FRAMES.length / CutEntity.LIFETIME));
        int alpha = (int) (255 * Mth.clamp((CutEntity.LIFETIME - age) / 2f, 0f, 1f));
        if (alpha <= 0) {
            return;
        }
        float size = 0.8f + (entity.getId() % 5) * 0.12f;
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(entity.getYRot()));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(FRAMES[frame]));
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
    public ResourceLocation getTextureLocation(CutEntity entity) {
        return FRAMES[0];
    }
}
