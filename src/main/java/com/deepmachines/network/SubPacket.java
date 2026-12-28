package com.deepmachines.network;

import com.deepmachines.entity.Submarine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** FIRE = "shoot a torpedo", DRILL = "turn the drill arm on or off". The server checks if you may do that. */
public record SubPacket(int what) {
    public static final int FIRE = 0, DRILL = 1;

    public static final StreamCodec<RegistryFriendlyByteBuf, SubPacket> STREAM_CODEC = StreamCodec.ofMember(SubPacket::encode, SubPacket::decode);

    public static void encode(SubPacket message, RegistryFriendlyByteBuf buf) { buf.writeVarInt(message.what); }

    public static SubPacket decode(RegistryFriendlyByteBuf buf) { return new SubPacket(buf.readVarInt()); }

    public static void handle(SubPacket message, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.getVehicle() instanceof Submarine sub) || sub.getControllingPassenger() != player) return;
            if (message.what == FIRE) sub.fire(player);
            else if (message.what == DRILL) sub.toggleDrill();
        });
        context.setPacketHandled(true);
    }
}
