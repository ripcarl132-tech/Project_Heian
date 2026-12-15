package com.jjkmod.networking;

import com.jjkmod.JJKMod;
import com.jjkmod.data.PlayerData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor a cliente: datos actuales para abrir el menú. */
public record OpenMenuPayload(PlayerData data) implements CustomPacketPayload {
    public static final Type<OpenMenuPayload> TYPE = new Type<>(JJKMod.id("open_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenuPayload> CODEC =
            ByteBufCodecs.fromCodecWithRegistries(PlayerData.CODEC)
                    .map(OpenMenuPayload::new, OpenMenuPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
