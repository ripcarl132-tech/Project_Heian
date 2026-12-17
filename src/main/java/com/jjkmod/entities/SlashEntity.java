package com.jjkmod.entities;

import com.jjkmod.abilities.TechniqueDamage;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Corte de Desmantelar. Se mueve igual en cliente y servidor; el daño solo lo calcula el servidor. */
public class SlashEntity extends Entity {
    public static final int LIFETIME = 14;
    private static final float MAX_HARDNESS = 5f;
    private ServerPlayer owner;
    private float damage;
    private float power;

    public SlashEntity(EntityType<? extends SlashEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setup(ServerPlayer caster, float amount) {
        owner = caster;
        damage = amount;
        power = amount * 3;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        if (level() instanceof ServerLevel server) {
            BlockPos pos = BlockPos.containing(to);
            if (owner == null || tickCount > LIFETIME || !server.isLoaded(pos) || !cut(server, to)) {
                discard();
                return;
            }
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().expandTowards(getDeltaMovement()).inflate(2.0),
                    e -> e != owner && e.isAlive())) {
                if (TechniqueDamage.hurt(target, owner.damageSources().playerAttack(owner), damage)) {
                    impact(server, target);
                    discard();
                    return;
                }
            }
        }
        setPos(to);
    }

    /** Corta los bloques de la trayectoria. Devuelve false si el corte debe detenerse. */
    private boolean cut(ServerLevel level, Vec3 center) {
        Vec3 dir = getDeltaMovement().normalize();
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        BlockPos middle = BlockPos.containing(center);
        Set<BlockPos> targets = new LinkedHashSet<>();
        targets.add(middle);
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                if (Math.abs(a) + Math.abs(b) <= 2) {
                    targets.add(BlockPos.containing(center.add(side.scale(a)).add(up.scale(b))));
                }
            }
        }
        for (BlockPos pos : targets) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            float hardness = state.getDestroySpeed(level, pos);
            boolean breakable = hardness >= 0 && hardness <= MAX_HARDNESS
                    && level.getBlockEntity(pos) == null
                    && owner.mayBuild() && level.mayInteract(owner, pos);
            if (!breakable) {
                if (pos.equals(middle) && state.blocksMotion()) {
                    return false;
                }
                continue;
            }
            float cost = Math.max(0.5f, hardness);
            if (power < cost) {
                return false;
            }
            power -= cost;
            level.destroyBlock(pos, true, owner);
        }
        return true;
    }

    private void impact(ServerLevel level, LivingEntity target) {
        double x = target.getX(), y = target.getY(0.5), z = target.getZ();
        level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 5, 0.5, 0.5, 0.5, 0);
        level.sendParticles(ParticleTypes.CRIT, x, y, z, 30, 0.2, 0.3, 0.2, 0.6);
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
