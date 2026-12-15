package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.BoltEntity;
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

/** Dibuja el rayo como dos planos cruzados, de 48 bloques de alto. */
public class BoltRenderer extends EntityRenderer<BoltEntity> {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[4];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = JJKMod.id("textures/entity/bolt_" + i + ".png");
        }
    }

    public BoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoltEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        int alpha = (int) (255 * Mth.clamp((BoltEntity.LIFETIME - age) / 4f, 0f, 1f));
        if (alpha <= 0) {
            return;
        }
        ResourceLocation frame = FRAMES[(entity.getId() + entity.tickCount) % FRAMES.length];
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(frame));
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 90f + (entity.getId() * 37 % 90)));
            PoseStack.Pose last = pose.last();
            vertex(buffer, last, -3, 0, 0, 1, alpha);
            vertex(buffer, last, 3, 0, 1, 1, alpha);
            vertex(buffer, last, 3, 48, 1, 0, alpha);
            vertex(buffer, last, -3, 48, 0, 0, alpha);
            pose.popPose();
        }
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
    public boolean shouldRender(BoltEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(BoltEntity entity) {
        return FRAMES[0];
    }
}
