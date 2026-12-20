package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.LapseOrbEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entidades añadidas aparte de ModEntities para no mezclarlas con otros cambios. */
public final class ExtraEntities {
    public static final EntityType<LapseOrbEntity> LAPSE_ORB = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, JJKMod.id("lapse_orb"),
            EntityType.Builder.<LapseOrbEntity>of(LapseOrbEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(1).noSave().build("lapse_orb"));

    private ExtraEntities() {
    }

    /** Llamarlo fuerza la carga de la clase y con ella el registro. */
    public static void register() {
    }
}
