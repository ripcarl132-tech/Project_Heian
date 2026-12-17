package com.jjkmod.entities;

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

/** Rayo violeta de Kamutoke: cae del cielo y daña en área al tercer tick. */
public class BoltEntity extends Entity {
    public static final int LIFETIME = 12;
    private ServerPlayer owner;
    private float damage;

    public BoltEntity(EntityType<? extends BoltEntity> type, Level level) {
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
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (tickCount == 1) {
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4f, 1.3f);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 3f, 0.8f);
        }
        if (tickCount == 3 && owner != null) {
            server.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + 0.3, getZ(), 70, 1.8, 0.4, 1.8, 0.08);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 50, 1.5, 1.5, 1.5, 0.5);
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 3, 1.2, 0.2, 1.2, 0);
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(3.5, 4, 3.5), e -> e != owner && e.isAlive())) {
                target.hurt(owner.damageSources().playerAttack(owner), damage);
                target.push(0, 0.6, 0);
            }
        }
        if (tickCount > LIFETIME) {
            discard();
        }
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
