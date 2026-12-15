package com.jjkmod.entities;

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
import net.minecraft.world.phys.Vec3;

/** Corte de Desmantelar. Se mueve igual en cliente y servidor; el daño solo lo calcula el servidor. */
public class SlashEntity extends Entity {
    public static final int LIFETIME = 12;
    private ServerPlayer owner;
    private float damage;

    public SlashEntity(EntityType<? extends SlashEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setup(ServerPlayer caster, float amount) {
        owner = caster;
        damage = amount;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        if (level() instanceof ServerLevel server) {
            BlockPos pos = BlockPos.containing(to);
            if (owner == null || tickCount > LIFETIME || !server.isLoaded(pos)
                    || server.getBlockState(pos).blocksMotion()) {
                discard();
                return;
            }
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.8),
                    e -> e != owner && e.isAlive())) {
                if (target.hurt(owner.damageSources().playerAttack(owner), damage)) {
                    impact(server, target);
                    discard();
                    return;
                }
            }
        }
        setPos(to);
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
