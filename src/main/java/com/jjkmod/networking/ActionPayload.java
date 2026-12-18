package com.jjkmod.networking;

import com.jjkmod.JJKMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente a servidor: usar una ranura, equipar una habilidad o soltar la tecla de una técnica mantenida. */
public record ActionPayload(int action, int value) implements CustomPacketPayload {
    public static final int USE_SLOT = 0;
    public static final int EQUIP = 1;
    public static final int PROMOTE = 2;
    /** Se soltó la tecla de una ranura (value = ranura). Las técnicas que se cargan se lanzan aquí. */
    public static final int RELEASE = 3;
    public static final Type<ActionPayload> TYPE = new Type<>(JJKMod.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPayload::action,
            ByteBufCodecs.VAR_INT, ActionPayload::value,
            ActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
