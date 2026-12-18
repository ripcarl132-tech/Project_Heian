package com.jjkmod.abilities;

import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.networking.ActionPayload;
import com.jjkmod.networking.SyncPayload;
import com.jjkmod.player.PlayerDataManager;
import com.jjkmod.progression.ProgressionEvents;
import com.jjkmod.ritual.Ritual;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.jjkmod.JJKMod;

/** Valida y ejecuta habilidades, regenera energía y sincroniza con el cliente. */
public final class AbilityService {
    private static final Map<UUID, int[]> READY_AT = new HashMap<>();
    private static final ResourceLocation BONUS = JJKMod.id("grade_bonus");

    private AbilityService() {
    }

    public static void register() {
        Techniques.register();
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            READY_AT.clear();
            VioletStorm.clear();
            Techniques.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            VioletStorm.tick(server);
            Techniques.tick(server);
            if (server.getTickCount() % 10 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                PlayerData data = PlayerDataManager.update(player,
                        d -> d.withEnergy(Math.min(Stats.maxEnergy(d), d.energy() + 2.5f)));
                bonus(player.getAttribute(Attributes.MAX_HEALTH), Stats.extraHealth(data));
                bonus(player.getAttribute(Attributes.ARMOR), Stats.extraDefense(data));
                sync(player);
            }
        });
    }

    private static void bonus(AttributeInstance attribute, double value) {
        if (attribute != null) {
            attribute.addOrUpdateTransientModifier(
                    new AttributeModifier(BONUS, value, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static int[] readyAt(ServerPlayer player) {
        return READY_AT.computeIfAbsent(player.getUUID(), id -> new int[4]);
    }

    public static void handle(ServerPlayer player, ActionPayload action) {
        if (action.action() == ActionPayload.PROMOTE) {
            ProgressionEvents.tryPromote(player);
            return;
        }
        if (action.action() == ActionPayload.RELEASE) {
            Fuga.release(player, action.value());
            return;
        }
        PlayerData data = PlayerDataManager.get(player);
        Ritual ritual = Ritual.byId(data.ritual());
        int value = action.value();
        if (ritual == null || value < 0 || value >= 4 || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (action.action() == ActionPayload.EQUIP) {
            if (data.grade().ordinal() >= ritual.abilities().get(value).grade().ordinal()) {
                PlayerDataManager.update(player, d -> d.withCycledSlot(value));
                sync(player);
            }
        } else if (action.action() == ActionPayload.USE_SLOT && value < data.slots().size()) {
            use(player, data, ritual, data.slots().get(value));
            Fuga.bindKey(player, value);
        }
    }

    private static void use(ServerPlayer player, PlayerData data, Ritual ritual, int index) {
        if (index < 0 || index >= 4) {
            return;
        }
        Ritual.Ability ability = ritual.abilities().get(index);
        int now = player.server.getTickCount();
        if (data.grade().ordinal() < ability.grade().ordinal() || readyAt(player)[index] > now) {
            return;
        }
        if (data.energy() < ability.cost()) {
            player.displayClientMessage(Component.literal("Energía maldita insuficiente"), true);
            return;
        }
        PlayerDataManager.update(player, d -> d.withEnergy(d.energy() - ability.cost()));
        readyAt(player)[index] = now + ability.cooldown() * 20;
        Techniques.cast(player, ritual, index, Stats.techniqueMultiplier(data));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        List<Integer> remaining = new ArrayList<>();
        for (int at : readyAt(player)) {
            remaining.add(Math.max(0, at - player.server.getTickCount()));
        }
        ServerPlayNetworking.send(player, new SyncPayload(PlayerDataManager.get(player), remaining));
    }
}
