package com.jjkmod.player;

import com.jjkmod.JJKMod;
import com.jjkmod.data.PlayerData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerEvents {
    private PlayerEvents() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            PlayerData data = PlayerDataManager.get(player);
            JJKMod.LOGGER.info("[JJK] Datos de {}: nivel {}, XP {}",
                    player.getName().getString(), data.level(), data.xp());
        });
    }
}
