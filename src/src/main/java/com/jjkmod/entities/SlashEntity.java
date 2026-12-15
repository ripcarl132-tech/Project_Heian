package com.jjkmod.entities;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Corte de Desmantelar o de Cleave. Se mueve igual en cliente y servidor; el daño y la
 * destrucción de bloques solo los calcula el servidor.
 * <ul>
 *   <li>DISMANTLE: daña a cualquier entidad y destruye bloques blandos (árboles, tierra, piedra...).</li>
 *   <li>CLEAVE: solo daña a seres vivos (con energía maldita), ignora la armadura y hace más daño
 *       cuanta más vida tenga el objetivo. No rompe bloques ni daña objetos.</li>
 * </ul>
 */
public class SlashEntity extends Entity {
    public static final int LIFETIME = 12;

    /** Bloques máximos que un solo corte de Desmantelar puede atravesar. */
    private static final int MAX_BLOCKS = 6;
    /** Cleave: porcentaje de la vida máxima del objetivo que se suma al daño, con tope. */
    private static final float CLEAVE_HEALTH_RATIO = 0.12f;
    private static final float CLEAVE_BONUS_CAP = 20f;

    public enum Mode {
        DISMANTLE,
        CLEAVE
    }

    private ServerPlayer owner;
    private float damage;
    private Mode mode = Mode.DISMANTLE;
    private float hardnessLimit;
    private int blocksLeft = MAX_BLOCKS;

    public SlashEntity(EntityType<? extends SlashEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * @param hardnessLimit dureza máxima de bloque que Desmantelar puede romper
     *                      (madera 2.0, piedra 1.5, menas 3.0, obsidiana 50). Ignorado por Cleave.
     */
    public void setup(ServerPlayer caster, float amount, Mode type, float hardnessLimit) {
        this.owner = caster;
        this.damage = amount;
        this.mode = type;
        this.hardnessLimit = hardnessLimit;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        if (level() instanceof ServerLevel server) {
            if (owner == null || tickCount > LIFETIME || !pathClear(server, from, to)) {
                discard();
                return;
            }
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.8),
                    this::canHit)) {
                if (target.hurt(damageSourceFor(target), damageFor(target))) {
                    impact(server, target);
                    discard();
                    return;
                }
            }
        }
        setPos(to);
    }

    /** Cleave solo afecta a seres vivos: los soportes de armadura cuentan como objetos. */
    private boolean canHit(LivingEntity e) {
        if (e == owner || !e.isAlive() || e.isSpectator()) {
            return false;
        }
        return mode == Mode.DISMANTLE || !(e instanceof ArmorStand);
    }

    private DamageSource damageSourceFor(LivingEntity target) {
        return mode == Mode.CLEAVE
                ? owner.damageSources().indirectMagic(this, owner) // la magia ignora la armadura
                : owner.damageSources().playerAttack(owner);
    }

    private float damageFor(LivingEntity target) {
        if (mode == Mode.CLEAVE) {
            return damage + Math.min(target.getMaxHealth() * CLEAVE_HEALTH_RATIO, CLEAVE_BONUS_CAP);
        }
        return damage;
    }

    /**
     * Recorre el tramo de este tick en pasos de medio bloque (a 1.5 bloques/tick un corte
     * se saltaría paredes finas). Devuelve false si el corte debe terminar.
     */
    private boolean pathClear(ServerLevel server, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int samples = Math.max(1, (int) Math.ceil(step.length() / 0.5));
        BlockPos last = null;
        for (int i = 1; i <= samples; i++) {
            BlockPos pos = BlockPos.containing(from.add(step.scale((double) i / samples)));
            if (pos.equals(last)) {
                continue;
            }
            last = pos;
            if (!server.isLoaded(pos)) {
                return false;
            }
            BlockState state = server.getBlockState(pos);
            if (!state.blocksMotion()) {
                continue;
            }
            if (mode != Mode.DISMANTLE || !tryCut(server, pos, state)) {
                return false;
            }
        }
        return true;
    }

    /** Intenta romper un bloque respetando dureza, protecciones y permisos del jugador. */
    private boolean tryCut(ServerLevel server, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(server, pos);
        if (blocksLeft <= 0
                || hardness < 0 || hardness > hardnessLimit      // irrompibles y demasiado duros
                || server.getBlockEntity(pos) != null            // cofres, hornos, etc.
                || !owner.mayBuild()
                || !server.mayInteract(owner, pos)               // protección de spawn / borde del mundo
                || !PlayerBlockBreakEvents.BEFORE.invoker()
                        .beforeBlockBreak(server, owner, pos, state, null)) { // mods de protección
            return false;
        }
        if (!server.destroyBlock(pos, true, owner)) {
            return false;
        }
        blocksLeft--;
        server.sendParticles(ParticleTypes.SWEEP_ATTACK,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        return true;
    }

    private void impact(ServerLevel level, LivingEntity target) {
        double x = target.getX(), y = target.getY(0.5), z = target.getZ();
        level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 5, 0.5, 0.5, 0.5, 0);
        level.sendParticles(ParticleTypes.CRIT, x, y, z, 30, 0.2, 0.3, 0.2, 0.6);
        if (mode == Mode.CLEAVE) {
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x, y, z, 12, 0.3, 0.4, 0.3, 0.1);
        }
        level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.4f, 0.5f);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
