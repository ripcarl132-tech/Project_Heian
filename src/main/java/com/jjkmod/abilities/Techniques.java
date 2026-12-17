package com.jjkmod.abilities;

import com.jjkmod.entities.ShikigamiEntity;
import com.jjkmod.entities.ShikigamiKind;
import com.jjkmod.registry.ModEntities;
import com.jjkmod.ritual.Ritual;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Las once técnicas de los tres rituales (Desmantelar vive en {@link Dismantle}). */
public final class Techniques {
    static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.9f, 0.05f, 0.15f), 1.3f);
    static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.03f, 0f, 0f), 1.4f);
    static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.15f, 0.55f, 1f), 1.3f);
    static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.65f, 0.2f, 1f), 1.8f);

    /** Efecto que dura varios ticks. Devuelve false cuando termina. */
    private interface Task {
        boolean tick();
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<UUID, Integer> INFINITY_UNTIL = new HashMap<>();

    private Techniques() {
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (TechniqueDamage.active() && Nullify.isActive(entity)) {
                Nullify.feedback(entity);
                return false;
            }
            if (entity instanceof ServerPlayer player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                Integer until = INFINITY_UNTIL.get(player.getUUID());
                return until == null || player.server.getTickCount() >= until;
            }
            return true;
        });
    }

    public static void tick(MinecraftServer server) {
        TASKS.removeIf(task -> !task.tick());
    }

    public static void clear() {
        TASKS.clear();
        INFINITY_UNTIL.clear();
        Nullify.clear();
    }

    public static void cast(ServerPlayer p, Ritual ritual, int index, float mult) {
        switch (ritual) {
            case SANTUARIO -> {
                switch (index) {
                    case 0 -> Dismantle.cast(p, 6 * mult);
                    case 1 -> cleave(p, mult);
                    case 2 -> flames(p, mult);
                    default -> domain(p, mult);
                }
            }
            case INFINITO -> {
                switch (index) {
                    case 0 -> infinity(p);
                    case 1 -> blue(p, mult);
                    case 2 -> red(p, mult);
                    default -> purple(p, mult);
                }
            }
            case DIEZ_SOMBRAS -> {
                switch (index) {
                    case 0 -> summon(p, ShikigamiKind.DOG, 2);
                    case 1 -> summon(p, ShikigamiKind.NUE, 1);
                    case 2 -> summon(p, ShikigamiKind.TOAD, 5);
                    default -> summon(p, ShikigamiKind.ELEPHANT, 1);
                }
            }
        }
    }

    // ---------- utilidades ----------

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static void dust(ServerLevel level, DustParticleOptions type, Vec3 at, int count, double spread) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    /** Todos los seres cercanos, sin tener en cuenta el bloqueo (para armas). */
    static List<LivingEntity> nearAll(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(center, center).inflate(radius),
                e -> e != owner && e.isAlive() && e.position().distanceTo(center) <= radius + e.getBbWidth());
    }

    /** Seres cercanos que una técnica de ritual puede afectar: los que bloquean quedan fuera. */
    static List<LivingEntity> near(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
        return nearAll(level, owner, center, radius).stream().filter(e -> !Nullify.blocks(e)).toList();
    }

    private static boolean hurt(ServerPlayer owner, LivingEntity target, float damage) {
        return TechniqueDamage.hurt(target, owner.damageSources().playerAttack(owner), damage);
    }

    /** Añade un efecto que se ejecuta cada tick hasta que devuelve false. */
    static void schedule(java.util.function.BooleanSupplier task) {
        TASKS.add(task::getAsBoolean);
    }

    // ---------- Santuario ----------

    private static void cleave(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        p.swing(InteractionHand.MAIN_HAND, true);
        sound(level, eye, SoundEvents.PLAYER_ATTACK_STRONG, 1.6f, 0.6f);
        for (LivingEntity e : near(level, p, eye.add(look.scale(2.5)), 3.5)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 5.5 || to.normalize().dot(look) < 0.4) {
                continue;
            }
            // El daño crece con la vida del objetivo, como en la técnica original.
            if (hurt(p, e, 14 * mult + e.getMaxHealth() * 0.08f)) {
                level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 20, 0.3, 0.4, 0.3, 0.4);
            }
        }
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(look).normalize();
        for (int s = 0; s < 2; s++) {
            for (int i = -12; i <= 12; i++) {
                double t = i / 12.0;
                Vec3 c = eye.add(look.scale(3.2)).add(side.scale(t * 2.8)).add(up.scale(t * (s == 0 ? 1.8 : -1.8)));
                dust(level, Math.abs(i) < 7 ? BLACK : RED, c, 2, 0.04);
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, eye.x + look.x * 3, eye.y + look.y * 3, eye.z + look.z * 3, 2, 0.5, 0.4, 0.5, 0);
    }

    private static void flames(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        sound(level, eye, SoundEvents.BLAZE_SHOOT, 1.5f, 0.7f);
        for (double d = 1; d <= 9; d += 0.5) {
            double r = 0.3 + d * 0.22;
            Vec3 c = eye.add(look.scale(d));
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 8, r * 0.5, r * 0.5, r * 0.5, 0.02);
            level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 1, r * 0.4, r * 0.4, r * 0.4, 0);
            level.sendParticles(ParticleTypes.SMOKE, c.x, c.y, c.z, 2, r * 0.5, r * 0.5, r * 0.5, 0.01);
        }
        for (LivingEntity e : near(level, p, eye.add(look.scale(4.5)), 5)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= 9.5 && to.normalize().dot(look) > 0.75) {
                if (hurt(p, e, 9 * mult)) {
                    e.setRemainingFireTicks(160);
                }
            }
        }
    }

    private static void domain(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 center = p.position();
        sound(level, center, SoundEvents.WITHER_SPAWN, 1.5f, 0.6f);
        TASKS.add(new Task() {
            int age;

            @Override
            public boolean tick() {
                if (age++ >= 120 || !p.isAlive() || p.hasDisconnected()) {
                    return false;
                }
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    dust(level, RED, center.add(Math.cos(a) * 14, 0.15, Math.sin(a) * 14), 1, 0.05);
                }
                for (int i = 0; i < 18; i++) {
                    Vec3 at = center.add((level.random.nextDouble() - 0.5) * 28, level.random.nextDouble() * 6,
                            (level.random.nextDouble() - 0.5) * 28);
                    if (at.distanceTo(center) <= 14) {
                        level.sendParticles(i % 3 == 0 ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                        dust(level, i % 2 == 0 ? RED : BLACK, at, 2, 0.3);
                    }
                }
                if (age % 4 == 0) {
                    for (LivingEntity e : near(level, p, center, 14)) {
                        e.invulnerableTime = 0;
                        hurt(p, e, 3.5f * mult);
                    }
                    sound(level, center, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.5f + level.random.nextFloat() * 0.5f);
                }
                return true;
            }
        });
    }

    // ---------- Infinito ----------

    private static void infinity(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        int until = p.server.getTickCount() + 120;
        INFINITY_UNTIL.put(p.getUUID(), until);
        sound(level, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1f, 0.5f);
        TASKS.add(() -> {
            if (!p.isAlive() || p.hasDisconnected() || p.server.getTickCount() >= until) {
                INFINITY_UNTIL.remove(p.getUUID());
                return false;
            }
            for (int i = 0; i < 8; i++) {
                double a = level.random.nextDouble() * Math.PI * 2;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX() + Math.cos(a) * 1.7,
                        p.getY() + level.random.nextDouble() * 2, p.getZ() + Math.sin(a) * 1.7, 1, 0, 0, 0, 0);
            }
            for (LivingEntity e : near(level, p, p.position(), 2.8)) {
                Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.35);
                e.setDeltaMovement(e.getDeltaMovement().multiply(0.5, 1, 0.5).add(away));
                e.hurtMarked = true;
            }
            return true;
        });
    }

    private static void blue(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 center = p.pick(14, 0f, false).getLocation();
        sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.4f);
        TASKS.add(new Task() {
            int age;

            @Override
            public boolean tick() {
                if (age++ >= 60 || p.hasDisconnected()) {
                    return false;
                }
                for (LivingEntity e : near(level, p, center, 9)) {
                    Vec3 pull = center.subtract(e.getBoundingBox().getCenter());
                    if (pull.length() > 0.5) {
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(pull.normalize().scale(0.45)));
                        e.hurtMarked = true;
                    }
                    if (age % 10 == 0 && pull.length() < 2.5) {
                        e.invulnerableTime = 0;
                        hurt(p, e, 1.5f * mult);
                    }
                }
                for (int i = 0; i < 10; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2;
                    double r = 0.5 + level.random.nextDouble() * 3;
                    Vec3 at = center.add(Math.cos(a) * r, (level.random.nextDouble() - 0.5) * r, Math.sin(a) * r);
                    dust(level, BLUE, at, 1, 0.05);
                }
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y, center.z, 4, 0.3, 0.3, 0.3, 0.02);
                return true;
            }
        });
    }

    private static void red(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 center = p.pick(20, 0f, false).getLocation();
        sound(level, center, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2f, 0.5f);
        dust(level, RED, center, 120, 1.8);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 6, 2, 1, 2, 0);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 0.5, center.z, 1, 0, 0, 0, 0);
        for (LivingEntity e : near(level, p, center, 6)) {
            Vec3 away = e.getBoundingBox().getCenter().subtract(center).normalize();
            hurt(p, e, 14 * mult);
            e.setDeltaMovement(away.scale(1.8).add(0, 0.6, 0));
            e.hurtMarked = true;
        }
    }

    private static void purple(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 origin = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        sound(level, origin, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.6f);
        sound(level, origin, SoundEvents.ENDER_DRAGON_GROWL, 1.5f, 0.8f);
        Set<UUID> hit = new HashSet<>();
        TASKS.add(new Task() {
            int step;

            @Override
            public boolean tick() {
                if (step >= 14 || p.hasDisconnected()) {
                    return false;
                }
                for (int k = 0; k < 3; k++) {
                    Vec3 c = origin.add(dir.scale(2 + step * 3 + k));
                    for (int i = 0; i < 14; i++) {
                        double a = i * Math.PI / 7;
                        Vec3 ring = c.add(randomPerpendicular(dir, a, 2.6));
                        dust(level, i % 3 == 0 ? BLUE : i % 3 == 1 ? PURPLE : RED, ring, 1, 0.1);
                    }
                    dust(level, PURPLE, c, 8, 0.9);
                    carve(level, p, c);
                    for (LivingEntity e : near(level, p, c, 4)) {
                        if (hit.add(e.getUUID())) {
                            hurt(p, e, 40 * mult);
                        }
                    }
                }
                step++;
                return true;
            }
        });
    }

    private static Vec3 randomPerpendicular(Vec3 dir, double angle, double radius) {
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        return side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
    }

    /** Borra los bloques de una esfera (menos los indestructibles), si el jugador puede construir ahí. */
    private static void carve(ServerLevel level, ServerPlayer p, Vec3 center) {
        BlockPos middle = BlockPos.containing(center);
        int removed = 0;
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    if (x * x + y * y + z * z > 10 || removed > 90) {
                        continue;
                    }
                    BlockPos pos = middle.offset(x, y, z);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0
                            || !p.mayBuild() || !level.mayInteract(p, pos)) {
                        continue;
                    }
                    level.destroyBlock(pos, false, p);
                    removed++;
                }
            }
        }
    }

    // ---------- Diez Sombras ----------

    private static void summon(ServerPlayer p, ShikigamiKind kind, int count) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        sound(level, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1f, 0.6f);
        for (int i = 0; i < count; i++) {
            ShikigamiEntity e = ModEntities.SHIKIGAMI.get(kind).create(level);
            if (e == null) {
                continue;
            }
            double offset = (i - (count - 1) / 2.0) * 1.3;
            Vec3 at = p.position().add(look.scale(2.2)).add(side.scale(offset));
            e.moveTo(at.x, at.y + (kind.flying() ? 1.5 : 0), at.z, p.getYRot(), 0);
            e.setOwner(p.getUUID());
            level.addFreshEntity(e);
            level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.5, at.z, 25, 0.4, 0.5, 0.4, 0.05);
            level.sendParticles(ParticleTypes.DRAGON_BREATH, at.x, at.y + 0.2, at.z, 10, 0.4, 0.2, 0.4, 0.02);
        }
    }
}
