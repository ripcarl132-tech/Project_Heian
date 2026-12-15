package com.jjkmod.client;

import com.jjkmod.JJKMod;
import com.jjkmod.client.networking.ClientNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/** Punto de entrada solo del cliente: teclas, HUD, pantallas y renderizado. */
public class JJKModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientNetworking.register();
        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                JJKMod.LOGGER.info("[JJK] Cliente listo"));
    }
}
