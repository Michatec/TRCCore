package trc.core;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import trc.core.platform.TRCClientPlatform;
import trc.core.command.CommandNotice;
import trc.core.net.ClientSettingsCache;
import trc.core.net.SettingsSyncPayload;
import trc.core.settings.SettingsManager;
import trc.core.settings.TRCGlobalSettingsScreen;

import static trc.core.TRCCore.MOD_ID;

public class TRCCoreClient {
    public static KeyMapping settingsKey;

    public void onInitializeClient() {

        TRCClientPlatform.services().onClientSync(payload -> {
            if (payload != SettingsSyncPayload.INVALID) ClientSettingsCache.accept(payload);
        });

        TRCClientPlatform.services().onAllowGameMessage(message -> {
            if (!(message.getContents() instanceof TranslatableContents translatable)) return true;

            String key = translatable.getKey();

            if (key.startsWith(CommandNotice.SETTING_COMMAND_PREFIX)) return TRCCoreClientSettings.showsNotice(true);
            if (key.startsWith(CommandNotice.SETTING_UI_PREFIX)) return TRCCoreClientSettings.showsNotice(false);

            return true;
        });

        SettingsManager.getSettingsManager().register(TRCCoreClientSettings.INSTANCE);

        TRCClientPlatform.services().onClientDisconnect(ClientSettingsCache::clear);

        TRCClientPlatform.services().registerClientCommands();

        KeyMapping.Category category = TRCClientPlatform.services().createKeyMappingCategory(
                Identifier.fromNamespaceAndPath(MOD_ID, "trc-core")
        );

        settingsKey = TRCMinecraftClientCompat.createKeyMapping("key.trc-core.settings", category);
        TRCClientPlatform.services().registerKeyMapping(settingsKey, category);

        TRCClientPlatform.services().onClientTick(client -> {
            while (settingsKey.consumeClick()) {
                TRCMinecraftClientCompat.setScreen(client, new TRCGlobalSettingsScreen(Component.empty()));
            }

            SettingsManager.getSettingsManager().tick(SettingsManager.Side.CLIENT);
        });

        TRCClientPlatform.services().onClientStopping(() -> SettingsManager.getSettingsManager().flush(SettingsManager.Side.CLIENT));

        AddonLoader.run("trc_addon_client", TRCLog.CLIENT, SettingsManager.Side.CLIENT);
    }
}