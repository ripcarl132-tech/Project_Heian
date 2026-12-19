package com.jjkmod.jujutsu;

import com.jjkmod.abilities.AbilityService;
import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.player.PlayerDataManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Aprender y usar técnicas de jujutsu (solo servidor). */
public final class Jujutsu {
    private static final Map<UUID, int[]> READY_AT = new HashMap<>();

    static {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> READY_AT.clear());
    }

    private Jujutsu() {
    }

    public static void learn(ServerPlayer p, int index) {
        JujutsuTechnique[] all = JujutsuTechnique.values();
        if (index < 0 || index >= all.length) {
            return;
        }
        JujutsuTechnique t = all[index];
        PlayerData d = PlayerDataManager.get(p);
        if (d.unlockedAbilities().contains(t.key())) {
            return;
        }
        if (d.grade().ordinal() < t.minGrade().ordinal()) {
            p.displayClientMessage(Component.literal("Necesitas " + t.minGrade().displayName()), true);
            return;
        }
        PlayerDataManager.update(p, x -> x.withLearned(t.key()));
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1f, 1.2f);
        p.sendSystemMessage(Component.literal("Has aprendido: " + t.displayName()));
        AbilityService.sync(p);
    }

    public static void cast(ServerPlayer p, int index) {
        JujutsuTechnique[] all = JujutsuTechnique.values();
        if (index < 0 || index >= all.length || !p.isAlive()) {
            return;
        }
        JujutsuTechnique t = all[index];
        PlayerData d = PlayerDataManager.get(p);
        if (!d.unlockedAbilities().contains(t.key())) {
            p.displayClientMessage(Component.literal("Aún no has aprendido " + t.displayName()), true);
            return;
        }
        int now = p.server.getTickCount();
        int[] ready = READY_AT.computeIfAbsent(p.getUUID(), id -> new int[all.length]);
        if (ready[index] > now) {
            return;
        }
        if (d.energy() < t.cost()) {
            p.displayClientMessage(Component.literal("Energía maldita insuficiente"), true);
            return;
        }
        PlayerDataManager.update(p, x -> x.withEnergy(x.energy() - t.cost()));
        ready[index] = now + t.cooldown() * 20;
        apply(p, t, Stats.techniqueMultiplier(d));
        AbilityService.sync(p);
    }

    private static void apply(ServerPlayer p, JujutsuTechnique t, float mult) {
        ServerLevel level = p.serverLevel();
        if (t == JujutsuTechnique.REVERSE) {
            p.heal(6f * mult);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY(1), p.getZ(), 24, 0.5, 0.8, 0.5, 0.02);
            level.sendParticles(ParticleTypes.HEART, p.getX(), p.getY(1.6), p.getZ(), 5, 0.4, 0.3, 0.4, 0);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.2f, 1.5f);
        }
    }
}
