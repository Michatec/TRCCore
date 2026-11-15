package trc.core.platform.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.api.distmarker.Dist;

import trc.core.TRCCoreClient;
import trc.core.platform.TRCClientPlatform;

@Mod(value = NeoForgeEntrypoint.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntrypoint {
    public NeoForgeClientEntrypoint(IEventBus modEventBus) {
        TRCClientPlatform.install(new NeoForgeClientPlatformServices(modEventBus));
        new TRCCoreClient().onInitializeClient();
    }
}
