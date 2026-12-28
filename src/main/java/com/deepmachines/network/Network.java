package com.deepmachines.network;

import com.deepmachines.DeepMachines;
import net.minecraftforge.network.Channel.VersionTest;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** One message from the client to the server: a mouse click while you drive a submarine. */
public final class Network {
    private Network() {}

    private static final int PROTOCOL_VERSION = 1;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(DeepMachines.id("main"))
            .clientAcceptedVersions(VersionTest.exact(PROTOCOL_VERSION))
            .serverAcceptedVersions(VersionTest.exact(PROTOCOL_VERSION))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel()
                .play()
                    .serverbound()
                        .addMain(SubPacket.class, SubPacket.STREAM_CODEC, SubPacket::handle)
            .build();

    /** Called while the game loads, so the channel exists before anybody connects. */
    public static void init() {
        DeepMachines.LOGGER.debug("Deep Machines network channel ready: {}", CHANNEL.getName());
    }

    public static void sendToServer(Object message) {
        CHANNEL.send(message, PacketDistributor.SERVER.noArg());
    }
}
