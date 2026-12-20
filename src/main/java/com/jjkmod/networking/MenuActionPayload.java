package com.jjkmod.networking;

import com.jjkmod.JJKMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente a servidor: acciones del menú (repartir puntos, reiniciar, aprender y usar técnicas de jujutsu). */
public record MenuActionPayload(int action, int value) implements CustomPacketPayload {
    public static final Type<MenuActionPayload> TYPE = new Type<>(JJKMod.id("menu_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MenuActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MenuActionPayload::action,
            ByteBufCodecs.VAR_INT, MenuActionPayload::value,
            MenuActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
