package trc.core.platform.neoforge;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppingEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

import trc.core.command.NeoForgeClientCommands;
import trc.core.TRCCore;
import trc.core.TRCMinecraftClientCompat;
import trc.core.gui.TitleButtonScreen;
import trc.core.net.SettingsSyncPayload;
import trc.core.platform.TRCClientPlatform;

import java.util.function.Consumer;
import java.util.function.Predicate;

public final class NeoForgeClientPlatformServices implements TRCClientPlatform.Services {
    private Consumer<SettingsSyncPayload> syncHandler = payload -> {};
    private KeyMapping keyMapping;
    private KeyMapping.Category keyCategory;

    public NeoForgeClientPlatformServices(IEventBus modEventBus) {
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> {
            if (keyCategory != null) event.registerCategory(keyCategory);
            if (keyMapping != null) event.register(keyMapping);
        });
        modEventBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(SettingsSyncPayload.TYPE, (payload, context) -> syncHandler.accept(payload)));
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            if (!(event.getScreen() instanceof TitleScreen screen)) return;

            int x = screen.width / 2 - 100 - 4 - 20;
            int y = screen.height / 4 + 48;
            SpriteIconButton button = SpriteIconButton.builder(
                            Component.translatable("menu.trc-core.settings"),
                            ignoredButton -> TRCMinecraftClientCompat.setScreen(
                                    Minecraft.getInstance(),
                                    new TitleButtonScreen(screen, screen)
                            ),
                            true)
                    .size(20, 20)
                    .sprite(Identifier.fromNamespaceAndPath(TRCCore.MOD_ID, "icon"), 16, 16)
                    .build();
            button.setPosition(x, y);
            event.addListener(button);
        });
    }

    @Override
    public void onClientTick(Consumer<Minecraft> callback) {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) ->
                callback.accept(Minecraft.getInstance()));
    }

    @Override
    public void onClientStopping(Runnable callback) {
        NeoForge.EVENT_BUS.addListener((ClientStoppingEvent event) -> callback.run());
    }

    @Override
    public void onClientDisconnect(Runnable callback) {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> callback.run());
    }

    @Override
    public void onAllowGameMessage(Predicate<Component> callback) {
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System event) -> {
            if (!callback.test(event.getMessage())) event.setCanceled(true);
        });
    }

    @Override
    public void registerClientCommands() {
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                NeoForgeClientCommands.register(event.getDispatcher()));
    }

    @Override
    public KeyMapping.Category createKeyMappingCategory(Identifier id) {
        return new KeyMapping.Category(id);
    }

    @Override
    public void registerKeyMapping(KeyMapping mapping, KeyMapping.Category category) {
        this.keyMapping = mapping;
        this.keyCategory = category;
    }

    @Override
    public void onClientSync(Consumer<SettingsSyncPayload> callback) {
        this.syncHandler = callback;
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.getConnection().send(new ServerboundCustomPayloadPacket(payload));
    }
}
