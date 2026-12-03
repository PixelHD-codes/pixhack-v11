package com.example.pixhack;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PixHackPayload(String data) implements CustomPayload {
    public static final CustomPayload.Id<PixHackPayload> ID =
        new CustomPayload.Id<>(Identifier.of(PixHackClient.MOD_ID, "action"));

    public static final PacketCodec<RegistryByteBuf, PixHackPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.STRING, PixHackPayload::data,
        PixHackPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
