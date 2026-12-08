package com.kmusic.client;

import com.kmusic.audio.Library;
import com.kmusic.net.SharePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TextComponent;

public final class ClientHooks {
    private ClientHooks() {}

    public static void onShared(SharePacket m) {
        Minecraft mc = Minecraft.getInstance();
        boolean playable = m.url.startsWith("http://") || m.url.startsWith("https://");
        if (playable) Library.addShared(m.player, m.title, m.artist, m.url);
        String what = (m.artist.isEmpty() ? "" : m.artist + " - ") + m.title;
        String tail = playable ? " (добавлен в ваш плейлист)" : " (это файл с его ПК, он не передаётся)";
        mc.gui.getChat().addMessage(new TextComponent("\u00a7d[Kmusic]\u00a7r " + m.player + " делится треком: " + what + tail));
    }
}
