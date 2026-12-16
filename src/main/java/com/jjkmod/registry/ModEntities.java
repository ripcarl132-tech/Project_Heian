package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.BoltEntity;
import com.jjkmod.entities.CurseEntity;
import com.jjkmod.entities.CurseGrade;
import com.jjkmod.entities.SlashEntity;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
    public static final EntityType<SlashEntity> SLASH = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, JJKMod.id("slash"),
            EntityType.Builder.<SlashEntity>of(SlashEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(20).noSave().build("slash"));

    public static final EntityType<BoltEntity> BOLT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, JJKMod.id("bolt"),
            EntityType.Builder.<BoltEntity>of(BoltEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(12).updateInterval(20).noSave().build("bolt"));

    public static final Map<CurseGrade, EntityType<CurseEntity>> CURSES = new EnumMap<>(CurseGrade.class);

    static {
        for (CurseGrade grade : CurseGrade.values()) {
            CURSES.put(grade, Registry.register(BuiltInRegistries.ENTITY_TYPE, JJKMod.id(grade.id()),
                    FabricEntityType.Builder.<CurseEntity>createMob(
                                    (type, level) -> new CurseEntity(type, level, grade), MobCategory.MONSTER,
                                    mob -> mob.spawnRestriction(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CurseEntity::checkSpawn))
                            .sized(grade.width(), grade.height()).clientTrackingRange(8).build(grade.id())));
        }
    }

    private ModEntities() {
    }

    public static void register() {
        CURSES.forEach((grade, type) -> {
            FabricDefaultAttributeRegistry.register(type, CurseEntity.createAttributes(grade));
            BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER,
                    type, grade.weight(), 1, grade.group());
        });
    }
}
