package com.jjkmod.player;

import com.jjkmod.JJKMod;
import com.jjkmod.data.PlayerData;
import com.jjkmod.ritual.Ritual;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerEvents {
    private PlayerEvents() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            PlayerData data = PlayerDataManager.get(player);
            if (Ritual.byId(data.ritual()) == null) {
                Ritual[] rituals = Ritual.values();
                Ritual ritual = rituals[player.getRandom().nextInt(rituals.length)];
                data = PlayerDataManager.update(player, d -> d.withRitual(ritual.id()));
                player.sendSystemMessage(Component.literal("Tu ritual maldito es: "
                        + ritual.displayName() + ". Pulsa K para abrir el menú."));
            }
            JJKMod.LOGGER.info("[JJK] Datos de {}: nivel {}, XP {}",
                    player.getName().getString(), data.level(), data.xp());
        });
    }
}
