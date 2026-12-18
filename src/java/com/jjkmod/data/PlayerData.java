package com.jjkmod.data;

import com.jjkmod.progression.Grade;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Datos permanentes de un jugador (inmutables). */
public record PlayerData(String ritual, int level, int xp, Grade grade, float energy,
                         int cursesDefeated, int missionsCompleted, List<String> unlockedAbilities,
                         Map<String, Integer> missionProgress, List<Integer> slots) {

    public static final String NO_RITUAL = "ninguno";
    public static final List<Integer> DEFAULT_SLOTS = List.of(0, -1, -1, -1);

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("ritual", NO_RITUAL).forGetter(PlayerData::ritual),
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerData::level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(PlayerData::xp),
            Grade.CODEC.optionalFieldOf("grade", Grade.GRADE_4).forGetter(PlayerData::grade),
            Codec.FLOAT.optionalFieldOf("energy", 100f).forGetter(PlayerData::energy),
            Codec.INT.optionalFieldOf("curses_defeated", 0).forGetter(PlayerData::cursesDefeated),
            Codec.INT.optionalFieldOf("missions_completed", 0).forGetter(PlayerData::missionsCompleted),
            Codec.STRING.listOf().optionalFieldOf("unlocked_abilities", List.of())
                    .forGetter(PlayerData::unlockedAbilities),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("mission_progress", Map.of())
                    .forGetter(PlayerData::missionProgress),
            Codec.INT.listOf().optionalFieldOf("slots", DEFAULT_SLOTS).forGetter(PlayerData::slots)
    ).apply(i, PlayerData::new));

    public PlayerData {
        unlockedAbilities = List.copyOf(unlockedAbilities);
        missionProgress = Map.copyOf(missionProgress);
        slots = List.copyOf(slots);
    }

    public static PlayerData createDefault() {
        return new PlayerData(NO_RITUAL, 1, 0, Grade.GRADE_4, 100f, 0, 0, List.of(), Map.of(), DEFAULT_SLOTS);
    }

    public PlayerData withRitual(String value) {
        return new PlayerData(value, level, xp, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress, DEFAULT_SLOTS);
    }

    public PlayerData withAddedXp(int amount) {
        int total = (int) Math.min(Integer.MAX_VALUE, (long) xp + amount);
        return new PlayerData(ritual, level, total, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress, slots);
    }

    public PlayerData withEnergy(float value) {
        return new PlayerData(ritual, level, xp, grade, value, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress, slots);
    }

    public PlayerData withLevelXp(int newLevel, int newXp) {
        return new PlayerData(ritual, newLevel, newXp, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress, slots);
    }

    public PlayerData withKills(int kills) {
        return new PlayerData(ritual, level, xp, grade, energy, kills,
                missionsCompleted, unlockedAbilities, missionProgress, slots);
    }

    public PlayerData withProgress(Map<String, Integer> progress) {
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, progress, slots);
    }

    public PlayerData withGrade(Grade newGrade, int missions) {
        return new PlayerData(ritual, level, xp, newGrade, energy, cursesDefeated,
                missions, unlockedAbilities, missionProgress, slots);
    }

    /** Mueve la habilidad a la siguiente ranura; después de la cuarta, la quita. */
    public PlayerData withCycledSlot(int ability) {
        List<Integer> next = new ArrayList<>(DEFAULT_SLOTS.size());
        for (int i = 0; i < 4; i++) {
            next.add(i < slots.size() && slots.get(i) != ability ? slots.get(i) : -1);
        }
        int target = slots.indexOf(ability) + 1;
        if (target < 4) {
            next.set(target, ability);
        }
        return new PlayerData(ritual, level, xp, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress, next);
    }
}
