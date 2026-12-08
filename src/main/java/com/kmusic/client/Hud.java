package com.kmusic.client;

import com.kmusic.audio.Playback;
import com.kmusic.audio.Track;
import com.mojang.blaze3d.matrix.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;

/** Панель трека сверху экрана, как на телефоне. */
public final class Hud {
    private Hud() {}

    private static final long SHOW_MS = 5000, ANIM_MS = 250;

    public static void render(PoseStack ps) {
        Track t = Playback.current;
        if (t == null) return;
        long age = System.currentTimeMillis() - Playback.lastChange;
        if (age > SHOW_MS) return;
        float a = 1f;
        if (age < ANIM_MS) a = age / (float) ANIM_MS;
        else if (age > SHOW_MS - ANIM_MS) a = (SHOW_MS - age) / (float) ANIM_MS;
        a = a * a * (3f - 2f * a);

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int sw = mc.getWindow().getGuiScaledWidth();
        int w = Math.min(240, sw - 20), h = 48;
        int x = (sw - w) / 2;
        int y = 6 - (int) ((h + 8) * (1f - a));

        GuiComponent.fill(ps, x - 1, y - 1, x + w + 1, y + h + 1, 0xFF2A2A3C);
        GuiComponent.fill(ps, x, y, x + w, y + h, 0xE8101018);
        CoverCache.draw(ps, t, x + 6, y + 6, 36);

        int tx = x + 48, tw = w - 56;
        font.drawShadow(ps, fit(font, t.displayTitle(), tw), tx, y + 7, 0xFFFFFFFF);
        font.draw(ps, fit(font, t.displayArtist(), tw), tx, y + 18, 0xFFAAAAB8);

        // кнопки: назад, пауза/играть, вперёд
        int cy = y + 29, cx = tx + tw / 2 - 18, col = 0xFFFFFFFF;
        bar(ps, cx, cy, 2, 9, col);
        tri(ps, cx + 3, cy, 9, false, col);
        if (Playback.paused) {
            tri(ps, cx + 18, cy, 9, true, col);
        } else {
            bar(ps, cx + 18, cy, 3, 9, col);
            bar(ps, cx + 23, cy, 3, 9, col);
        }
        tri(ps, cx + 34, cy, 9, true, col);
        bar(ps, cx + 41, cy, 2, 9, col);

        // полоска времени
        int by = y + h - 7;
        GuiComponent.fill(ps, tx, by, tx + tw, by + 2, 0xFF3C3C50);
        long dur = Playback.durationMs;
        if (dur > 0) {
            int fill = (int) (tw * Math.min(1.0, Playback.positionMs / (double) dur));
            GuiComponent.fill(ps, tx, by, tx + fill, by + 2, 0xFFE0457B);
        }
    }

    private static void bar(PoseStack ps, int x, int y, int w, int h, int c) {
        GuiComponent.fill(ps, x, y, x + w, y + h, c);
    }

    /** Треугольник; right=true смотрит вправо. */
    private static void tri(PoseStack ps, int x, int y, int h, boolean right, int c) {
        int w = h / 2 + 1;
        for (int i = 0; i < w; i++) {
            int half = Math.max(1, (int) Math.round((h / 2.0) * (w - i) / (double) w));
            int cx = right ? x + i : x + (w - 1 - i);
            GuiComponent.fill(ps, cx, y + h / 2 - half, cx + 1, y + h / 2 + half, c);
        }
    }

    static String fit(Font font, String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        while (s.length() > 1 && font.width(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }
}
