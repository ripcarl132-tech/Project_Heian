package com.jjkmod.entities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** La esfera brillante de Lapse blue (solo visual: la atracción y el daño los aplica la técnica). */
public class LapseBlueEntity extends Entity {
    /** Ticks que dura la esfera (60 = 3 segundos). */
    public static final int LIFETIME = 60;

    public LapseBlueEntity(EntityType<? extends LapseBlueEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > LIFETIME) {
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
