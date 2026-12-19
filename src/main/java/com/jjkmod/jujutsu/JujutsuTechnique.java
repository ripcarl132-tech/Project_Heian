package com.jjkmod.jujutsu;

import com.jjkmod.progression.Grade;

/** Técnicas de jujutsu: las puede aprender cualquier jugador, sea cual sea su ritual. */
public enum JujutsuTechnique {
    REVERSE("jujutsu:reverse", "Técnica inversa", Grade.GRADE_3, 40, 6,
            "Cura tu cuerpo con energía maldita positiva");

    private final String key;
    private final String displayName;
    private final Grade minGrade;
    private final int cost;
    private final int cooldown;
    private final String description;

    JujutsuTechnique(String key, String displayName, Grade minGrade, int cost, int cooldown, String description) {
        this.key = key;
        this.displayName = displayName;
        this.minGrade = minGrade;
        this.cost = cost;
        this.cooldown = cooldown;
        this.description = description;
    }

    /** Identificador que se guarda en los datos del jugador. */
    public String key() { return key; }
    public String displayName() { return displayName; }
    /** Grado mínimo para poder aprenderla. */
    public Grade minGrade() { return minGrade; }
    public int cost() { return cost; }
    /** Recarga en segundos. */
    public int cooldown() { return cooldown; }
    public String description() { return description; }
}
