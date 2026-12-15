package com.jjkmod.client.networking;

import com.jjkmod.client.gui.RitualMenuScreen;
import com.jjkmod.networking.OpenMenuPayload;
import com.jjkmod.networking.RequestMenuPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ClientNetworking {
    private ClientNetworking() {
    }

    public static void register() {
        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.jjkmod.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.jjkmod"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.screen == null && ClientPlayNetworking.canSend(RequestMenuPayload.TYPE)) {
                    ClientPlayNetworking.send(new RequestMenuPayload());
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.TYPE, (payload, context) ->
                context.client().setScreen(new RitualMenuScreen(payload.data())));
    }
}
