package com.kmusic.client;

import com.kmusic.audio.Playback;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "kmusic", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) return;
        while (KeyBinds.OPEN.consumeClick()) mc.setScreen(new KMusicScreen());
        while (KeyBinds.PREV.consumeClick()) Playback.prev();
        while (KeyBinds.PLAY_PAUSE.consumeClick()) Playback.togglePause();
        while (KeyBinds.NEXT.consumeClick()) Playback.next();
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        if (Minecraft.getInstance().options.hideGui) return;
        Hud.render(e.getMatrixStack());
    }
}
