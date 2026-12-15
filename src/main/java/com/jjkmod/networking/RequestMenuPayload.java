package com.jjkmod.networking;

import com.jjkmod.JJKMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente a servidor: el jugador pulsó la tecla del menú. */
public record RequestMenuPayload() implements CustomPacketPayload {
    public static final Type<RequestMenuPayload> TYPE = new Type<>(JJKMod.id("request_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestMenuPayload> CODEC =
            StreamCodec.unit(new RequestMenuPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
