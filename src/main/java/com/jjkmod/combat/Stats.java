package com.jjkmod.combat;

import com.jjkmod.data.PlayerData;

/**
 * Estadísticas calculadas con el grado y los puntos repartidos.
 * Índices de los puntos: 0 salud, 1 energía, 2 daño físico, 3 daño de técnicas, 4 defensa.
 */
public final class Stats {
    public static final int COUNT = PlayerData.STAT_COUNT;
    public static final String[] NAMES = {"Salud máxima", "Energía maldita", "Daño físico", "Daño de técnicas", "Defensa"};

    private Stats() {
    }

    private static int points(PlayerData d, int stat) {
        return stat < d.points().size() ? d.points().get(stat) : 0;
    }

    public static float maxEnergy(PlayerData d) {
        return 50 + 25 * d.grade().ordinal() + 5 * points(d, 1);
    }

    /** Vida extra sobre los 20 base. */
    public static double extraHealth(PlayerData d) {
        return 4 * d.grade().ordinal() + points(d, 0);
    }

    /** Armadura extra. */
    public static double extraDefense(PlayerData d) {
        return 2 * d.grade().ordinal() + 0.4 * points(d, 4);
    }

    /** Daño de ataque extra para los golpes físicos. */
    public static double physicalBonus(PlayerData d) {
        return 0.5 * points(d, 2);
    }

    public static float techniqueMultiplier(PlayerData d) {
        return 1 + 0.25f * d.grade().ordinal() + 0.02f * points(d, 3);
    }
}
