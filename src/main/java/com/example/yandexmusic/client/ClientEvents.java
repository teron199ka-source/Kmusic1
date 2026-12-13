package com.example.yandexmusic.client;

import com.example.yandexmusic.YandexMusicMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = YandexMusicMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientEvents {
    private static KeyBinding openPlayer;

    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            openPlayer = new KeyBinding("key.yandexmusic.open", 77, "key.categories.misc");
            ClientRegistry.registerKeyBinding(openPlayer);
        });
    }

    @Mod.EventBusSubscriber(modid = YandexMusicMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeEvents {
        private ForgeEvents() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || openPlayer == null) return;
            Minecraft mc = Minecraft.getInstance();
            while (openPlayer.isPressed()) {
                if (mc.currentScreen == null) {
                    mc.displayGuiScreen(new MusicScreen());
                }
            }
        }
    }
}
