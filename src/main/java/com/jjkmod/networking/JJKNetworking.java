package com.jjkmod.networking;

import com.jjkmod.abilities.AbilityService;
import com.jjkmod.player.PlayerDataManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class JJKNetworking {
    private JJKNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(OpenMenuPayload.TYPE, OpenMenuPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestMenuPayload.TYPE, RequestMenuPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ChargePosePayload.TYPE, ChargePosePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) ->
                AbilityService.handle(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(RequestMenuPayload.TYPE, (payload, context) ->
                ServerPlayNetworking.send(context.player(),
                        new OpenMenuPayload(PlayerDataManager.get(context.player()))));
    }
}
