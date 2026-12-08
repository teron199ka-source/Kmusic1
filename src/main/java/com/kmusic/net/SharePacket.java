package com.kmusic.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

/** Клиент -> сервер: player = кому. Сервер -> клиент: player = от кого. */
public class SharePacket {
    public final String player, title, artist, url;

    public SharePacket(String player, String title, String artist, String url) {
        this.player = cut(player, 40);
        this.title = cut(title, 200);
        this.artist = cut(artist, 200);
        this.url = cut(url, 1000);
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }

    public static void encode(SharePacket m, FriendlyByteBuf buf) {
        buf.writeUtf(m.player);
        buf.writeUtf(m.title);
        buf.writeUtf(m.artist);
        buf.writeUtf(m.url);
    }

    public static SharePacket decode(FriendlyByteBuf buf) {
        return new SharePacket(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf());
    }

    public static void handle(SharePacket m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getDirection().getReceptionSide().isServer()) {
                ServerPlayer sender = c.getSender();
                if (sender == null) return;
                ServerPlayer target = sender.server.getPlayerList().getPlayerByName(m.player);
                if (target == null) return;
                String url = (m.url.startsWith("http://") || m.url.startsWith("https://")) ? m.url : "";
                KNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> target),
                        new SharePacket(sender.getGameProfile().getName(), m.title, m.artist, url));
            } else {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.kmusic.client.ClientHooks.onShared(m));
            }
        });
        c.setPacketHandled(true);
    }
}
