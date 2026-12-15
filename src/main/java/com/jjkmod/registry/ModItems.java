package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.items.KamutokeItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

public final class ModItems {
    public static final Item KAMUTOKE = Registry.register(BuiltInRegistries.ITEM, JJKMod.id("kamutoke"),
            new KamutokeItem(Tiers.NETHERITE, new Item.Properties().fireResistant()
                    .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.4f))));

    private ModItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> entries.accept(KAMUTOKE));
    }
}
