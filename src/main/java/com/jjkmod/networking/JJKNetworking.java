package com.jjkmod.networking;

import com.jjkmod.player.PlayerDataManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class JJKNetworking {
    private JJKNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(OpenMenuPayload.TYPE, OpenMenuPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestMenuPayload.TYPE, RequestMenuPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RequestMenuPayload.TYPE, (payload, context) ->
                ServerPlayNetworking.send(context.player(),
                        new OpenMenuPayload(PlayerDataManager.get(context.player()))));
    }
}
