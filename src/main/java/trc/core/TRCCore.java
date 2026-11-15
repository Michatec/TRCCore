package trc.core;

import trc.core.platform.TRCPlatform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import trc.core.command.TRCServerCommand;
import trc.core.net.TRCCoreNetworking;
import trc.core.settings.SettingsAccessList;
import trc.core.settings.SettingsManager;

public class TRCCore {
    public static final String MOD_ID = "trc-core";
    public static final Logger LOGGER = LoggerFactory.getLogger("TRC-Core");

    public void onInitialize() {
        SettingsManager.getSettingsManager().register(TRCCoreSettings.INSTANCE);
        SettingsAccessList.load();
        TRCPlatform.services().onServerStarted(SettingsAccessList::warnIfUnverified);
        TRCCoreNetworking.registerPayloads();
        TRCCoreNetworking.registerServerHandlers();
        TRCServerCommand.register();

        AddonLoader.run("trc_addon", TRCLog.CORE, SettingsManager.Side.COMMON);

        TRCPlatform.services().onServerTick(server -> {
            SettingsManager.getSettingsManager().tick(SettingsManager.Side.COMMON);
            SettingsAccessList.flush();
        });

        TRCPlatform.services().onServerStopping(server -> {
            SettingsManager.getSettingsManager().flush(SettingsManager.Side.COMMON);
            SettingsAccessList.flush();
        });
    }
}