package com.jjkmod.player;

import com.jjkmod.data.ModAttachments;
import com.jjkmod.data.PlayerData;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.UnaryOperator;

/** Único acceso a los datos del jugador. Solo se usa en el servidor. */
public final class PlayerDataManager {
    private PlayerDataManager() {
    }

    public static PlayerData get(ServerPlayer player) {
        return player.getAttachedOrCreate(ModAttachments.PLAYER_DATA);
    }

    public static PlayerData update(ServerPlayer player, UnaryOperator<PlayerData> change) {
        PlayerData updated = change.apply(get(player));
        player.setAttached(ModAttachments.PLAYER_DATA, updated);
        return updated;
    }
}
