package com.legendaryssj;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Cliente -> Servidor: "pulsé V". */
public record TransformPayload() implements CustomPayload {
    public static final Id<TransformPayload> ID = new Id<>(Identifier.of(LegendarySSJ.MOD_ID, "transform"));
    public static final PacketCodec<RegistryByteBuf, TransformPayload> CODEC = PacketCodec.unit(new TransformPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
