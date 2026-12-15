package com.jjkmod.progression;

import com.jjkmod.data.PlayerData;
import java.util.HashMap;
import java.util.Map;

/** Reglas de niveles, límites por grado y requisitos de ascenso. */
public final class Progression {
    /** Requisitos para LLEGAR a un grado. La prueba (trial) es opcional. */
    public record Requirement(int minLevel, int kills, String trialId, String trialName, int trialCount) {
    }

    private static final Map<Grade, Requirement> TO_REACH = Map.of(
            Grade.GRADE_3, new Requirement(10, 25, null, null, 0),
            Grade.GRADE_2, new Requirement(25, 100, "minecraft:evoker", "Derrotar 3 evocadores", 3),
            Grade.GRADE_1, new Requirement(45, 300, "minecraft:wither", "Derrotar al Wither", 1),
            Grade.SPECIAL, new Requirement(70, 600, "minecraft:warden", "Derrotar al Warden", 1));

    private Progression() {
    }

    public static int xpForNext(int level) {
        return 30 + 10 * level;
    }

    public static int maxLevel(Grade grade) {
        return switch (grade) {
            case GRADE_4 -> 10;
            case GRADE_3 -> 25;
            case GRADE_2 -> 45;
            case GRADE_1 -> 70;
            case SPECIAL -> 100;
        };
    }

    /** Requisitos del siguiente grado, o null si ya es el máximo. */
    public static Requirement requirementFor(Grade current) {
        int next = current.ordinal() + 1;
        return next < Grade.values().length ? TO_REACH.get(Grade.values()[next]) : null;
    }

    public static String trialKey(Grade current) {
        return "trial_" + Grade.values()[Math.min(current.ordinal() + 1, Grade.values().length - 1)].name();
    }

    public static int trialProgress(PlayerData d) {
        return d.missionProgress().getOrDefault(trialKey(d.grade()), 0);
    }

    public static boolean canPromote(PlayerData d) {
        Requirement r = requirementFor(d.grade());
        return r != null && d.level() >= r.minLevel() && d.cursesDefeated() >= r.kills()
                && (r.trialId() == null || trialProgress(d) >= r.trialCount());
    }

    public static PlayerData addXp(PlayerData d, int amount) {
        int level = d.level();
        long xp = (long) d.xp() + amount;
        int cap = maxLevel(d.grade());
        while (level < cap && xp >= xpForNext(level)) {
            xp -= xpForNext(level);
            level++;
        }
        if (level >= cap) {
            xp = Math.min(xp, xpForNext(level));
        }
        return d.withLevelXp(level, (int) xp);
    }

    public static PlayerData addTrialKill(PlayerData d, String entityId) {
        Requirement r = requirementFor(d.grade());
        if (r == null || r.trialId() == null || !r.trialId().equals(entityId)) {
            return d;
        }
        Map<String, Integer> progress = new HashMap<>(d.missionProgress());
        progress.merge(trialKey(d.grade()), 1, (a, b) -> Math.min(r.trialCount(), a + b));
        return d.withProgress(progress);
    }

    public static PlayerData promote(PlayerData d) {
        Requirement r = requirementFor(d.grade());
        return d.withGrade(Grade.values()[d.grade().ordinal() + 1],
                d.missionsCompleted() + (r != null && r.trialId() != null ? 1 : 0));
    }
}
