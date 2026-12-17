package com.jjkmod.abilities;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Marca el daño que viene de técnicas de ritual, para que el bloqueo pueda anularlo. */
public final class TechniqueDamage {
    private static int depth;

    private TechniqueDamage() {
    }

    public static boolean active() {
        return depth > 0;
    }

    public static boolean hurt(LivingEntity target, DamageSource source, float amount) {
        depth++;
        try {
            return target.hurt(source, amount);
        } finally {
            depth--;
        }
    }
}
