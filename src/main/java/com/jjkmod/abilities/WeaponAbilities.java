package com.jjkmod.abilities;

import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.player.PlayerDataManager;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Habilidades de clic derecho de las armas de grado especial. */
public final class WeaponAbilities {
    private WeaponAbilities() {
    }

    private static boolean pay(ServerPlayer p, float cost) {
        PlayerData data = PlayerDataManager.get(p);
        if (data.energy() < cost) {
            p.displayClientMessage(Component.literal("Energía maldita insuficiente"), true);
            return false;
        }
        PlayerDataManager.update(p, d -> d.withEnergy(d.energy() - cost));
        AbilityService.sync(p);
        return true;
    }

    private static float multiplier(ServerPlayer p) {
        return Stats.techniqueMultiplier(PlayerDataManager.get(p));
    }

    /** Alabarda Celestial Invertida: 8 segundos de bloqueo contra técnicas de ritual. */
    public static boolean nullify(ServerPlayer p) {
        if (!pay(p, 25)) {
            return false;
        }
        ServerLevel level = p.serverLevel();
        Nullify.activate(p, 160);
        Techniques.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 1.6f);
        p.displayClientMessage(Component.literal("Anulación activa"), true);
        Techniques.schedule(new BooleanSupplier() {
            int age;

            @Override
            public boolean getAsBoolean() {
                if (age++ >= 160 || !p.isAlive() || p.hasDisconnected()) {
                    return false;
                }
                if (age % 3 == 0) {
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI / 5 + age * 0.2;
                        level.sendParticles(ParticleTypes.END_ROD, p.getX() + Math.cos(a) * 1.1,
                                p.getY() + 0.1 + (age % 20) / 10.0, p.getZ() + Math.sin(a) * 1.1, 1, 0, 0, 0, 0);
                    }
                }
                return true;
            }
        });
        return true;
    }

    /** Katana Divide Almas: corte frontal que ignora la armadura. */
    public static boolean soulSlash(ServerPlayer p) {
        if (!pay(p, 30)) {
            return false;
        }
        float mult = multiplier(p);
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        p.swing(InteractionHand.MAIN_HAND, true);
        Techniques.sound(level, eye, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
        for (LivingEntity e : Techniques.nearAll(level, p, eye.add(look.scale(2.8)), 3.8)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 6 || to.normalize().dot(look) < 0.5) {
                continue;
            }
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().indirectMagic(p, p), 14 * mult + e.getMaxHealth() * 0.06f);
            level.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY(0.5), e.getZ(), 12, 0.3, 0.5, 0.3, 0.05);
        }
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(look).normalize();
        for (int i = -12; i <= 12; i++) {
            double t = i / 12.0;
            Vec3 c = eye.add(look.scale(3.0 + (1 - t * t))).add(side.scale(t * 3.0)).add(up.scale(t * 0.6));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 1, 0.03, 0.03, 0.03, 0.01);
            level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 1, 0.1, 0.1, 0.1, 0.02);
        }
        return true;
    }

    /** Katana Roja: embestida hacia delante que hiere a todo lo que atraviesa. */
    public static boolean crimsonDash(ServerPlayer p) {
        Vec3 flat = p.getLookAngle().multiply(1, 0, 1);
        if (flat.lengthSqr() < 1.0E-4 || !pay(p, 30)) {
            return false;
        }
        final Vec3 dir = flat.normalize();
        final float mult = multiplier(p);
        ServerLevel level = p.serverLevel();
        p.setDeltaMovement(dir.x * 1.9, 0.15, dir.z * 1.9);
        p.hurtMarked = true;
        Techniques.sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
        Set<UUID> hit = new HashSet<>();
        Techniques.schedule(new BooleanSupplier() {
            int age;

            @Override
            public boolean getAsBoolean() {
                if (age++ >= 9 || !p.isAlive() || p.hasDisconnected()) {
                    return false;
                }
                Techniques.dust(level, Techniques.RED, p.position().add(0, 0.9, 0), 10, 0.35);
                if (age % 3 == 0) {
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY(0.6), p.getZ(), 1, 0.2, 0.2, 0.2, 0);
                }
                for (LivingEntity e : Techniques.nearAll(level, p, p.position().add(0, 1, 0), 2.3)) {
                    if (hit.add(e.getUUID())) {
                        e.hurt(p.damageSources().playerAttack(p), 12 * mult);
                    }
                }
                return true;
            }
        });
        return true;
    }
}
