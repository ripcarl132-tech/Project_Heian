package com.jjkmod.networking;

import com.jjkmod.JJKMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor a clientes: un jugador empieza o termina de cargar Fuga (postura de arquero). */
public record ChargePosePayload(int entityId, boolean charging) implements CustomPacketPayload {
    public static final Type<ChargePosePayload> TYPE = new Type<>(JJKMod.id("charge_pose"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChargePosePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChargePosePayload::entityId,
            ByteBufCodecs.BOOL, ChargePosePayload::charging,
            ChargePosePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
