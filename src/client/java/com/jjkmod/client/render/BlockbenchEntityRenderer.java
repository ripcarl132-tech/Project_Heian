package com.jjkmod.client.render;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jjkmod.JJKMod;
import com.jjkmod.entities.ShikigamiEntity;
import com.jjkmod.entities.ShikigamiKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Dibuja un modelo de Blockbench convertido con tools/convertir_entidad.py y lo anima según los nombres de sus grupos:
 * leg_* (patas), head/neck (cabeza), tail (cola), brazo_izq/brazo_der (brazos). Si no tiene patas,
 * el cuerpo da saltitos al andar.
 */
public class BlockbenchEntityRenderer<T extends LivingEntity> extends EntityRenderer<T> {
    private record Group(String name, float px, float py, float pz, float[][] quads) {
    }

    private final float scale;
    private final Function<T, ResourceLocation> texture;
    private final List<Group> groups = new ArrayList<>();
    private final boolean legless;

    public BlockbenchEntityRenderer(EntityRendererProvider.Context context, float scale, String modelName,
                                    Function<T, ResourceLocation> texture) {
        super(context);
        this.scale = scale;
        this.texture = texture;
        this.shadowRadius = 0.5f * scale * 1.5f;
        try (InputStream in = BlockbenchEntityRenderer.class.getResourceAsStream(
                "/assets/jjkmod/entity_models/" + modelName + ".json")) {
            JsonObject root = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
            Gson gson = new Gson();
            for (JsonElement element : root.getAsJsonArray("groups")) {
                JsonObject g = element.getAsJsonObject();
                JsonArray pivot = g.getAsJsonArray("pivot");
                groups.add(new Group(g.get("name").getAsString(), pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(),
                        pivot.get(2).getAsFloat(), gson.fromJson(g.get("quads"), float[][].class)));
            }
        } catch (Exception e) {
            JJKMod.LOGGER.error("[JJK] No se pudo leer el modelo " + modelName, e);
        }
        this.legless = groups.stream().noneMatch(g -> g.name.startsWith("leg_"));
    }

    /** Constructor antiguo del perro divino. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public BlockbenchEntityRenderer(EntityRendererProvider.Context context, ShikigamiKind kind, String modelName) {
        this(context, kind.scale(), modelName, (Function<T, ResourceLocation>) (Function) (Function<ShikigamiEntity, ResourceLocation>)
                e -> JJKMod.id("textures/entity/" + (e.getId() % 2 == 0 ? "shikigami_dog_white" : "shikigami_dog_black") + ".png"));
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.clamp(Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - body, -50f, 50f);
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float swing = entity.walkAnimation.position(partialTick);
        float amount = Math.min(1f, entity.walkAnimation.speed(partialTick));
        float age = entity.tickCount + partialTick;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180f - body));
        if (entity.deathTime > 0) {
            float fall = Math.min(1f, Mth.sqrt((entity.deathTime + partialTick - 1f) / 20f * 1.6f));
            pose.mulPose(Axis.ZP.rotationDegrees(fall * 90f));
        }
        pose.scale(scale, scale, scale);
        if (legless) {
            pose.translate(0, Math.abs(Mth.sin(swing * 0.6662f)) * 0.18f * amount, 0);
            pose.mulPose(Axis.ZP.rotation(Mth.sin(swing * 0.6662f) * 0.12f * amount));
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture.apply(entity)));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0f);

        for (Group group : groups) {
            pose.pushPose();
            pose.translate(group.px, group.py, group.pz);
            switch (group.name) {
                case "leg_front_left", "leg_back_right" -> pose.mulPose(Axis.XP.rotation(Mth.cos(swing * 0.6662f) * 1.2f * amount));
                case "leg_front_right", "leg_back_left" -> pose.mulPose(Axis.XP.rotation(Mth.cos(swing * 0.6662f + Mth.PI) * 1.2f * amount));
                case "brazo_izq" -> pose.mulPose(Axis.XP.rotation(Mth.cos(swing * 0.6662f) * 0.9f * amount + Mth.sin(age * 0.1f) * 0.05f));
                case "brazo_der" -> pose.mulPose(Axis.XP.rotation(Mth.cos(swing * 0.6662f + Mth.PI) * 0.9f * amount - Mth.sin(age * 0.1f) * 0.05f));
                case "head", "neck" -> {
                    pose.mulPose(Axis.YP.rotationDegrees(headYaw * (group.name.equals("head") ? 1f : 0.4f)));
                    pose.mulPose(Axis.XP.rotationDegrees(headPitch * (group.name.equals("head") ? 1f : 0.4f)));
                }
                case "tail" -> {
                    pose.mulPose(Axis.YP.rotation(Mth.sin(age * 0.25f) * (0.25f + 0.35f * amount)));
                    pose.mulPose(Axis.XP.rotation(-0.2f * amount));
                }
                default -> {
                }
            }
            pose.translate(-group.px, -group.py, -group.pz);
            PoseStack.Pose last = pose.last();
            for (float[] q : group.quads) {
                for (int i = 0; i < 4; i++) {
                    buffer.addVertex(last, q[i * 5], q[i * 5 + 1], q[i * 5 + 2])
                            .setColor(255, 255, 255, 255)
                            .setUv(q[i * 5 + 3], q[i * 5 + 4])
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(last, q[20], q[21], q[22]);
                }
            }
            pose.popPose();
        }
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture.apply(entity);
    }
}
