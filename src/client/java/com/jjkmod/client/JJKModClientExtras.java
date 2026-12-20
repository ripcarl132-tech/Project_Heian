package com.jjkmod.client;

import com.jjkmod.JJKMod;
import com.jjkmod.client.render.BlockbenchEntityRenderer;
import com.jjkmod.client.render.LapseOrbRenderer;
import com.jjkmod.networking.MenuActionPayload;
import com.jjkmod.registry.ExtraEntities;
import com.jjkmod.entities.CurseGrade;
import com.jjkmod.networking.ActionPayload;
import com.jjkmod.registry.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

/**
 * Segundo punto de entrada del cliente (se carga después de JJKModClient):
 * la maldición de grado 4 con su modelo de Blockbench y la tecla de las técnicas de jujutsu.
 */
public class JJKModClientExtras implements ClientModInitializer {
    private static final ResourceLocation WEAK_TEXTURE = JJKMod.id("textures/entity/curse_weak.png");

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.CURSES.get(CurseGrade.WEAK), context ->
                new BlockbenchEntityRenderer<>(context, CurseGrade.WEAK.scale(), "curse_weak", e -> WEAK_TEXTURE));

        EntityRendererRegistry.register(ExtraEntities.LAPSE_ORB, LapseOrbRenderer::new);

        KeyMapping jujutsuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.jjkmod.jujutsu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.jjkmod"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (jujutsuKey.consumeClick()) {
                if (client.screen == null && ClientPlayNetworking.canSend(MenuActionPayload.TYPE)) {
                    ClientPlayNetworking.send(new MenuActionPayload(ActionPayload.USE_JUJUTSU, 0));
                }
            }
        });
    }
}
