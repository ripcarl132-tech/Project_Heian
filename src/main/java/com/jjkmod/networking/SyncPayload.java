package com.jjkmod.networking;

import com.jjkmod.JJKMod;
import com.jjkmod.data.PlayerData;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor a cliente: datos y enfriamientos (ticks restantes por habilidad). */
public record SyncPayload(PlayerData data, List<Integer> cooldowns) implements CustomPacketPayload {
    public static final Type<SyncPayload> TYPE = new Type<>(JJKMod.id("sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodecWithRegistries(PlayerData.CODEC), SyncPayload::data,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SyncPayload::cooldowns,
            SyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
