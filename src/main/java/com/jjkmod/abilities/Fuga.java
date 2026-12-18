package com.jjkmod.abilities;

import com.jjkmod.networking.ChargePosePayload;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Fuga: flecha de fuego que se carga manteniendo la tecla y se lanza al soltarla.
 * Cuanto más tiempo se mantiene (hasta {@link #FULL_CHARGE} ticks), más daño, alcance y radio de explosión.
 */
final class Fuga {
    /** Ticks para la carga completa (60 = 3 segundos). */
    private static final int FULL_CHARGE = 60;
    /** Seguridad: si la tecla se queda "pegada", la flecha sale sola a los 12 segundos. */
    private static final int HARD_LIMIT = 240;
    private static final double ARROW_SPEED = 2.6;

    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1f, 0.5f, 0.08f), 1.4f);
    private static final DustParticleOptions YELLOW = new DustParticleOptions(new Vector3f(1f, 0.85f, 0.25f), 1.1f);

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();

    private static final class Charge {
        final ServerPlayer owner;
        final float mult;
        int ticks;
        int keySlot = -1;

        Charge(ServerPlayer owner, float mult) {
            this.owner = owner;
            this.mult = mult;
        }

        float fraction() {
            return Math.min(1f, ticks / (float) FULL_CHARGE);
        }
    }

    private Fuga() {
    }

    // ---------- control de la carga ----------

    static void start(ServerPlayer p, float mult) {
        if (CHARGES.containsKey(p.getUUID())) {
            return;
        }
        Charge charge = new Charge(p, mult);
        CHARGES.put(p.getUUID(), charge);
        pose(p, true);
        Techniques.sound(p.serverLevel(), p.position(), SoundEvents.FIRECHARGE_USE, 1.4f, 0.7f);
        Techniques.schedule(() -> tick(charge));
    }

    /** La tecla que inició la carga queda registrada para que otras teclas no la suelten. */
    static void bindKey(ServerPlayer p, int keySlot) {
        Charge charge = CHARGES.get(p.getUUID());
        if (charge != null && charge.keySlot == -1) {
            charge.keySlot = keySlot;
        }
    }

    /** Se suelta la tecla: sale la flecha con la carga acumulada. */
    static void release(ServerPlayer p, int keySlot) {
        Charge charge = CHARGES.get(p.getUUID());
        if (charge == null || (charge.keySlot != -1 && charge.keySlot != keySlot)) {
            return;
        }
        CHARGES.remove(p.getUUID());
        pose(p, false);
        fire(charge);
    }

    static void clear() {
        CHARGES.clear();
    }

    private static void cancel(Charge charge) {
        CHARGES.remove(charge.owner.getUUID());
        pose(charge.owner, false);
    }

    private static void pose(ServerPlayer p, boolean charging) {
        ChargePosePayload payload = new ChargePosePayload(p.getId(), charging);
        ServerPlayNetworking.send(p, payload);
        for (ServerPlayer other : PlayerLookup.tracking(p)) {
            ServerPlayNetworking.send(other, payload);
        }
    }

    private static boolean tick(Charge charge) {
        ServerPlayer p = charge.owner;
        if (CHARGES.get(p.getUUID()) != charge) {
            return false;
        }
        if (!p.isAlive() || p.hasDisconnected() || p.isSpectator()) {
            cancel(charge);
            return false;
        }
        if (++charge.ticks >= HARD_LIMIT) {
            release(p, charge.keySlot);
            return false;
        }
        ServerLevel level = p.serverLevel();
        float f = charge.fraction();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 1, false, false, false));
        if (charge.ticks % 2 == 0) {
            drawBow(level, p, f);
        }
        if (charge.ticks % 20 == 0 && charge.ticks <= FULL_CHARGE) {
            Techniques.sound(level, p.position(), SoundEvents.BLAZE_SHOOT, 0.7f, 0.6f + f * 0.8f);
        }
        if (charge.ticks % 4 == 0) {
            int filled = Math.round(f * 10);
            String bar = "█".repeat(filled) + "░".repeat(10 - filled);
            p.displayClientMessage(Component.literal("Fuga  " + bar + "  " + Math.round(f * 100) + "%")
                    .withStyle(f >= 1f ? ChatFormatting.GOLD : ChatFormatting.RED), true);
        }
        return true;
    }

    // ---------- arco de fuego ----------

    private static void drawBow(ServerLevel level, ServerPlayer p, float f) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look).normalize();
        Vec3 grip = eye.add(look.scale(1.25)).add(up.scale(-0.3)).add(side.scale(-0.2));
        Vec3 top = grip.add(up.scale(0.95)).subtract(look.scale(0.4));
        Vec3 bottom = grip.add(up.scale(-0.95)).subtract(look.scale(0.4));
        Vec3 nock = grip.subtract(look.scale(0.15 + 0.6 * f));

        // Arco: una curva cuyos extremos se acercan al arquero.
        for (int i = -6; i <= 6; i++) {
            double t = i / 6.0;
            Vec3 at = grip.add(up.scale(t * 0.95)).subtract(look.scale(t * t * 0.4));
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.005);
            if (i % 2 == 0) {
                Techniques.dust(level, ORANGE, at, 1, 0.03);
            }
        }
        // Cuerda tensada hasta la flecha.
        for (int i = 1; i <= 4; i++) {
            double t = i / 5.0;
            Techniques.dust(level, YELLOW, top.add(nock.subtract(top).scale(t)), 1, 0.01);
            Techniques.dust(level, YELLOW, bottom.add(nock.subtract(bottom).scale(t)), 1, 0.01);
        }
        // Flecha de fuego apoyada en el arco.
        Vec3 tip = grip.add(look.scale(0.5));
        for (int i = 0; i <= 8; i++) {
            Vec3 at = nock.add(tip.subtract(nock).scale(i / 8.0));
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 1, 0.01, 0.01, 0.01, 0.003);
        }
        Techniques.dust(level, YELLOW, tip, 2, 0.05);
        // Brasas que suben y se juntan según crece la carga.
        int embers = 1 + Math.round(f * 5);
        level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1.0, p.getZ(), embers, 0.5, 0.6, 0.5, 0.02);
        if (f >= 1f) {
            level.sendParticles(ParticleTypes.LAVA, grip.x, grip.y, grip.z, 1, 0.4, 0.4, 0.4, 0);
        }
    }

    // ---------- flecha ----------

    private static void fire(Charge charge) {
        ServerPlayer p = charge.owner;
        ServerLevel level = p.serverLevel();
        float f = charge.fraction();
        float damage = (6 + 20 * f) * charge.mult;
        double range = 14 + 30 * f;
        double radius = 2 + 3 * f;
        Vec3 dir = p.getLookAngle();
        Vec3 start = p.getEyePosition().add(dir.scale(0.8)).add(0, -0.25, 0);
        p.swing(InteractionHand.MAIN_HAND, true);
        Techniques.sound(level, start, SoundEvents.BLAZE_SHOOT, 2f, 0.5f + 0.2f * (1 - f));
        Techniques.sound(level, start, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2f, 1.3f);

        Techniques.schedule(new BooleanSupplier() {
            Vec3 pos = start;
            double traveled;

            @Override
            public boolean getAsBoolean() {
                if (p.hasDisconnected() || !level.isLoaded(BlockPos.containing(pos))) {
                    return false;
                }
                Vec3 next = pos.add(dir.scale(ARROW_SPEED));
                BlockHitResult block = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, p));
                boolean hitBlock = block.getType() != HitResult.Type.MISS;
                Vec3 end = hitBlock ? block.getLocation() : next;

                // La primera criatura que cruza el camino detiene la flecha.
                LivingEntity target = null;
                double best = Double.MAX_VALUE;
                Vec3 mid = pos.add(end).scale(0.5);
                for (LivingEntity e : Techniques.nearAll(level, p, mid, pos.distanceTo(end) / 2 + 2.5)) {
                    Optional<Vec3> at = e.getBoundingBox().inflate(0.5).clip(pos, end);
                    if (at.isPresent() && at.get().distanceTo(pos) < best) {
                        best = at.get().distanceTo(pos);
                        target = e;
                        end = at.get();
                    }
                }
                if (target != null && Nullify.blocks(target)) {
                    fizzle(level, end);
                    return false;
                }

                drawArrow(level, pos, end, dir);
                traveled += pos.distanceTo(end);
                pos = end;
                if (hitBlock || target != null || traveled >= range) {
                    explode(level, p, pos, damage, radius, f);
                    return false;
                }
                return true;
            }
        });
    }

    private static void drawArrow(ServerLevel level, Vec3 from, Vec3 to, Vec3 dir) {
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        // Estela entre la posición anterior y la nueva.
        double length = from.distanceTo(to);
        for (double d = 0; d <= length; d += 0.7) {
            Vec3 at = from.add(dir.scale(d));
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0.01);
            level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0.01);
        }
        // Cabeza, astil y plumas de la flecha.
        level.sendParticles(ParticleTypes.FLAME, to.x, to.y, to.z, 8, 0.12, 0.12, 0.12, 0.03);
        Techniques.dust(level, YELLOW, to, 3, 0.1);
        for (int i = 1; i <= 7; i++) {
            Vec3 at = to.subtract(dir.scale(i * 0.4));
            Techniques.dust(level, ORANGE, at, 1, 0.04);
        }
        Vec3 tail = to.subtract(dir.scale(3.0));
        for (int k = 1; k <= 4; k++) {
            Vec3 back = tail.subtract(dir.scale(k * 0.15));
            double spread = k * 0.14;
            level.sendParticles(ParticleTypes.FLAME, back.x + side.x * spread, back.y + side.y * spread,
                    back.z + side.z * spread, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, back.x - side.x * spread, back.y - side.y * spread,
                    back.z - side.z * spread, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, back.x + up.x * spread, back.y + up.y * spread,
                    back.z + up.z * spread, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, back.x - up.x * spread, back.y - up.y * spread,
                    back.z - up.z * spread, 1, 0, 0, 0, 0);
        }
    }

    private static void fizzle(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 30, 0.4, 0.4, 0.4, 0.05);
        Techniques.sound(level, at, SoundEvents.FIRECHARGE_USE, 1f, 0.5f);
    }

    private static void explode(ServerLevel level, ServerPlayer p, Vec3 at, float damage, double radius, float f) {
        Techniques.sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2.5f, 0.5f);
        Techniques.sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 1.2f);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2 + Math.round(f * 4), radius * 0.4, radius * 0.3,
                radius * 0.4, 0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 80 + Math.round(f * 120), radius * 0.35,
                radius * 0.35, radius * 0.35, 0.12);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 20, radius * 0.4, radius * 0.3, radius * 0.4, 0);
        level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 40, radius * 0.4, radius * 0.4, radius * 0.4, 0.05);
        for (LivingEntity e : Techniques.near(level, p, at, radius)) {
            double distance = e.getBoundingBox().getCenter().distanceTo(at);
            float falloff = (float) Math.max(0.4, 1 - 0.5 * distance / (radius + e.getBbWidth()));
            if (Techniques.hurt(p, e, damage * falloff)) {
                e.setRemainingFireTicks(60 + Math.round(f * 140));
                Vec3 away = e.getBoundingBox().getCenter().subtract(at);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : away.normalize();
                e.setDeltaMovement(away.scale(0.5 + 0.8 * f).add(0, 0.35, 0));
                e.hurtMarked = true;
            }
        }
    }
}
