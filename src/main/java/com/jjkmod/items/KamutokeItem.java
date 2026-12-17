package com.jjkmod.items;

import com.jjkmod.abilities.VioletStorm;
import net.minecraft.world.item.Tier;

/** Kamutoke: clic derecho para invocar una tormenta de rayos violeta. */
public class KamutokeItem extends CursedWeaponItem {
    public KamutokeItem(Tier tier, Properties properties) {
        super(tier, properties, ToolGrade.SPECIAL, 160, VioletStorm::cast,
                "Clic derecho: tormenta de rayos violeta (40 EM)", "Recarga: 8 s");
    }
}
