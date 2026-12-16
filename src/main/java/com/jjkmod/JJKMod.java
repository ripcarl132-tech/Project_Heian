package com.jjkmod;

import com.jjkmod.abilities.AbilityService;
import com.jjkmod.data.ModAttachments;
import com.jjkmod.networking.JJKNetworking;
import com.jjkmod.player.PlayerEvents;
import com.jjkmod.progression.ProgressionEvents;
import com.jjkmod.registry.JJKCommands;
import com.jjkmod.registry.ModEntities;
import com.jjkmod.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Punto de entrada común: se ejecuta en el cliente y en el servidor dedicado. */
public class JJKMod implements ModInitializer {
    public static final String MOD_ID = "jjkmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModAttachments.register();
        PlayerEvents.register();
        JJKCommands.register();
        JJKNetworking.register();
        ModEntities.register();
        ModItems.register();
        AbilityService.register();
        ProgressionEvents.register();
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                LOGGER.info("[JJK] Servidor listo"));
        LOGGER.info("[JJK] Mod inicializado");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
