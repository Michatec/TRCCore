package trc.core.platform.fabric;

import net.fabricmc.api.ClientModInitializer;

import trc.core.TRCCoreClient;
import trc.core.platform.TRCClientPlatform;

public final class FabricClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TRCClientPlatform.install(new FabricClientPlatformServices());
        new TRCCoreClient().onInitializeClient();
    }
}
