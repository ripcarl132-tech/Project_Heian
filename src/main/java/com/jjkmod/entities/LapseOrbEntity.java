package com.jjkmod.entities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Esfera azul de Azul. Solo es visual: el servidor la mueve y le cambia el tamaño. */
public class LapseOrbEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(LapseOrbEntity.class, EntityDataSerializers.FLOAT);

    public LapseOrbEntity(EntityType<? extends LapseOrbEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Radio visual en bloques. */
    public float orbSize() {
        return entityData.get(SIZE);
    }

    public void setOrbSize(float size) {
        entityData.set(SIZE, size);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 0.3f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
