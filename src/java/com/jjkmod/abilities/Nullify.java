package com.jjkmod.abilities;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Bloqueo: mientras está activo, las técnicas de ritual dirigidas al jugador no le hacen nada. */
public final class Nullify {
    private static final Map<UUID, Integer> UNTIL = new HashMap<>();

    private Nullify() {
    }

    public static void activate(ServerPlayer player, int ticks) {
        UNTIL.put(player.getUUID(), player.server.getTickCount() + ticks);
    }

    public static boolean isActive(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        Integer until = UNTIL.get(player.getUUID());
        return until != null && player.server.getTickCount() < until;
    }

    /** Si el objetivo está protegido, muestra el efecto y devuelve true. */
    public static boolean blocks(LivingEntity entity) {
        if (!isActive(entity)) {
            return false;
        }
        feedback(entity);
        return true;
    }

    static void feedback(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel level && entity.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY(1), entity.getZ(), 12, 0.5, 0.7, 0.5, 0.05);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS, 1f, 1.4f);
        }
    }

    public static void clear() {
        UNTIL.clear();
    }
}
