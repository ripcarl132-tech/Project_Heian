package com.jjkmod.progression;

import com.jjkmod.abilities.AbilityService;
import com.jjkmod.data.PlayerData;
import com.jjkmod.entities.CurseEntity;
import com.jjkmod.player.PlayerDataManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;

/** Experiencia por derrotas y ascensos de grado (solo servidor). */
public final class ProgressionEvents {
    private ProgressionEvents() {
    }

    public static void register() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
            if (!(entity instanceof ServerPlayer player)) {
                return;
            }
            boolean hostile = killed instanceof Enemy;
            boolean curse = killed instanceof CurseEntity;
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType()).toString();
            PlayerDataManager.update(player, d -> {
                PlayerData n = curse ? d.withKills(d.cursesDefeated() + 1) : d;
                return Progression.addTrialKill(n, id);
            });
            if (hostile) {
                giveXp(player, killed instanceof CurseEntity c ? c.grade().xp()
                        : Math.max(2, (int) (killed.getMaxHealth() / 2)));
            } else {
                AbilityService.sync(player);
            }
        });
    }

    public static void giveXp(ServerPlayer player, int amount) {
        int before = PlayerDataManager.get(player).level();
        PlayerData after = PlayerDataManager.update(player, d -> Progression.addXp(d, amount));
        if (after.level() > before) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
            player.displayClientMessage(Component.literal("Nivel " + after.level() + " (+"
                    + PlayerData.POINTS_PER_LEVEL * (after.level() - before) + " puntos)"), true);
            if (after.level() >= Progression.maxLevel(after.grade())) {
                player.sendSystemMessage(Component.literal(
                        "Alcanzaste el nivel máximo de tu grado. Revisa la pestaña Progreso."));
            }
        }
        AbilityService.sync(player);
    }

    public static void tryPromote(ServerPlayer player) {
        PlayerData data = PlayerDataManager.get(player);
        if (!Progression.canPromote(data)) {
            player.displayClientMessage(Component.literal("Aún no cumples los requisitos de ascenso"), true);
            return;
        }
        PlayerData promoted = PlayerDataManager.update(player, Progression::promote);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(), player.getY() + 1, player.getZ(), 40, 0.5, 0.8, 0.5, 0.3);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.5f);
        player.sendSystemMessage(Component.literal("¡Ascendiste a " + promoted.grade().displayName() + "!"));
        AbilityService.sync(player);
    }

}
