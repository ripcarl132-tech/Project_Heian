package com.jjkmod.abilities;

import java.util.function.BooleanSupplier;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Lapse blue: una esfera de energía azul que flota donde apuntas y atrae todo hacia ella.
 * Arrastra criaturas, objetos sueltos y proyectiles, y se ve cómo el aire entra en espiral hacia el núcleo.
 */
final class LapseBlue {
    /** Duración en ticks (60 = 3 segundos). */
    private static final int DURATION = 60;
    /** Distancia hasta la que atrae. */
    private static final double PULL_RADIUS = 9.0;

    private static final DustParticleOptions CORE = new DustParticleOptions(new Vector3f(0.4f, 0.85f, 1f), 2.2f);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.9f, 0.97f, 1f), 1.6f);
    private static final DustParticleOptions ARC = new DustParticleOptions(new Vector3f(0.8f, 0.93f, 1f), 0.9f);

    private LapseBlue() {
    }

    static void cast(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        HitResult hit = p.pick(14, 0f, false);
        // Sobre un bloque, la esfera flota un poco por encima de la superficie.
        Vec3 center = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().add(0, 1.0, 0) : hit.getLocation();
        Techniques.sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.4f);

        // Tres anillos de energía inclinados de forma distinta que giran alrededor de la esfera.
        Vec3[][] rings = new Vec3[3][2];
        for (int k = 0; k < rings.length; k++) {
            Vec3 normal = randomDirection(level);
            Vec3 u = normal.cross(new Vec3(0, 1, 0));
            u = u.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : u.normalize();
            rings[k][0] = u;
            rings[k][1] = normal.cross(u);
        }

        Techniques.schedule(new BooleanSupplier() {
            int age;

            @Override
            public boolean getAsBoolean() {
                if (p.hasDisconnected()) {
                    return false;
                }
                if (age >= DURATION) {
                    collapse(level, center);
                    return false;
                }
                pull(level, p, center, age, mult);
                drawSphere(level, center, age);
                drawRings(level, center, rings, age);
                drawAir(level, center);
                if (age % 20 == 0) {
                    Techniques.sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 0.5f, 0.3f);
                }
                age++;
                return true;
            }
        });
    }

    // ---------- atracción ----------

    private static void pull(ServerLevel level, ServerPlayer p, Vec3 center, int age, float mult) {
        for (LivingEntity e : Techniques.near(level, p, center, PULL_RADIUS)) {
            Vec3 pull = center.subtract(e.getBoundingBox().getCenter());
            double distance = pull.length();
            if (distance > 0.5) {
                // Tira con más fuerza cuanto más cerca está del núcleo.
                double strength = 0.30 + 0.35 * (1 - Math.min(1, distance / PULL_RADIUS));
                e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(pull.normalize().scale(strength)));
                e.hurtMarked = true;
            }
            if (age % 10 == 0 && distance < 2.5) {
                e.invulnerableTime = 0;
                TechniqueDamage.hurt(e, p.damageSources().playerAttack(p), 1.5f * mult);
            }
        }
        // Objetos sueltos, experiencia, bloques que caen y flechas ajenas también son arrastrados.
        AABB box = new AABB(center, center).inflate(PULL_RADIUS);
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, x -> isLoose(x, p))) {
            Vec3 pull = center.subtract(e.position());
            double distance = pull.length();
            if (distance > 0.6 && distance <= PULL_RADIUS) {
                e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(pull.normalize().scale(0.25)));
                e.hurtMarked = true;
            }
        }
    }

    private static boolean isLoose(Entity e, ServerPlayer owner) {
        return e instanceof ItemEntity || e instanceof ExperienceOrb || e instanceof FallingBlockEntity
                || (e instanceof Projectile && ((Projectile) e).getOwner() != owner);
    }

    // ---------- efectos visuales ----------

    /** Núcleo brillante que crece al empezar y late mientras dura. */
    private static void drawSphere(ServerLevel level, Vec3 c, int age) {
        double grow = Math.min(1.0, age / 8.0);
        double radius = (0.35 + 0.65 * grow) * (1.0 + 0.06 * Math.sin(age * 0.8));
        for (int i = 0; i < 9; i++) {
            Techniques.dust(level, i % 3 == 0 ? WHITE : CORE, c.add(randomInSphere(level, radius)), 1, 0.05);
        }
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 2, radius * 0.4, radius * 0.4, radius * 0.4, 0.01);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 3, radius * 0.6, radius * 0.6, radius * 0.6, 0.02);
        // Chispas en el borde: la energía se ve irregular, como en el anime.
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 2, radius * 1.2, radius * 1.2, radius * 1.2, 0.05);
    }

    /** Arcos finos de luz que giran alrededor de la esfera. */
    private static void drawRings(ServerLevel level, Vec3 c, Vec3[][] rings, int age) {
        if (age % 2 != 0) {
            return;
        }
        double grow = Math.min(1.0, age / 10.0);
        for (int k = 0; k < rings.length; k++) {
            double radius = (1.5 + 0.45 * k) * grow;
            double phase = age * (k % 2 == 0 ? 0.30 : -0.24) + k * 2.1;
            for (int i = 0; i < 8; i++) {
                double a = phase + i * 0.1;
                Vec3 at = c.add(rings[k][0].scale(Math.cos(a) * radius)).add(rings[k][1].scale(Math.sin(a) * radius));
                Techniques.dust(level, ARC, at, 1, 0.0);
            }
        }
    }

    /** El aire lejano entra en espiral hacia el núcleo: partículas con velocidad hacia el centro. */
    private static void drawAir(ServerLevel level, Vec3 c) {
        for (int i = 0; i < 8; i++) {
            Vec3 dir = randomDirection(level);
            double distance = 5 + level.random.nextDouble() * 4;
            Vec3 at = c.add(dir.scale(distance));
            Vec3 inward = dir.scale(-1);
            Vec3 tangent = inward.cross(new Vec3(0, 1, 0));
            tangent = tangent.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : tangent.normalize();
            Vec3 velocity = inward.scale(distance * 0.075).add(tangent.scale(distance * 0.03));
            SimpleParticleType type = i % 4 == 0 ? ParticleTypes.CLOUD
                    : (i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME);
            // Con count = 0 las tres cifras siguientes son la velocidad de la partícula.
            level.sendParticles(type, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
        }
    }

    private static void collapse(ServerLevel level, Vec3 c) {
        Techniques.sound(level, c, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.5f, 0.6f);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 40, 0.2, 0.2, 0.2, 0.35);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 25, 0.3, 0.3, 0.3, 0.2);
    }

    // ---------- utilidades ----------

    private static Vec3 randomDirection(ServerLevel level) {
        Vec3 d = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian());
        return d.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : d.normalize();
    }

    private static Vec3 randomInSphere(ServerLevel level, double radius) {
        return randomDirection(level).scale(radius * Math.cbrt(level.random.nextDouble()));
    }
}
