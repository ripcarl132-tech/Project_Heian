package com.jjkmod.abilities;

import com.jjkmod.combat.Stats;
import com.jjkmod.entities.LapseOrbEntity;
import com.jjkmod.player.PlayerDataManager;
import com.jjkmod.registry.ExtraEntities;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Azul con carga: se mantiene la tecla y la esfera crece delante de la mano; al soltar sale lanzada
 * y atrae a todo lo cercano. Cuanto más carga, más tamaño, alcance, atracción y daño.
 */
final class LapseBlueCharge {
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.25f, 0.66f, 1f), 1.2f);
    private static final Map<UUID, LapseOrbEntity> ACTIVE = new HashMap<>();
    private static final Map<UUID, Integer> STARTED = new HashMap<>();
    private static final int MAX_CHARGE_TICKS = 60;

    private LapseBlueCharge() {
    }

    /** Posición de la esfera mientras se carga: delante y algo a un lado, a la altura de la mano levantada. */
    private static Vec3 handPosition(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        return p.getEyePosition().add(look.scale(1.5)).add(side.scale(0.35)).add(0, -0.1, 0);
    }

    static void start(ServerPlayer p) {
        if (ACTIVE.containsKey(p.getUUID())) {
            return;
        }
        ServerLevel level = p.serverLevel();
        LapseOrbEntity orb = new LapseOrbEntity(ExtraEntities.LAPSE_ORB, level);
        Vec3 at = handPosition(p);
        orb.setPos(at.x, at.y, at.z);
        orb.setOrbSize(0.2f);
        level.addFreshEntity(orb);
        ACTIVE.put(p.getUUID(), orb);
        STARTED.put(p.getUUID(), p.server.getTickCount());
        Techniques.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 1.8f);
        Techniques.schedule(() -> {
            LapseOrbEntity current = ACTIVE.get(p.getUUID());
            if (current != orb) {
                return false; // ya se lanzó o se canceló
            }
            int ticks = p.server.getTickCount() - STARTED.get(p.getUUID());
            if (!p.isAlive() || p.hasDisconnected() || ticks > 240) {
                orb.discard();
                ACTIVE.remove(p.getUUID());
                STARTED.remove(p.getUUID());
                return false;
            }
            float charge = Math.min(1f, ticks / (float) MAX_CHARGE_TICKS);
            Vec3 pos = handPosition(p);
            orb.setPos(pos.x, pos.y, pos.z);
            orb.setOrbSize(0.25f + 1.25f * charge);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 1, false, false, false));
            for (int i = 0; i < 4; i++) {
                double a = level.random.nextDouble() * Math.PI * 2;
                double r = 0.8 + 1.6 * charge;
                double h = (level.random.nextDouble() - 0.5) * r;
                level.sendParticles(BLUE, pos.x + Math.cos(a) * r, pos.y + h, pos.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            int bars = (int) (charge * 10);
            p.displayClientMessage(Component.literal("Azul [" + "#".repeat(bars) + "-".repeat(10 - bars) + "]"), true);
            if (ticks == 20 || ticks == 40 || ticks == 60) {
                Techniques.sound(level, pos, SoundEvents.BEACON_POWER_SELECT, 1f, 0.8f + ticks / 100f);
            }
            return true;
        });
    }

    /** Se llama al soltar la tecla. Devuelve true si había una carga de Azul en curso. */
    static boolean release(ServerPlayer p) {
        LapseOrbEntity orb = ACTIVE.remove(p.getUUID());
        Integer start = STARTED.remove(p.getUUID());
        if (orb == null || start == null) {
            return false;
        }
        float charge = Math.min(1f, (p.server.getTickCount() - start) / (float) MAX_CHARGE_TICKS);
        launch(p, orb, charge, Stats.techniqueMultiplier(PlayerDataManager.get(p)));
        return true;
    }

    private static void launch(ServerPlayer p, LapseOrbEntity orb, float charge, float mult) {
        ServerLevel level = p.serverLevel();
        final Vec3 dir = p.getLookAngle();
        final double radius = 3.5 + 6.5 * charge;
        final double range = 10 + 24 * charge;
        final double pull = 0.22 + 0.5 * charge;
        final int linger = 30 + (int) (70 * charge);
        final float damage = (1.5f + 5f * charge) * mult;
        orb.setOrbSize(0.9f + 1.4f * charge);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        Techniques.sound(level, orb.position(), SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.5f);
        Techniques.sound(level, orb.position(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2f, 0.7f);
        Techniques.schedule(new java.util.function.BooleanSupplier() {
            Vec3 pos = orb.position();
            double traveled;
            boolean anchored;
            int age;
            int anchoredAge;

            @Override
            public boolean getAsBoolean() {
                if (p.hasDisconnected() || !orb.isAlive()) {
                    orb.discard();
                    return false;
                }
                age++;
                if (!anchored) {
                    Vec3 next = pos.add(dir.scale(1.1));
                    BlockPos bp = BlockPos.containing(next);
                    if (!level.isLoaded(bp) || level.getBlockState(bp).blocksMotion() || traveled >= range) {
                        anchored = true;
                    } else {
                        pos = next;
                        traveled += 1.1;
                        orb.setPos(pos.x, pos.y, pos.z);
                    }
                } else if (++anchoredAge > linger) {
                    implode(level, p, pos, damage, charge);
                    orb.discard();
                    return false;
                }
                double reach = radius * (anchored ? 1.25 : 1.0);
                double force = pull * (anchored ? 1.4 : 1.0);
                for (LivingEntity e : Techniques.near(level, p, pos, reach)) {
                    Vec3 to = pos.subtract(e.getBoundingBox().getCenter());
                    double dist = to.length();
                    if (dist > 0.4) {
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.55).add(to.normalize().scale(Math.min(force, dist * 0.6))));
                        e.hurtMarked = true;
                    }
                    if (dist < 1.9 && age % 4 == 0) {
                        e.invulnerableTime = 0;
                        Techniques.hurt(p, e, damage);
                    }
                }
                for (int i = 0; i < 6; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2;
                    double r = orb.orbSize() * (0.6 + level.random.nextDouble() * 0.8);
                    double h = (level.random.nextDouble() - 0.5) * r * 1.4;
                    level.sendParticles(BLUE, pos.x + Math.cos(a) * r, pos.y + h, pos.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 2, 0.3, 0.3, 0.3, 0.02);
                return true;
            }
        });
    }

    private static void implode(ServerLevel level, ServerPlayer p, Vec3 at, float damage, float charge) {
        Techniques.sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.6f, 0.6f);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 50, 1.2, 1.2, 1.2, 0.15);
        level.sendParticles(BLUE, at.x, at.y, at.z, 60, 1.5, 1.5, 1.5, 0);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        for (LivingEntity e : Techniques.near(level, p, at, 3 + 2 * charge)) {
            Techniques.hurt(p, e, damage * 2);
        }
    }

    static void clear() {
        for (LapseOrbEntity orb : ACTIVE.values()) {
            orb.discard();
        }
        ACTIVE.clear();
        STARTED.clear();
    }
}
