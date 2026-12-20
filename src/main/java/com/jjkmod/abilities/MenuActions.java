package com.jjkmod.abilities;

import com.jjkmod.data.PlayerData;
import com.jjkmod.jujutsu.Jujutsu;
import com.jjkmod.networking.ActionPayload;
import com.jjkmod.player.PlayerDataManager;
import net.minecraft.server.level.ServerPlayer;

/** Acciones que llegan desde el menú y las teclas: repartir puntos y técnicas de jujutsu. */
public final class MenuActions {
    private MenuActions() {
    }

    /** Devuelve true si la acción era de este grupo y ya se atendió. */
    public static boolean handle(ServerPlayer player, ActionPayload action) {
        return handle(player, action.action(), action.value());
    }

    public static boolean handle(ServerPlayer player, int action, int value) {
        switch (action) {
            case ActionPayload.ALLOCATE -> {
                if (value >= 0 && value < PlayerData.STAT_COUNT && PlayerDataManager.get(player).availablePoints() > 0) {
                    PlayerDataManager.update(player, d -> d.withPoint(value));
                }
                AbilityService.sync(player);
                return true;
            }
            case ActionPayload.RESET_POINTS -> {
                PlayerDataManager.update(player, PlayerData::withPointsReset);
                AbilityService.sync(player);
                return true;
            }
            case ActionPayload.USE_JUJUTSU -> {
                Jujutsu.cast(player, value);
                return true;
            }
            case ActionPayload.LEARN -> {
                Jujutsu.learn(player, value);
                return true;
            }
            default -> {
                return false;
            }
        }
    }
}
