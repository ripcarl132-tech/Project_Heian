package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.SlashEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<SlashEntity> SLASH = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, JJKMod.id("slash"),
            EntityType.Builder.<SlashEntity>of(SlashEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSave()
                    .build("slash"));

    private ModEntities() {
    }

    public static void register() {
    }
}
