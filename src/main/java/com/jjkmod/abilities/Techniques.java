package com.jjkmod.abilities;

import com.jjkmod.combat.Stats;
import com.jjkmod.entities.CurseEntity;
import com.jjkmod.entities.CutEntity;
import com.jjkmod.entities.ShikigamiEntity;
import com.jjkmod.entities.ShikigamiKind;
import com.jjkmod.player.PlayerDataManager;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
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
        FUGA.clear();
        LapseBlueCharge.clear();
        Nullify.clear();
    }

    public static void cast(ServerPlayer p, Ritual ritual, int index, float mult) {
        switch (ritual) {
            case SANTUARIO -> {
                switch (index) {
                    case 0 -> Dismantle.cast(p, 6 * mult);
                    case 1 -> cleave(p, mult);
                    case 2 -> startFuga(p);
                    default -> domain(p, mult);
                }
            }
            case INFINITO -> {
                switch (index) {
                    case 0 -> infinity(p);
                    case 1 -> LapseBlueCharge.start(p);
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

    static boolean hurt(ServerPlayer owner, LivingEntity target, float damage) {
        return TechniqueDamage.hurt(target, owner.damageSources().playerAttack(owner), damage);
    }

    /** Añade un efecto que se ejecuta cada tick hasta que devuelve false. */
    static void schedule(java.util.function.BooleanSupplier task) {
        TASKS.add(task::getAsBoolean);
    }

    // ---------- Santuario ----------

    /** Energía maldita aproximada de un ser; sirve para calcular el daño de Cleave. */
    private static float energyOf(LivingEntity e) {
        if (e instanceof ServerPlayer sp) {
            return PlayerDataManager.get(sp).energy();
        }
        if (e instanceof CurseEntity curse) {
            return switch (curse.grade()) {
                case WEAK -> 15f;
                case GRADE_3 -> 30f;
                case GRADE_2 -> 70f;
                case GRADE_1 -> 150f;
                case SPECIAL -> 400f;
            };
        }
        if (e instanceof ShikigamiEntity) {
            return 40f;
        }
        return e.getMaxHealth() * 0.5f;
    }

    /** Cleave: torbellino de cortes alrededor de la víctima. Más daño cuanta más energía tenga. */
    private static void cleave(ServerPlayer p, float mult) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        p.swing(InteractionHand.MAIN_HAND, true);
        LivingEntity victim = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : near(level, p, eye.add(look.scale(2.5)), 3.5)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= 5.5 && to.normalize().dot(look) >= 0.5 && to.length() < best) {
                best = to.length();
                victim = e;
            }
        }
        final LivingEntity target = victim;
        final Vec3 fixed = eye.add(look.scale(3));
        final float total = 12 * mult + (target != null ? energyOf(target) * 0.2f : 0f);
        sound(level, eye, SoundEvents.PLAYER_ATTACK_STRONG, 1.6f, 0.6f);
        TASKS.add(new Task() {
            int age;

            @Override
            public boolean tick() {
                if (age++ >= 12 || !p.isAlive() || p.hasDisconnected()) {
                    return false;
                }
                Vec3 c = target != null && target.isAlive() ? target.getBoundingBox().getCenter() : fixed;
                spawnCuts(level, c, 2);
                if (age % 2 == 0) {
                    level.sendParticles(RED, c.x, c.y, c.z, 14, 1.0, 0.7, 1.0, 0);
                }
                if (age % 2 == 0) {
                    sound(level, c, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.6f + level.random.nextFloat() * 0.6f);
                    for (LivingEntity e : near(level, p, c, 2.6)) {
                        e.invulnerableTime = 0;
                        hurt(p, e, (e == target ? total : total * 0.5f) / 6f);
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.5), e.getZ(), 1, 0.3, 0.3, 0.3, 0);
                    }
                }
                return true;
            }
        });
    }

    /** Líneas de corte (negras con borde blanco) alrededor de un punto. */
    private static void spawnCuts(ServerLevel level, Vec3 c, int count) {
        for (int i = 0; i < count; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double r = 0.5 + level.random.nextDouble() * 0.9;
            CutEntity cut = new CutEntity(ModEntities.CUT, level);
            cut.moveTo(c.x + Math.cos(a) * r, c.y + (level.random.nextDouble() - 0.5) * 1.6, c.z + Math.sin(a) * r,
                    (float) Math.toDegrees(a) + 90f + (level.random.nextFloat() - 0.5f) * 50f, 0f);
            level.addFreshEntity(cut);
        }
    }

    // ---------- Fuga (se carga mientras se mantiene la tecla) ----------

    private static final Map<UUID, Integer> FUGA = new HashMap<>();

    private static void startFuga(ServerPlayer p) {
        if (FUGA.containsKey(p.getUUID())) {
            return;
        }
        ServerLevel level = p.serverLevel();
        FUGA.put(p.getUUID(), p.server.getTickCount());
        sound(level, p.position(), SoundEvents.BLAZE_AMBIENT, 1.4f, 0.6f);
        TASKS.add(() -> {
            Integer start = FUGA.get(p.getUUID());
            if (start == null || !p.isAlive() || p.hasDisconnected()) {
                FUGA.remove(p.getUUID());
                return false;
            }
            int ticks = p.server.getTickCount() - start;
            if (ticks > 240) {
                FUGA.remove(p.getUUID());
                return false;
            }
            float charge = Math.min(1f, ticks / 60f);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 2, false, false, false));
            drawFireBow(level, p, charge);
            int bars = (int) (charge * 10);
            p.displayClientMessage(Component.literal("Fuga [" + "#".repeat(bars) + "-".repeat(10 - bars) + "]"), true);
            if (ticks == 20 || ticks == 40 || ticks == 60) {
                sound(level, p.position(), SoundEvents.FIRECHARGE_USE, 1f, 0.6f + ticks / 100f);
            }
            return true;
        });
    }

    /** Arco, cuerda y flecha hechos de fuego delante del jugador; la cuerda se tensa con la carga. */
    private static void drawFireBow(ServerLevel level, ServerPlayer p, float charge) {
        Vec3 look = p.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look).normalize();
        Vec3 center = p.getEyePosition().add(look.scale(1.6)).add(0, -0.25, 0);
        Vec3 nock = center.subtract(look.scale(0.15 + 0.75 * charge));
        Vec3 top = center.add(up);
        Vec3 bottom = center.subtract(up);
        for (int i = -8; i <= 8; i++) {
            double t = i / 8.0;
            Vec3 pt = center.add(up.scale(t)).add(look.scale((1 - t * t) * 0.3));
            level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i <= 8; i++) {
            double s = i / 8.0;
            Vec3 a = top.lerp(nock, s);
            Vec3 b = bottom.lerp(nock, s);
            level.sendParticles(ParticleTypes.SMALL_FLAME, a.x, a.y, a.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.SMALL_FLAME, b.x, b.y, b.z, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i <= 10; i++) {
            Vec3 pt = nock.add(look.scale(i / 10.0 * (0.95 + 0.75 * charge)));
            level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0.02, 0.02, 0.02, 0);
        }
        level.sendParticles(ParticleTypes.FLAME, nock.x, nock.y, nock.z, 2 + (int) (6 * charge), 0.12, 0.12, 0.12, 0.02);
        if (charge >= 1f) {
            level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 1, 0.3, 0.3, 0.3, 0);
        }
    }

    /** Se llama al soltar la tecla: lanza la flecha con la fuerza acumulada. */
    public static void release(ServerPlayer p) {
        if (LapseBlueCharge.release(p)) {
            return;
        }
        Integer start = FUGA.remove(p.getUUID());
        if (start == null) {
            return;
        }
        float charge = Math.min(1f, (p.server.getTickCount() - start) / 60f);
        fireArrow(p, charge, Stats.techniqueMultiplier(PlayerDataManager.get(p)));
    }

    private static void fireArrow(ServerPlayer p, float charge, float mult) {
        ServerLevel level = p.serverLevel();
        final Vec3 dir = p.getLookAngle();
        final Vec3 first = p.getEyePosition().add(dir.scale(1.0));
        final double range = 24 + 56 * charge;
        final float damage = 10 * mult * (1 + 2 * charge);
        final double radius = 2 + 4 * charge;
        p.swing(InteractionHand.MAIN_HAND, true);
        sound(level, first, SoundEvents.BLAZE_SHOOT, 1.8f, 0.5f);
        sound(level, first, SoundEvents.FIRECHARGE_USE, 1.5f, 0.5f);
        TASKS.add(new Task() {
            Vec3 pos = first;
            double traveled;

            @Override
            public boolean tick() {
                for (int step = 0; step < 3; step++) {
                    pos = pos.add(dir);
                    traveled += 1;
                    BlockPos bp = BlockPos.containing(pos);
                    if (!level.isLoaded(bp) || p.hasDisconnected()) {
                        return false;
                    }
                    level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 3 + (int) (8 * charge),
                            0.1 + 0.2 * charge, 0.1 + 0.2 * charge, 0.1 + 0.2 * charge, 0.02);
                    level.sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0);
                    level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.01);
                    boolean hitBlock = level.getBlockState(bp).blocksMotion();
                    boolean hitEntity = !near(level, p, pos, 0.9 + charge * 0.6).isEmpty();
                    if (hitBlock || hitEntity || traveled >= range) {
                        explodeFuga(level, p, pos, charge, damage, radius);
                        return false;
                    }
                }
                return true;
            }
        });
    }

    private static void explodeFuga(ServerLevel level, ServerPlayer p, Vec3 at, float charge, float damage, double radius) {
        sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2f, 0.6f);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2 + (int) (charge * 5), radius * 0.4, radius * 0.3, radius * 0.4, 0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 60 + (int) (charge * 120), radius * 0.5, radius * 0.4, radius * 0.5, 0.08);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 20, radius * 0.4, radius * 0.3, radius * 0.4, 0);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        for (LivingEntity e : near(level, p, at, radius)) {
            double d = e.position().distanceTo(at);
            if (hurt(p, e, d < radius * 0.5 ? damage : damage * 0.6f)) {
                e.setRemainingFireTicks(100 + (int) (200 * charge));
            }
        }
        int fires = 2 + (int) (charge * 8);
        for (int i = 0; i < fires; i++) {
            BlockPos fp = BlockPos.containing(at).offset(level.random.nextInt((int) radius * 2 + 1) - (int) radius,
                    level.random.nextInt(3) - 1, level.random.nextInt((int) radius * 2 + 1) - (int) radius);
            if (level.isLoaded(fp) && level.getBlockState(fp).isAir() && p.mayBuild() && level.mayInteract(p, fp)
                    && Blocks.FIRE.defaultBlockState().canSurvive(level, fp)) {
                level.setBlockAndUpdate(fp, Blocks.FIRE.defaultBlockState());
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
