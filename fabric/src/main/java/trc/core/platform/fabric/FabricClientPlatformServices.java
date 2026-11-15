package trc.core.platform.fabric;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import trc.core.command.TRCClientCommand;
import trc.core.net.SettingsSyncPayload;
import trc.core.platform.TRCClientPlatform;

import java.util.function.Consumer;
import java.util.function.Predicate;

public final class FabricClientPlatformServices implements TRCClientPlatform.Services {
    @Override
    public void onClientTick(Consumer<Minecraft> callback) {
        ClientTickEvents.END_CLIENT_TICK.register(callback::accept);
    }

    @Override
    public void onClientStopping(Runnable callback) {
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> callback.run());
    }

    @Override
    public void onClientDisconnect(Runnable callback) {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> callback.run());
    }

    @Override
    public void onAllowGameMessage(Predicate<Component> callback) {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> callback.test(message));
    }

    @Override
    public void registerClientCommands() {
        TRCClientCommand.register();
    }

    @Override
    public KeyMapping.Category createKeyMappingCategory(Identifier id) {
        return KeyMapping.Category.register(id);
    }

    @Override
    public void registerKeyMapping(KeyMapping mapping, KeyMapping.Category category) {
        KeyMappingHelper.registerKeyMapping(mapping);
    }

    @Override
    public void onClientSync(Consumer<SettingsSyncPayload> callback) {
        ClientPlayNetworking.registerGlobalReceiver(SettingsSyncPayload.TYPE, (payload, context) -> callback.accept(payload));
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
