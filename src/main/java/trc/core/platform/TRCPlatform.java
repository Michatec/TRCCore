package trc.core.platform;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import trc.core.ITRCAddon;
import trc.core.net.SettingsEditPayload;
import trc.core.net.SettingsRefreshPayload;

import java.nio.file.Path;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class TRCPlatform {
    public interface Services {
        Path gameDirectory();
        Optional<InputStream> openResource(String modId, String path) throws IOException;
        String modName(String modId);
        List<Addon> addons(String entrypoint);

        void onServerStarted(Consumer<MinecraftServer> callback);
        void onServerTick(Consumer<MinecraftServer> callback);
        void onServerStopping(Consumer<MinecraftServer> callback);
        void onPlayerJoin(BiConsumer<MinecraftServer, ServerPlayer> callback);
        void onPlayerDisconnect(Consumer<ServerPlayer> callback);
        void onServerCommands(Consumer<CommandDispatcher<CommandSourceStack>> callback);

        void registerPayloads();
        void onServerPayloads(PayloadHandler<SettingsRefreshPayload> onRefresh,
                              PayloadHandler<SettingsEditPayload> onEdit);
        boolean canSendToClient(ServerPlayer player, CustomPacketPayload.Type<?> type);
        void sendToClient(ServerPlayer player, CustomPacketPayload payload);
    }

    @FunctionalInterface
    public interface PayloadHandler<T> {
        void handle(MinecraftServer server, ServerPlayer player, T payload);
    }

    public record Addon(String id, String version, Supplier<ITRCAddon> instance) {}

    private static Services services;

    public static void install(Services platformServices) {
        if (services != null) throw new IllegalStateException("TRC-Core platform services already installed");
        services = platformServices;
    }

    public static Services services() {
        if (services == null) throw new IllegalStateException("TRC-Core platform services are not installed");
        return services;
    }

    private TRCPlatform() {}
}
