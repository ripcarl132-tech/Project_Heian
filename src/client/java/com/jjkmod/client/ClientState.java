package com.jjkmod.client;

import com.jjkmod.data.PlayerData;
import java.util.List;
import net.minecraft.Util;

/** Última copia recibida del servidor. Solo sirve para dibujar. */
public final class ClientState {
    public static PlayerData data;
    private static List<Integer> cooldowns = List.of();
    private static long receivedAt;

    private ClientState() {
    }

    public static void update(PlayerData newData, List<Integer> newCooldowns) {
        data = newData;
        cooldowns = newCooldowns;
        receivedAt = Util.getMillis();
    }

    public static void clear() {
        data = null;
        cooldowns = List.of();
    }

    /** Segundos de enfriamiento que quedan. */
    public static float cooldown(int ability) {
        if (ability < 0 || ability >= cooldowns.size()) {
            return 0;
        }
        return Math.max(0, cooldowns.get(ability) / 20f - (Util.getMillis() - receivedAt) / 1000f);
    }
}
