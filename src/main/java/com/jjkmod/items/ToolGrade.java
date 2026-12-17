package com.jjkmod.items;

/** Rango de una herramienta maldita, de grado 3 a grado especial. */
public enum ToolGrade {
    GRADE_3("Grado 3", 2),
    GRADE_2("Grado 2", 3),
    GRADE_1("Grado 1", 4),
    SPECIAL("Grado especial", 5);

    private final String displayName;
    private final int attackBonus;

    ToolGrade(String displayName, int attackBonus) {
        this.displayName = displayName;
        this.attackBonus = attackBonus;
    }

    public String displayName() {
        return displayName;
    }

    /** Daño extra sobre el daño base de la espada. */
    public int attackBonus() {
        return attackBonus;
    }
}
