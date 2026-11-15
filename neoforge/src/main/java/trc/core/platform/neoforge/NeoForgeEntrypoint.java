package trc.core.platform.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

import trc.core.TRCCore;
import trc.core.platform.TRCPlatform;

@Mod(NeoForgeEntrypoint.MOD_ID)
public final class NeoForgeEntrypoint {
    public static final String MOD_ID = "trc_core";

    public NeoForgeEntrypoint(IEventBus modEventBus) {
        NeoForgePlatformServices services = new NeoForgePlatformServices(modEventBus);
        TRCPlatform.install(services);
        new TRCCore().onInitialize();
    }
}
