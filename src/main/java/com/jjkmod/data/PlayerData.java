package com.jjkmod.data;

import com.jjkmod.progression.Grade;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Map;

/**
 * Datos permanentes de un jugador. Es inmutable: para cambiarlos se crea una copia.
 * Cada campo tiene un valor por defecto para no romper partidas al añadir campos.
 */
public record PlayerData(String ritual, int level, int xp, Grade grade, float energy,
                         int cursesDefeated, int missionsCompleted,
                         List<String> unlockedAbilities, Map<String, Integer> missionProgress) {

    public static final String NO_RITUAL = "ninguno";
    public static final float START_ENERGY = 100f;

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("ritual", NO_RITUAL).forGetter(PlayerData::ritual),
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerData::level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(PlayerData::xp),
            Grade.CODEC.optionalFieldOf("grade", Grade.GRADE_4).forGetter(PlayerData::grade),
            Codec.FLOAT.optionalFieldOf("energy", START_ENERGY).forGetter(PlayerData::energy),
            Codec.INT.optionalFieldOf("curses_defeated", 0).forGetter(PlayerData::cursesDefeated),
            Codec.INT.optionalFieldOf("missions_completed", 0).forGetter(PlayerData::missionsCompleted),
            Codec.STRING.listOf().optionalFieldOf("unlocked_abilities", List.of())
                    .forGetter(PlayerData::unlockedAbilities),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("mission_progress", Map.of())
                    .forGetter(PlayerData::missionProgress)
    ).apply(i, PlayerData::new));

    public PlayerData {
        unlockedAbilities = List.copyOf(unlockedAbilities);
        missionProgress = Map.copyOf(missionProgress);
    }

    public static PlayerData createDefault() {
        return new PlayerData(NO_RITUAL, 1, 0, Grade.GRADE_4, START_ENERGY, 0, 0, List.of(), Map.of());
    }

    public PlayerData withRitual(String newRitual) {
        return new PlayerData(newRitual, level, xp, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress);
    }

    public PlayerData withAddedXp(int amount) {
        int total = (int) Math.min(Integer.MAX_VALUE, (long) xp + amount);
        return new PlayerData(ritual, level, total, grade, energy, cursesDefeated,
                missionsCompleted, unlockedAbilities, missionProgress);
    }
}
