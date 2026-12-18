package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.BoltEntity;
import com.jjkmod.entities.CleaveCutEntity;
import com.jjkmod.entities.CurseEntity;
import com.jjkmod.entities.CurseGrade;
import com.jjkmod.entities.ShikigamiEntity;
import com.jjkmod.entities.ShikigamiKind;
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

    public static final EntityType<CleaveCutEntity> CLEAVE_CUT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, JJKMod.id("cleave_cut"),
            EntityType.Builder.<CleaveCutEntity>of(CleaveCutEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(20).noSave().build("cleave_cut"));

    public static final EntityType<BoltEntity> BOLT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, JJKMod.id("bolt"),
            EntityType.Builder.<BoltEntity>of(BoltEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(12).updateInterval(20).noSave().build("bolt"));

    public static final Map<CurseGrade, EntityType<CurseEntity>> CURSES = new EnumMap<>(CurseGrade.class);

    public static final Map<ShikigamiKind, EntityType<ShikigamiEntity>> SHIKIGAMI = new EnumMap<>(ShikigamiKind.class);

    static {
        for (ShikigamiKind kind : ShikigamiKind.values()) {
            SHIKIGAMI.put(kind, Registry.register(BuiltInRegistries.ENTITY_TYPE, JJKMod.id(kind.id()),
                    EntityType.Builder.<ShikigamiEntity>of((type, level) -> new ShikigamiEntity(type, level, kind),
                                    MobCategory.MISC)
                            .sized(kind.width(), kind.height()).clientTrackingRange(8).build(kind.id())));
        }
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
        SHIKIGAMI.forEach((kind, type) ->
                FabricDefaultAttributeRegistry.register(type, ShikigamiEntity.createAttributes(kind)));
        CURSES.forEach((grade, type) -> {
            FabricDefaultAttributeRegistry.register(type, CurseEntity.createAttributes(grade));
            BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER,
                    type, grade.weight(), 1, grade.group());
        });
    }
}
