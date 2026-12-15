package com.jjkmod.data;

import com.jjkmod.JJKMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {
    public static final AttachmentType<PlayerData> PLAYER_DATA = AttachmentRegistry.create(
            JJKMod.id("player_data"),
            builder -> builder
                    .persistent(PlayerData.CODEC)
                    .copyOnDeath()
                    .initializer(PlayerData::createDefault));

    private ModAttachments() {
    }

    /** Llamarlo fuerza la carga de la clase y, con ella, el registro. */
    public static void register() {
    }
}
