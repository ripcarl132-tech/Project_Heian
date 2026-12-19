package com.jjkmod.entities;

/** Clasificación de las maldiciones: más grado = más vida, más daño y menos apariciones. */
public enum CurseGrade {
    WEAK("curse_weak", "Maldición de grado 4", 10, 2, 0.27, 0.0, 0.35f, 0.7f, 0.8f, 20, 3, 8, 1),
    GRADE_3("curse_3", "Maldición de grado 3", 30, 5, 0.26, 0.2, 1.0f, 0.6f, 1.8f, 8, 2, 25, 1),
    GRADE_2("curse_2", "Maldición de grado 2", 70, 8, 0.27, 0.4, 1.2f, 0.7f, 2.1f, 3, 1, 80, 1),
    GRADE_1("curse_1", "Maldición de grado 1", 160, 13, 0.28, 0.7, 1.5f, 0.9f, 2.7f, 1, 1, 250, 3),
    SPECIAL("curse_special", "Maldición de grado especial", 420, 22, 0.30, 1.0, 2.0f, 1.2f, 3.6f, 1, 1, 900, 12);

    private final String id;
    private final String displayName;
    private final double health;
    private final double damage;
    private final double speed;
    private final double knockbackResistance;
    private final float scale;
    private final float width;
    private final float height;
    private final int weight;
    private final int group;
    private final int xp;
    private final int rarity;

    CurseGrade(String id, String displayName, double health, double damage, double speed,
               double knockbackResistance, float scale, float width, float height,
               int weight, int group, int xp, int rarity) {
        this.id = id;
        this.displayName = displayName;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.knockbackResistance = knockbackResistance;
        this.scale = scale;
        this.width = width;
        this.height = height;
        this.weight = weight;
        this.group = group;
        this.xp = xp;
        this.rarity = rarity;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public double health() { return health; }
    public double damage() { return damage; }
    public double speed() { return speed; }
    public double knockbackResistance() { return knockbackResistance; }
    public float scale() { return scale; }
    public float width() { return width; }
    public float height() { return height; }
    /** Peso de aparición natural (el zombi vale 100). */
    public int weight() { return weight; }
    public int group() { return group; }
    public int xp() { return xp; }
    /** 1 de cada N intentos de aparición se acepta. */
    public int rarity() { return rarity; }
}
