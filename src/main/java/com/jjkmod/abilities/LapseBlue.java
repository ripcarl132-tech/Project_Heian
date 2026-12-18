package com.jjkmod.abilities;

import com.jjkmod.entities.LapseBlueEntity;
import com.jjkmod.registry.ModEntities;
import java.util.function.BooleanSupplier;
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

/**
 * Lapse blue: una esfera de energía azul que flota donde apuntas y atrae todo hacia ella.
 * La esfera se dibuja con una entidad y una textura ({@link LapseBlueEntity}); aquí está la atracción,
 * el daño y las partículas de aire que entran en espiral.
 */
final class LapseBlue {
    /** Duración en ticks (60 = 3 segundos); coincide con la de la esfera. */
    private static final int DURATION = LapseBlueEntity.LIFETIME;
    /** Distancia hasta la que atrae. */
    private static final double PULL_RADIUS = 9.0;

    private LapseBlue() {
    }

    static void cast(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        HitResult hit = p.pick(14, 0f, false);
        // Sobre un bloque, la esfera flota un poco por encima de la superficie.
        Vec3 center = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().add(0, 1.0, 0) : hit.getLocation();
        Techniques.sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.4f);

        LapseBlueEntity sphere = new LapseBlueEntity(ModEntities.LAPSE_BLUE, level);
        sphere.moveTo(center.x, center.y - 0.25, center.z, 0f, 0f);
        level.addFreshEntity(sphere);

        Techniques.schedule(new BooleanSupplier() {
            int age;

            @Override
            public boolean getAsBoolean() {
                if (p.hasDisconnected()) {
                    sphere.discard();
                    return false;
                }
                if (age >= DURATION) {
                    collapse(level, center);
                    return false;
                }
                pull(level, p, center, age, mult);
                drawAir(level, center);
                if (age % 3 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 2, 0.9, 0.9, 0.9, 0.05);
                }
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

    // ---------- partículas ----------

    /** El aire lejano entra en espiral hacia el núcleo: partículas blancas con velocidad hacia el centro. */
    private static void drawAir(ServerLevel level, Vec3 c) {
        for (int i = 0; i < 6; i++) {
            Vec3 dir = randomDirection(level);
            double distance = 5 + level.random.nextDouble() * 4;
            Vec3 at = c.add(dir.scale(distance));
            Vec3 inward = dir.scale(-1);
            Vec3 tangent = inward.cross(new Vec3(0, 1, 0));
            tangent = tangent.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : tangent.normalize();
            Vec3 velocity = inward.scale(distance * 0.075).add(tangent.scale(distance * 0.03));
            SimpleParticleType type = i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.CLOUD;
            // Con count = 0 las tres cifras siguientes son la velocidad de la partícula.
            level.sendParticles(type, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
        }
    }

    private static void collapse(ServerLevel level, Vec3 c) {
        Techniques.sound(level, c, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.5f, 0.6f);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, 0.2, 0.2, 0.2, 0.3);
        level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 20, 0.2, 0.2, 0.2, 0.2);
    }

    private static Vec3 randomDirection(ServerLevel level) {
        Vec3 d = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian());
        return d.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : d.normalize();
    }
}
