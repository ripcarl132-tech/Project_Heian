package com.jjkmod.registry;

import com.jjkmod.JJKMod;
import com.jjkmod.abilities.WeaponAbilities;
import com.jjkmod.items.CursedWeaponItem;
import com.jjkmod.items.KamutokeItem;
import com.jjkmod.items.SoulKatanaItem;
import com.jjkmod.items.ToolGrade;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

public final class ModItems {
    public static final Item KAMUTOKE = register("kamutoke",
            new KamutokeItem(Tiers.NETHERITE, props(ToolGrade.SPECIAL, -2.4f)));

    public static final Item CELESTIAL_HALBERD = register("alabarda_celestial_invertida",
            new CursedWeaponItem(Tiers.NETHERITE, props(ToolGrade.SPECIAL, -2.8f), ToolGrade.SPECIAL, 700,
                    WeaponAbilities::nullify,
                    "Clic derecho: Anulación durante 8 s (25 EM)",
                    "Anula las técnicas de ritual dirigidas a ti",
                    "Recarga: 35 s"));

    public static final Item SOUL_KATANA = register("katana_divide_almas",
            new SoulKatanaItem(Tiers.NETHERITE, props(ToolGrade.SPECIAL, -2.0f)));

    public static final Item RED_KATANA = register("katana_roja",
            new CursedWeaponItem(Tiers.NETHERITE, props(ToolGrade.SPECIAL, -1.8f), ToolGrade.SPECIAL, 160,
                    WeaponAbilities::crimsonDash,
                    "Clic derecho: embestida carmesí que hiere todo a su paso (30 EM)",
                    "Recarga: 8 s"));

    private ModItems() {
    }

    private static Item.Properties props(ToolGrade grade, float attackSpeed) {
        return new Item.Properties().fireResistant()
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, grade.attackBonus(), attackSpeed));
    }

    private static Item register(String id, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, JJKMod.id(id), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(KAMUTOKE);
            entries.accept(CELESTIAL_HALBERD);
            entries.accept(SOUL_KATANA);
            entries.accept(RED_KATANA);
        });
    }
}
