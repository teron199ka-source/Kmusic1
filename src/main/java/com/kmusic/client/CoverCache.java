package com.kmusic.client;

import com.kmusic.audio.Track;
import com.mojang.blaze3d.matrix.PoseStack;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Обложки треков как текстуры (создаются в потоке отрисовки). */
public final class CoverCache {
    private CoverCache() {}

    private static final Map<Track, ResourceLocation> MAP = new HashMap<>();
    private static final Set<Track> FAILED = new HashSet<>();

    private static ResourceLocation get(Track t) {
        if (t == null) return null;
        ResourceLocation rl = MAP.get(t);
        if (rl != null) return rl;
        byte[] png = t.coverPng;
        if (png == null || FAILED.contains(t)) return null;
        try {
            NativeImage img = NativeImage.read(new ByteArrayInputStream(png));
            rl = Minecraft.getInstance().getTextureManager().register("kmusic_cover", new DynamicTexture(img));
            MAP.put(t, rl);
            return rl;
        } catch (Throwable e) {
            FAILED.add(t);
            return null;
        }
    }

    public static void draw(PoseStack ps, Track t, int x, int y, int size) {
        ResourceLocation rl = get(t);
        if (rl == null) {
            GuiComponent.fill(ps, x, y, x + size, y + size, 0xFF5B3FA8);
            GuiComponent.fill(ps, x + size / 4, y + size / 4, x + size * 3 / 4, y + size * 3 / 4, 0xFF8E6BE8);
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.color4f(1f, 1f, 1f, 1f);
        Minecraft.getInstance().getTextureManager().bind(rl);
        GuiComponent.blit(ps, x, y, size, size, 0f, 0f, 64, 64, 64, 64);
    }
}
