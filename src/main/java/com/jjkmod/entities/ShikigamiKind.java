package com.jjkmod.entities;

/** Invocaciones de Diez Sombras. */
public enum ShikigamiKind {
    DOG("shikigami_dog", "Perro divino", 28, 6, 0.38, 0.9f, 0.6f, 0.85f, 45, false),
    NUE("shikigami_nue", "Nue", 24, 7, 0.30, 1.0f, 0.7f, 0.9f, 40, true),
    TOAD("shikigami_toad", "Sapo", 8, 2.5, 0.30, 0.5f, 0.5f, 0.5f, 30, false),
    ELEPHANT("shikigami_elephant", "Max Elephant", 120, 16, 0.28, 2.4f, 1.6f, 2.6f, 35, false);

    private final String id;
    private final String displayName;
    private final double health;
    private final double damage;
    private final double speed;
    private final float scale;
    private final float width;
    private final float height;
    private final int lifetimeSeconds;
    private final boolean flying;

    ShikigamiKind(String id, String displayName, double health, double damage, double speed,
                  float scale, float width, float height, int lifetimeSeconds, boolean flying) {
        this.id = id;
        this.displayName = displayName;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.scale = scale;
        this.width = width;
        this.height = height;
        this.lifetimeSeconds = lifetimeSeconds;
        this.flying = flying;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public double health() { return health; }
    public double damage() { return damage; }
    public double speed() { return speed; }
    public float scale() { return scale; }
    public float width() { return width; }
    public float height() { return height; }
    public int lifetimeSeconds() { return lifetimeSeconds; }
    public boolean flying() { return flying; }
}
