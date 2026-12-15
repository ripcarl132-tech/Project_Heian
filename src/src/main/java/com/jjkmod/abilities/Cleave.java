package com.jjkmod.abilities;

import com.jjkmod.entities.SlashEntity;
import com.jjkmod.registry.ModEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Cleave: solo corta seres vivos; el daño crece con la vida del objetivo y no rompe bloques. */
final class Cleave {
    private Cleave() {
    }

    static void cast(ServerPlayer player, float damage) {
        SlashEntity slash = new SlashEntity(ModEntities.SLASH, player.serverLevel());
        slash.setup(player, damage, SlashEntity.Mode.CLEAVE, 0f);
        Vec3 start = player.getEyePosition().add(0, -0.3, 0);
        slash.moveTo(start.x, start.y, start.z, player.getYRot(), player.getXRot());
        slash.setDeltaMovement(player.getLookAngle().scale(1.5));
        player.serverLevel().addFreshEntity(slash);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.5f, 0.6f);
    }
}
