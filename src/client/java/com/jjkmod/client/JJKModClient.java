package com.jjkmod.client;

import com.jjkmod.JJKMod;
import com.jjkmod.client.render.BlockbenchEntityRenderer;
import com.jjkmod.client.render.BoltRenderer;
import com.jjkmod.entities.ShikigamiEntity;
import com.jjkmod.entities.ShikigamiKind;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.jjkmod.client.render.CurseRenderer;
import com.jjkmod.client.render.CutRenderer;
import com.jjkmod.client.render.KamutokeModel;
import com.jjkmod.client.render.LapseBlueRenderer;
import com.jjkmod.client.render.ShikigamiRenderer;
import com.jjkmod.client.render.SlashRenderer;
import com.jjkmod.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import com.jjkmod.client.networking.ClientNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/** Punto de entrada solo del cliente: teclas, HUD, pantallas y renderizado. */
public class JJKModClient implements ClientModInitializer {
    private static EntityRenderer<ShikigamiEntity> shikigamiRenderer(EntityRendererProvider.Context context, ShikigamiKind kind) {
        if (kind == ShikigamiKind.DOG) {
            return new BlockbenchEntityRenderer(context, kind, "shikigami_dog_white");
        }
        return new ShikigamiRenderer(context, kind);
    }

    @Override
    public void onInitializeClient() {
        ClientNetworking.register();
        KamutokeModel.register();
        EntityRendererRegistry.register(ModEntities.SLASH, SlashRenderer::new);
        EntityRendererRegistry.register(ModEntities.BOLT, BoltRenderer::new);
        EntityRendererRegistry.register(ModEntities.CUT, CutRenderer::new);
        EntityRendererRegistry.register(ModEntities.LAPSE_BLUE, LapseBlueRenderer::new);
        ModEntities.SHIKIGAMI.forEach((kind, type) ->
                EntityRendererRegistry.register(type, context -> shikigamiRenderer(context, kind)));
        ModEntities.CURSES.forEach((grade, type) ->
                EntityRendererRegistry.register(type, context -> new CurseRenderer(context, grade)));
        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                JJKMod.LOGGER.info("[JJK] Cliente listo"));
    }
}
