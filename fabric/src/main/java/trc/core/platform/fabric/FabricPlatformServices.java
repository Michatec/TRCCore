package trc.core.platform.fabric;

import com.mojang.brigadier.CommandDispatcher;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import trc.core.ITRCAddon;
import trc.core.net.SettingsEditPayload;
import trc.core.net.SettingsRefreshPayload;
import trc.core.net.SettingsSyncPayload;
import trc.core.platform.TRCPlatform;

import java.nio.file.Path;
import java.util.List;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class FabricPlatformServices implements TRCPlatform.Services {
    @Override
    public Path gameDirectory() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Optional<InputStream> openResource(String modId, String path) throws IOException {
        Optional<Path> resource = FabricLoader.getInstance().getModContainer(modId)
                .flatMap(container -> container.findPath(path));
        return resource.isPresent() ? Optional.of(java.nio.file.Files.newInputStream(resource.get())) : Optional.empty();
    }

    @Override
    public String modName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(container -> container.getMetadata().getName())
                .orElse(modId);
    }

    @Override
    public List<TRCPlatform.Addon> addons(String entrypoint) {
        return FabricLoader.getInstance().getEntrypointContainers(entrypoint, ITRCAddon.class).stream()
                .map(container -> new TRCPlatform.Addon(
                        container.getProvider().getMetadata().getId(),
                        container.getProvider().getMetadata().getVersion().getFriendlyString(),
                        container::getEntrypoint))
                .toList();
    }

    @Override
    public void onServerStarted(Consumer<MinecraftServer> callback) {
        ServerLifecycleEvents.SERVER_STARTED.register(callback::accept);
    }

    @Override
    public void onServerTick(Consumer<MinecraftServer> callback) {
        ServerTickEvents.END_SERVER_TICK.register(callback::accept);
    }

    @Override
    public void onServerStopping(Consumer<MinecraftServer> callback) {
        ServerLifecycleEvents.SERVER_STOPPING.register(callback::accept);
    }

    @Override
    public void onPlayerJoin(BiConsumer<MinecraftServer, ServerPlayer> callback) {
        ServerPlayConnectionEvents.JOIN.register((handler, _, server) -> callback.accept(server, handler.getPlayer()));
    }

    @Override
    public void onPlayerDisconnect(Consumer<ServerPlayer> callback) {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> callback.accept(handler.getPlayer()));
    }

    @Override
    public void onServerCommands(Consumer<CommandDispatcher<CommandSourceStack>> callback) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> callback.accept(dispatcher));
    }

    @Override
    public void registerPayloads() {
        PayloadTypeRegistry.clientboundPlay().registerLarge(
                SettingsSyncPayload.TYPE, SettingsSyncPayload.CODEC, SettingsSyncPayload.MAX_JSON_LENGTH);
        PayloadTypeRegistry.serverboundPlay().register(SettingsEditPayload.TYPE, SettingsEditPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SettingsRefreshPayload.TYPE, SettingsRefreshPayload.CODEC);
    }

    @Override
    public void onServerPayloads(TRCPlatform.PayloadHandler<SettingsRefreshPayload> onRefresh,
                                 TRCPlatform.PayloadHandler<SettingsEditPayload> onEdit) {
        ServerPlayNetworking.registerGlobalReceiver(SettingsEditPayload.TYPE,
                (payload, context) -> onEdit.handle(context.server(), context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(SettingsRefreshPayload.TYPE,
                (payload, context) -> onRefresh.handle(context.server(), context.player(), payload));
    }

    @Override
    public boolean canSendToClient(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return ServerPlayNetworking.canSend(player, type);
    }

    @Override
    public void sendToClient(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }
}
