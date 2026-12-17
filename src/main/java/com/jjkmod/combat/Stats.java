package com.jjkmod.combat;

import com.jjkmod.data.PlayerData;

/** Estadísticas calculadas a partir del nivel y el grado. */
public final class Stats {
    private Stats() {
    }

    public static float maxEnergy(PlayerData d) {
        return 100 + 10 * (d.level() - 1) + 50 * d.grade().ordinal();
    }

    public static int extraHealth(PlayerData d) {
        return 4 * d.grade().ordinal() + d.level() - 1;
    }

    public static int extraDefense(PlayerData d) {
        return 2 * d.grade().ordinal();
    }

    public static float techniqueMultiplier(PlayerData d) {
        return 1 + 0.25f * d.grade().ordinal() + 0.02f * (d.level() - 1);
    }
}
