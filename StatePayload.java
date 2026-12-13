package com.legendaryssj;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.UUID;

/**
 * Servidor -> Clientes.
 * mode 0 = vuelve a la normalidad, 1 = empieza la cinemática (solo la reacciona el propio jugador),
 * 2 = está transformado (se dibuja pelo + aura).
 */
public record StatePayload(UUID uuid, int mode) implements CustomPayload {
    public static final int REVERT = 0;
    public static final int CUTSCENE = 1;
    public static final int ACTIVE = 2;

    public static final Id<StatePayload> ID = new Id<>(Identifier.of(LegendarySSJ.MOD_ID, "state"));
    public static final PacketCodec<RegistryByteBuf, StatePayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, StatePayload::uuid,
            PacketCodecs.VAR_INT, StatePayload::mode,
            StatePayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
