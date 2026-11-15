package trc.core.platform.neoforge;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import trc.core.TRCCore;
import trc.core.ITRCAddonProvider;
import trc.core.net.SettingsEditPayload;
import trc.core.net.SettingsRefreshPayload;
import trc.core.net.SettingsSyncPayload;
import trc.core.platform.TRCPlatform;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class NeoForgePlatformServices implements TRCPlatform.Services {
    private final IEventBus modEventBus;
    private TRCPlatform.PayloadHandler<SettingsRefreshPayload> refreshHandler;
    private TRCPlatform.PayloadHandler<SettingsEditPayload> editHandler;

    public NeoForgePlatformServices(IEventBus modEventBus) {
        this.modEventBus = modEventBus;
    }

    @Override
    public Path gameDirectory() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public Optional<InputStream> openResource(String modId, String path) {
        if (!TRCCore.MOD_ID.equals(modId)) return Optional.empty();
        return Optional.ofNullable(TRCCore.class.getResourceAsStream("/" + path));
    }

    @Override
    public String modName(String modId) {
        String loaderModId = TRCCore.MOD_ID.equals(modId) ? NeoForgeEntrypoint.MOD_ID : modId;
        return ModList.get().getModContainerById(loaderModId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(modId);
    }

    @Override
    public List<TRCPlatform.Addon> addons(String entrypoint) {
        return ServiceLoader.load(ITRCAddonProvider.class).stream()
                .map(ServiceLoader.Provider::get)
                .filter(provider -> entrypoint.equals(provider.entrypoint()))
                .map(provider -> new TRCPlatform.Addon(
                        provider.id(), provider.version(), provider::create))
                .toList();
    }

    @Override
    public void onServerStarted(Consumer<MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> callback.accept(event.getServer()));
    }

    @Override
    public void onServerTick(Consumer<MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> callback.accept(event.getServer()));
    }

    @Override
    public void onServerStopping(Consumer<MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> callback.accept(event.getServer()));
    }

    @Override
    public void onPlayerJoin(BiConsumer<MinecraftServer, ServerPlayer> callback) {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
                if (event.getEntity() instanceof ServerPlayer player) {
                    player.level();
                    callback.accept(player.level().getServer(), player);
                }
        });
    }

    @Override
    public void onPlayerDisconnect(Consumer<ServerPlayer> callback) {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) callback.accept(player);
        });
    }

    @Override
    public void onServerCommands(Consumer<CommandDispatcher<CommandSourceStack>> callback) {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> callback.accept(event.getDispatcher()));
    }

    @Override
    public void registerPayloads() {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) -> {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(SettingsSyncPayload.TYPE, SettingsSyncPayload.CODEC);
            registrar.playToServer(SettingsEditPayload.TYPE, SettingsEditPayload.CODEC,
                    (payload, context) -> {
                        ServerPlayer player = (ServerPlayer) context.player();
                        MinecraftServer server = player.level().getServer();
                        if (editHandler != null) editHandler.handle(server, player, payload);
                    });
            registrar.playToServer(SettingsRefreshPayload.TYPE, SettingsRefreshPayload.CODEC,
                    (payload, context) -> {
                        ServerPlayer player = (ServerPlayer) context.player();
                        MinecraftServer server = player.level().getServer();
                        if (refreshHandler != null) refreshHandler.handle(server, player, payload);
                    });
        });
    }

    @Override
    public void onServerPayloads(TRCPlatform.PayloadHandler<SettingsRefreshPayload> onRefresh,
                                 TRCPlatform.PayloadHandler<SettingsEditPayload> onEdit) {
        this.refreshHandler = onRefresh;
        this.editHandler = onEdit;
    }

    @Override
    public boolean canSendToClient(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return true;
    }

    @Override
    public void sendToClient(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }
}
