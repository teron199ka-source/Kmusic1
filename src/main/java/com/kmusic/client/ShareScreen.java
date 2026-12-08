package com.kmusic.client;

import com.kmusic.audio.Playback;
import com.kmusic.audio.Track;
import com.kmusic.net.KNet;
import com.kmusic.net.SharePacket;
import com.mojang.blaze3d.matrix.PoseStack;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;

import java.util.ArrayList;
import java.util.List;

/** Выбор игрока в сети, с которым делимся треком. */
public class ShareScreen extends Screen {
    private final Screen parent;
    private String msg = "";

    public ShareScreen(Screen parent) {
        super(new TextComponent("Поделиться"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        List<String> names = new ArrayList<>();
        if (minecraft.getConnection() != null) {
            String me = minecraft.getUser().getName();
            for (PlayerInfo pi : minecraft.getConnection().getOnlinePlayers()) {
                String n = pi.getProfile().getName();
                if (!n.equals(me)) names.add(n);
            }
        }
        int y = 60;
        for (int i = 0; i < names.size() && i < 8; i++) {
            final String n = names.get(i);
            addButton(new Button(cx - 100, y, 200, 20, new TextComponent(n), b -> send(n)));
            y += 24;
        }
        if (names.isEmpty()) msg = "Сейчас нет других игроков в сети";
        addButton(new Button(cx - 100, height - 30, 200, 20, new TextComponent("Назад"), b -> minecraft.setScreen(parent)));
    }

    private void send(String name) {
        Track t = Playback.current;
        if (t == null) {
            msg = "Сначала включите трек";
            return;
        }
        if (minecraft.getConnection() == null || !KNet.CHANNEL.isRemotePresent(minecraft.getConnection().getConnection())) {
            msg = "На этом сервере нет мода Kmusic, поделиться нельзя";
            return;
        }
        KNet.CHANNEL.sendToServer(new SharePacket(name, t.displayTitle(), t.artist, t.isUrl ? t.source : ""));
        msg = "Отправлено игроку " + name;
    }

    @Override
    public void render(PoseStack ps, int mx, int my, float pt) {
        renderBackground(ps);
        drawCenteredString(ps, font, "Поделиться треком", width / 2, 15, 0xFFFFFFFF);
        Track t = Playback.current;
        String now = t == null ? "Ничего не играет" : t.displayArtist() + " - " + t.displayTitle();
        drawCenteredString(ps, font, Hud.fit(font, now, width - 40), width / 2, 32, 0xFFAAAAB8);
        drawCenteredString(ps, font, "Выберите игрока:", width / 2, 46, 0xFFFFFFFF);
        drawCenteredString(ps, font, msg, width / 2, height - 46, 0xFFFFD27F);
        super.render(ps, mx, my, pt);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
