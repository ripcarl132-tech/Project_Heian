package com.jjkmod.client.render;

import com.google.gson.Gson;
import com.jjkmod.JJKMod;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** Sustituye el modelo de cubos de cada arma por la malla original de Blockbench (kamutoke y las demás armas). */
public final class KamutokeModel {
    private static final List<String> ITEMS = List.of("kamutoke", "alabarda_celestial_invertida",
            "katana_divide_almas", "katana_roja");

    private KamutokeModel() {
    }

    public static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            if (model == null || model instanceof MeshModel || !RendererAccess.INSTANCE.hasRenderer()) {
                return model;
            }
            ModelResourceLocation top = context.topLevelId();
            for (String name : ITEMS) {
                boolean match = JJKMod.id("item/" + name).equals(context.resourceId())
                        || (top != null && top.toString().startsWith(JJKMod.MOD_ID + ":" + name + "#"));
                if (match) {
                    return new MeshModel(model, name);
                }
            }
            return model;
        }));
    }

    private static float[][] loadQuads(String name) {
        try (InputStream in = KamutokeModel.class.getResourceAsStream("/assets/jjkmod/" + name + "_mesh.json")) {
            return new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), float[][].class);
        } catch (Exception e) {
            JJKMod.LOGGER.error("[JJK] No se pudo leer la malla de " + name, e);
            return new float[0][];
        }
    }

    private static final class MeshModel extends ForwardingBakedModel {
        private final Mesh mesh;

        MeshModel(BakedModel wrapped, String name) {
            super(wrapped);
            this.mesh = build(wrapped.getParticleIcon(), name);
        }

        private static Mesh build(TextureAtlasSprite sprite, String name) {
            MeshBuilder builder = RendererAccess.INSTANCE.getRenderer().meshBuilder();
            QuadEmitter emitter = builder.getEmitter();
            for (float[] quad : loadQuads(name)) {
                // Cada cara se emite por los dos lados, así no importa el sentido de los vértices.
                for (int side = 0; side < 2; side++) {
                    for (int i = 0; i < 4; i++) {
                        int v = side == 0 ? i : 3 - i;
                        emitter.pos(i, quad[v * 5], quad[v * 5 + 1], quad[v * 5 + 2])
                                .uv(i, quad[v * 5 + 3], quad[v * 5 + 4])
                                .color(i, -1);
                    }
                    emitter.spriteBake(sprite, MutableQuadView.BAKE_NORMALIZED).emit();
                }
            }
            return builder.build();
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitItemQuads(ItemStack stack, Supplier<RandomSource> random, RenderContext context) {
            mesh.outputTo(context.getEmitter());
        }
    }
}
