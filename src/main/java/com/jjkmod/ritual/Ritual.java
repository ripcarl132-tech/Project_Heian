package com.jjkmod.ritual;

import com.jjkmod.progression.Grade;
import java.util.List;

/** Rituales y sus habilidades. Los costes (EM) y enfriamientos (s) son provisionales. */
public enum Ritual {
    SANTUARIO("santuario", "Santuario", List.of(
            new Ability("Desmantelar", Grade.GRADE_4, 15, 3),
            new Ability("Cleave", Grade.GRADE_3, 25, 6),
            new Ability("Fuga", Grade.GRADE_2, 35, 10),
            new Ability("Santuario Malévolo", Grade.SPECIAL, 100, 120))),
    INFINITO("infinito", "Infinito", List.of(
            new Ability("Infinito", Grade.GRADE_4, 30, 20),
            new Ability("Lapse blue", Grade.GRADE_3, 20, 6),
            new Ability("Rojo", Grade.GRADE_2, 35, 10),
            new Ability("Púrpura", Grade.SPECIAL, 90, 90))),
    DIEZ_SOMBRAS("diez_sombras", "Diez Sombras", List.of(
            new Ability("Perros Divinos", Grade.GRADE_4, 25, 20),
            new Ability("Nue", Grade.GRADE_3, 30, 25),
            new Ability("Sapos", Grade.GRADE_2, 30, 25),
            new Ability("Max Elephant", Grade.GRADE_1, 50, 45)));

    public record Ability(String name, Grade grade, int cost, int cooldown) {
    }

    private final String id;
    private final String displayName;
    private final List<Ability> abilities;

    Ritual(String id, String displayName, List<Ability> abilities) {
        this.id = id;
        this.displayName = displayName;
        this.abilities = abilities;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public List<Ability> abilities() {
        return abilities;
    }

    public static Ritual byId(String id) {
        for (Ritual ritual : values()) {
            if (ritual.id.equals(id)) {
                return ritual;
            }
        }
        return null;
    }
}
