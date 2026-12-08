package com.kmusic;

import com.kmusic.net.KNet;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(KMusic.MODID)
public class KMusic {
    public static final String MODID = "kmusic";

    public KMusic() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::common);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.kmusic.client.ClientInit.register(bus);
        }
    }

    private void common(FMLCommonSetupEvent e) {
        KNet.init();
    }
}
