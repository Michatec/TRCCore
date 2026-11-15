package trc.core.platform.fabric;

import net.fabricmc.api.ModInitializer;

import trc.core.TRCCore;
import trc.core.platform.TRCPlatform;

public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        TRCPlatform.install(new FabricPlatformServices());
        new TRCCore().onInitialize();
    }
}
