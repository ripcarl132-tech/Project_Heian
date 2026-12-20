package com.jjkmod;

import com.jjkmod.abilities.MenuActions;
import com.jjkmod.combat.Stats;
import com.jjkmod.networking.MenuActionPayload;
import com.jjkmod.player.PlayerDataManager;
import com.jjkmod.registry.ExtraEntities;
import com.jjkmod.registry.ModEggs;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Segundo punto de entrada del servidor (se carga después de JJKMod): acciones del menú por su propio paquete,
 * huevos de aparición, la esfera de Azul y el bono de daño físico.
 */
public class JJKModExtras implements ModInitializer {
    /** Mismo identificador que usa AbilityService, así el bono nunca se suma dos veces. */
    private static final ResourceLocation BONUS = JJKMod.id("grade_bonus");

    @Override
    public void onInitialize() {
        ExtraEntities.register();
        ModEggs.register();
        PayloadTypeRegistry.playC2S().register(MenuActionPayload.TYPE, MenuActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MenuActionPayload.TYPE, (payload, context) ->
                MenuActions.handle(context.player(), payload.action(), payload.value()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attack != null) {
                    attack.addOrUpdateTransientModifier(new AttributeModifier(BONUS,
                            Stats.physicalBonus(PlayerDataManager.get(player)), AttributeModifier.Operation.ADD_VALUE));
                }
            }
        });
    }
}
