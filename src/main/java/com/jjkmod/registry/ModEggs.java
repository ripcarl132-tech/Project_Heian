package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.CurseGrade;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

/** Huevos de aparición de las maldiciones (pestaña de huevos del creativo). */
public final class ModEggs {
    private static final int[][] COLORS = {
            {0x6B3A1E, 0xE0B070}, {0x3E2A54, 0xFF7A3C}, {0x1C2248, 0xFF3C48}, {0x4E1622, 0xFFD246}, {0x0E0A1A, 0xA03CFF}};

    private ModEggs() {
    }

    private static final class CurseEgg extends SpawnEggItem {
        private final CurseGrade grade;

        CurseEgg(CurseGrade grade, int background, int highlight) {
            super(ModEntities.CURSES.get(grade), background, highlight, new Item.Properties());
            this.grade = grade;
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.literal("Huevo de " + grade.displayName());
        }
    }

    public static void register() {
        List<Item> eggs = new ArrayList<>();
        for (CurseGrade grade : CurseGrade.values()) {
            int[] c = COLORS[grade.ordinal()];
            eggs.add(Registry.register(BuiltInRegistries.ITEM, JJKMod.id(grade.id() + "_spawn_egg"),
                    new CurseEgg(grade, c[0], c[1])));
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> eggs.forEach(entries::accept));
    }
}
