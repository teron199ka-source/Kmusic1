package com.kmusic.client;

import com.kmusic.audio.Library;
import com.kmusic.audio.Playback;
import com.kmusic.audio.Track;
import com.mojang.blaze3d.matrix.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class KMusicScreen extends Screen {
    private static final int ROW = 28;
    private EditBox input;
    private int scroll;
    private int listTop, listBottom;

    public KMusicScreen() {
        super(new TextComponent("Kmusic"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        listTop = 62;
        listBottom = height - 62;

        input = new EditBox(font, cx - 160, 30, 230, 18, new TextComponent(""));
        input.setMaxLength(1024);
        addButton(input);
        setInitialFocus(input);
        addButton(new Button(cx + 76, 29, 84, 20, new TextComponent("Добавить"), b -> {
            Library.add(input.getValue());
            input.setValue("");
        }));

        int by = height - 52;
        addButton(new Button(cx - 160, by, 40, 20, new TextComponent("|<"), b -> Playback.prev()));
        addButton(new Button(cx - 118, by, 80, 20, new TextComponent("Пауза/Играть"), b -> Playback.togglePause()));
        addButton(new Button(cx - 36, by, 40, 20, new TextComponent(">|"), b -> Playback.next()));
        addButton(new Button(cx + 8, by, 24, 20, new TextComponent("-"), b -> Playback.changeVolume(-0.1f)));
        addButton(new Button(cx + 66, by, 24, 20, new TextComponent("+"), b -> Playback.changeVolume(0.1f)));
        addButton(new Button(cx + 96, by, 64, 20, new TextComponent("Очистить"), b -> Library.clear()));
        addButton(new Button(cx - 160, by + 24, 120, 20, new TextComponent("Поделиться"),
                b -> minecraft.setScreen(new ShareScreen(this))));
        addButton(new Button(cx + 40, by + 24, 120, 20, new TextComponent("Закрыть"), b -> onClose()));
    }

    @Override
    public void render(PoseStack ps, int mx, int my, float pt) {
        renderBackground(ps);
        drawCenteredString(ps, font, "Kmusic", width / 2, 10, 0xFFFFFFFF);
        drawString(ps, font, "Папка/файл на ПК или ссылка на mp3/wav/m3u:", width / 2 - 160, 19 - 1, 0xFFAAAAAA);

        GuiComponent.fill(ps, width / 2 - 160, listTop, width / 2 + 160, listBottom, 0x90000000);
        List<Track> tracks = Library.tracks;
        int visible = Math.max(1, (listBottom - listTop) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, tracks.size() - visible)));
        for (int i = 0; i < visible && scroll + i < tracks.size(); i++) {
            Track t = tracks.get(scroll + i);
            int y = listTop + i * ROW;
            boolean cur = t == Playback.current;
            boolean hover = mx >= width / 2 - 160 && mx < width / 2 + 160 && my >= y && my < y + ROW;
            if (cur) GuiComponent.fill(ps, width / 2 - 160, y, width / 2 + 160, y + ROW, 0x60E0457B);
            else if (hover) GuiComponent.fill(ps, width / 2 - 160, y, width / 2 + 160, y + ROW, 0x40FFFFFF);
            CoverCache.draw(ps, t, width / 2 - 156, y + 2, 24);
            font.drawShadow(ps, Hud.fit(font, t.displayTitle(), 270), width / 2 - 126, y + 4, 0xFFFFFFFF);
            String sub = t.displayArtist() + (t.from.isEmpty() ? "" : "  (от " + t.from + ")");
            font.draw(ps, Hud.fit(font, sub, 270), width / 2 - 126, y + 15, 0xFFAAAAB8);
        }
        if (tracks.isEmpty()) {
            drawCenteredString(ps, font, "Плейлист пуст. Добавьте папку с музыкой выше.", width / 2, listTop + 10, 0xFF999999);
        }
        drawCenteredString(ps, font, Library.status, width / 2, listBottom + 4, 0xFFFFD27F);
        drawCenteredString(ps, font, (int) (Playback.volume * 100) + "%", width / 2 + 49, height - 46, 0xFFFFFFFF);
        super.render(ps, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (mx >= width / 2 - 160 && mx < width / 2 + 160 && my >= listTop && my < listBottom) {
            int idx = scroll + (int) ((my - listTop) / ROW);
            if (idx >= 0 && idx < Library.tracks.size()) {
                Playback.play(Library.tracks.get(idx));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (input.isFocused()) {
                Library.add(input.getValue());
                input.setValue("");
                return true;
            }
        }
        // повторное нажатие кнопки меню закрывает его (если не печатаем ссылку)
        if (!input.isFocused() && KeyBinds.OPEN.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
