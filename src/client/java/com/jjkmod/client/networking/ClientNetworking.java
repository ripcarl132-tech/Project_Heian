package com.jjkmod.client.networking;

import com.jjkmod.client.ClientState;
import com.jjkmod.client.gui.RitualMenuScreen;
import com.jjkmod.client.gui.TechniqueBar;
import com.jjkmod.networking.ActionPayload;
import com.jjkmod.networking.ChargePosePayload;
import com.jjkmod.networking.OpenMenuPayload;
import com.jjkmod.networking.RequestMenuPayload;
import com.jjkmod.networking.SyncPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ClientNetworking {
    private ClientNetworking() {
    }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.jjkmod." + name, InputConstants.Type.KEYSYM, code, "category.jjkmod"));
    }

    public static void register() {
        KeyMapping menuKey = key("menu", GLFW.GLFW_KEY_K);
        KeyMapping[] slotKeys = {key("slot1", GLFW.GLFW_KEY_Z), key("slot2", GLFW.GLFW_KEY_X),
                key("slot3", GLFW.GLFW_KEY_C), key("slot4", GLFW.GLFW_KEY_V)};
        boolean[] held = new boolean[slotKeys.length];
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.screen == null && ClientPlayNetworking.canSend(RequestMenuPayload.TYPE)) {
                    ClientPlayNetworking.send(new RequestMenuPayload());
                }
            }
            for (int i = 0; i < slotKeys.length; i++) {
                boolean pressed = false;
                while (slotKeys[i].consumeClick()) {
                    if (client.screen == null && ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
                        ClientPlayNetworking.send(new ActionPayload(ActionPayload.USE_SLOT, i));
                        pressed = true;
                    }
                }
                // Al soltar la tecla (o abrir un menú) se avisa al servidor: así funcionan las técnicas que se cargan.
                boolean down = client.screen == null && slotKeys[i].isDown();
                if ((held[i] || pressed) && !down && ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
                    ClientPlayNetworking.send(new ActionPayload(ActionPayload.RELEASE, i));
                }
                held[i] = down;
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.TYPE, (payload, context) ->
                context.client().setScreen(new RitualMenuScreen(payload.data())));
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) ->
                ClientState.update(payload.data(), payload.cooldowns()));
        ClientPlayNetworking.registerGlobalReceiver(ChargePosePayload.TYPE, (payload, context) ->
                ClientState.setCharging(payload.entityId(), payload.charging()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.clear());
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> TechniqueBar.render(graphics, slotKeys));
    }
}
