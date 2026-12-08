package com.kmusic.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class KNet {
    private static final String PROTOCOL = "1";
    public static SimpleChannel CHANNEL;

    public static void init() {
        // s -> true: можно заходить и на серверы, где мода нет
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("kmusic", "main"),
                () -> PROTOCOL, s -> true, s -> true);
        CHANNEL.registerMessage(0, SharePacket.class, SharePacket::encode, SharePacket::decode, SharePacket::handle);
    }
}
