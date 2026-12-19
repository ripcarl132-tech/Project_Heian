package com.jjkmod.data;

import com.jjkmod.progression.Grade;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Datos permanentes de un jugador (inmutables).
 * "points" guarda los puntos ya repartidos en [salud, energía, daño físico, daño de técnicas, defensa].
 * Los puntos disponibles se calculan: 5 por cada nivel subido menos los ya repartidos.
 */
public record PlayerData(String ritual, int level, int xp, Grade grade, float energy,
                         int cursesDefeated, int missionsCompleted, List<String> unlockedAbilities,
                         Map<String, Integer> missionProgress, List<Integer> slots, List<Integer> points) {

    public static final String NO_RITUAL = "ninguno";
    public static final int POINTS_PER_LEVEL = 5;
    public static final int STAT_COUNT = 5;
    public static final List<Integer> DEFAULT_SLOTS = List.of(0, -1, -1, -1);
    public static final List<Integer> DEFAULT_POINTS = List.of(0, 0, 0, 0, 0);

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("ritual", NO_RITUAL).forGetter(PlayerData::ritual),
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerData::level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(PlayerData::xp),
            Grade.CODEC.optionalFieldOf("grade", Grade.GRADE_4).forGetter(PlayerData::grade),
            Codec.FLOAT.optionalFieldOf("energy", 50f).forGetter(PlayerData::energy),
            Codec.INT.optionalFieldOf("curses_defeated", 0).forGetter(PlayerData::cursesDefeated),
            Codec.INT.optionalFieldOf("missions_completed", 0).forGetter(PlayerData::missionsCompleted),
            Codec.STRING.listOf().optionalFieldOf("unlocked_abilities", List.of())
                    .forGetter(PlayerData::unlockedAbilities),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("mission_progress", Map.of())
                    .forGetter(PlayerData::missionProgress),
            Codec.INT.listOf().optionalFieldOf("slots", DEFAULT_SLOTS).forGetter(PlayerData::slots),
            Codec.INT.listOf().optionalFieldOf("points", DEFAULT_POINTS).forGetter(PlayerData::points)
    ).apply(i, PlayerData::new));

    public PlayerData {
        unlockedAbilities = List.copyOf(unlockedAbilities);
        missionProgress = Map.copyOf(missionProgress);
        slots = List.copyOf(slots);
        List<Integer> fixed = new ArrayList<>(points);
        while (fixed.size() < STAT_COUNT) {
            fixed.add(0);
        }
        points = List.copyOf(fixed.subList(0, STAT_COUNT));
    }

    public static PlayerData createDefault() {
        return new PlayerData(NO_RITUAL, 1, 0, Grade.GRADE_4, 50f, 0, 0, List.of(), Map.of(), DEFAULT_SLOTS, DEFAULT_POINTS);
    }

    /** Puntos de estadística que todavía no se han repartido. */
    public int availablePoints() {
        int spent = 0;
        for (int p : points) {
            spent += p;
        }
        return Math.max(0, POINTS_PER_LEVEL * (level - 1) - spent);
    }

    public PlayerData withRitual(String value) {
        return new PlayerData(value, level, xp, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, DEFAULT_SLOTS, points);
    }

    public PlayerData withAddedXp(int amount) {
        int total = (int) Math.min(Integer.MAX_VALUE, (long) xp + amount);
        return new PlayerData(ritual, level, total, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, slots, points);
    }

    public PlayerData withEnergy(float value) {
        return new PlayerData(ritual, level, xp, grade, value, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, slots, points);
    }

    public PlayerData withLevelXp(int newLevel, int newXp) {
        return new PlayerData(ritual, newLevel, newXp, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, slots, points);
    }

    public PlayerData withKills(int kills) {
        return new PlayerData(ritual, level, xp, grade, energy, kills, missionsCompleted,
                unlockedAbilities, missionProgress, slots, points);
    }

    public PlayerData withProgress(Map<String, Integer> progress) {
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, progress, slots, points);
    }

    public PlayerData withGrade(Grade newGrade, int missions) {
        return new PlayerData(ritual, level, xp, newGrade, energy, cursesDefeated, missions,
                unlockedAbilities, missionProgress, slots, points);
    }

    /** Reparte un punto en la estadística indicada (0 a 4). */
    public PlayerData withPoint(int stat) {
        List<Integer> next = new ArrayList<>(points);
        next.set(stat, next.get(stat) + 1);
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, slots, next);
    }

    public PlayerData withPointsReset() {
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, slots, DEFAULT_POINTS);
    }

    /** Guarda una técnica de jujutsu aprendida (usa la lista unlockedAbilities). */
    public PlayerData withLearned(String key) {
        List<String> next = new ArrayList<>(unlockedAbilities);
        if (!next.contains(key)) {
            next.add(key);
        }
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated, missionsCompleted,
                next, missionProgress, slots, points);
    }

    /** Mueve la habilidad a la siguiente ranura; después de la cuarta, la quita. */
    public PlayerData withCycledSlot(int ability) {
        List<Integer> next = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            next.add(i < slots.size() && slots.get(i) != ability ? slots.get(i) : -1);
        }
        int target = slots.indexOf(ability) + 1;
        if (target < 4) {
            next.set(target, ability);
        }
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated, missionsCompleted,
                unlockedAbilities, missionProgress, next, points);
    }
}
