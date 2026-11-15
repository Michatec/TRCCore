package trc.core.platform;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import trc.core.net.SettingsSyncPayload;

import java.util.function.Consumer;
import java.util.function.Predicate;

public final class TRCClientPlatform {
    public interface Services {
        void onClientTick(Consumer<Minecraft> callback);
        void onClientStopping(Runnable callback);
        void onClientDisconnect(Runnable callback);
        void onAllowGameMessage(Predicate<Component> callback);
        void registerClientCommands();
        KeyMapping.Category createKeyMappingCategory(Identifier id);
        void registerKeyMapping(KeyMapping mapping, KeyMapping.Category category);
        void onClientSync(Consumer<SettingsSyncPayload> callback);
        void sendToServer(CustomPacketPayload payload);
    }

    private static Services services;

    public static void install(Services platformServices) {
        if (services != null) throw new IllegalStateException("TRC-Core client platform services already installed");
        services = platformServices;
    }

    public static Services services() {
        if (services == null) throw new IllegalStateException("TRC-Core client platform services are not installed");
        return services;
    }

    private TRCClientPlatform() {}
}
