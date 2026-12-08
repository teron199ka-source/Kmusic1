package com.kmusic.client;

import com.kmusic.audio.Library;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientInit {
    private ClientInit() {}

    public static void register(IEventBus bus) {
        bus.addListener(ClientInit::setup);
    }

    private static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ClientRegistry.registerKeyBinding(KeyBinds.OPEN);
            ClientRegistry.registerKeyBinding(KeyBinds.PREV);
            ClientRegistry.registerKeyBinding(KeyBinds.PLAY_PAUSE);
            ClientRegistry.registerKeyBinding(KeyBinds.NEXT);
            Library.load();
        });
    }
}
