package com.jjkmod.progression;

import com.mojang.serialization.Codec;

/** Grados de hechicero, del inicial al más alto. */
public enum Grade {
    GRADE_4("Grado 4"),
    GRADE_3("Grado 3"),
    GRADE_2("Grado 2"),
    GRADE_1("Grado 1"),
    SPECIAL("Grado especial");

    public static final Codec<Grade> CODEC = Codec.STRING.xmap(Grade::valueOf, Grade::name);

    private final String displayName;

    Grade(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
