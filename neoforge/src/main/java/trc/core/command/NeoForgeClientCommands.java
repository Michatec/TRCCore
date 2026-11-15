package trc.core.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;

import trc.core.Texts;
import trc.core.net.ClientSettingsCache;
import trc.core.settings.ISettingsHolder;
import trc.core.settings.Setting;
import trc.core.settings.SettingsAudit;
import trc.core.settings.SettingsManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class NeoForgeClientCommands {
    private static final String CLIENT_SUFFIX = "_client";

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("trc")
                .then(Commands.argument("arguments", StringArgumentType.greedyString())
                        .executes(context -> execute(context.getSource(),
                                StringArgumentType.getString(context, "arguments")))));
    }

    private static int execute(CommandSourceStack source, String arguments) throws CommandSyntaxException {
        String input = arguments.trim();
        if (input.equals("list")) return list(source);

        if (input.startsWith("reset ")) {
            String[] parts = input.substring(6).trim().split("\\s+", 2);
            if (parts.length != 2) throw unknownCommand();
            ISettingsHolder holder = clientHolder(parts[0]);
            if (holder == null) return forward(source, "trc reset " + parts[0] + " " + parts[1]);
            Setting setting = SettingsCommand.byId(holder.getSettings(), parts[1]);
            if (setting == null) {
                source.sendFailure(SettingsCommand.unknownSetting(parts[0], parts[1]));
                return 0;
            }
            setting.reset();
            commit(holder);
            source.sendSuccess(() -> SettingsCommand.wasReset(parts[0], setting), false);
            return 1;
        }

        String[] parts = input.split("\\s+", 3);
        if (parts.length < 2) throw unknownCommand();
        String modId = parts[0];
        String settingId = parts[1];
        ISettingsHolder holder = clientHolder(modId);
        if (holder == null) return forward(source, "trc " + input);

        Setting setting = SettingsCommand.byId(holder.getSettings(), settingId);
        if (setting == null) {
            source.sendFailure(SettingsCommand.unknownSetting(modId, settingId));
            return 0;
        }
        if (parts.length == 2) {
            source.sendSuccess(() -> SettingsCommand.reading(modId, setting), false);
            return 1;
        }

        String rawValue = parts[2];
        SettingsCommand.ParsedValue value = SettingsCommand.parse(setting, rawValue);
        if (value == null) {
            source.sendFailure(SettingsCommand.badValue(setting, rawValue));
            return 0;
        }

        SettingsCommand.apply(setting, value);
        commit(holder);
        source.sendSuccess(() -> SettingsCommand.changed(modId, setting, value), false);
        return 1;
    }

    private static int list(CommandSourceStack source) {
        List<String> mods = new ArrayList<>();
        for (Map.Entry<String, ISettingsHolder> entry : SettingsManager.getSettingsManager().getRegisteredMods().entrySet()) {
            if (entry.getKey().endsWith(CLIENT_SUFFIX) && SettingsCommand.hasAnyId(entry.getValue().getSettings())) {
                mods.add(entry.getKey());
            }
        }
        mods.sort(null);

        if (mods.isEmpty()) {
            source.sendSuccess(() -> Texts.chat("trc-core.command.list.none_client", "No client mods with settings.")
                    .withStyle(ChatFormatting.GRAY), false);
        } else {
            source.sendSuccess(() -> SettingsCommand.listHeading(Texts.chat("trc-core.command.list.client", "Client mods:")), false);
            for (String modId : mods) {
                source.sendSuccess(() -> SettingsCommand.listEntry(modId, SettingsCommand.displayNameOf(modId),
                        Objects.requireNonNull(clientHolder(modId)).getSettings().size()), false);
            }
        }

        if (ClientSettingsCache.serverHasCore() && !ClientSettingsCache.sections().isEmpty()) {
            sendToServer("trc list");
        }
        return mods.size();
    }

    private static int forward(CommandSourceStack source, String command) {
        if (!ClientSettingsCache.serverHasCore()) {
            String modId = command.startsWith("trc reset ")
                    ? command.substring("trc reset ".length()).split("\\s+", 2)[0]
                    : command.substring("trc ".length()).split("\\s+", 2)[0];
            source.sendFailure(SettingsCommand.unknownMod(modId));
            return 0;
        }
        sendToServer(command);
        return 1;
    }

    private static void sendToServer(String command) {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection != null) connection.send(new ServerboundChatCommandPacket(command));
    }

    private static ISettingsHolder clientHolder(String modId) {
        if (!modId.endsWith(CLIENT_SUFFIX)) return null;
        return SettingsManager.getSettingsManager().getRegisteredMods().get(modId);
    }

    private static void commit(ISettingsHolder holder) {
        holder.onSettingsChanged();
        SettingsAudit.localChanged(holder);
        SettingsManager.getSettingsManager().markDirty(holder);
    }

    private static CommandSyntaxException unknownCommand() {
        return CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
    }

    private NeoForgeClientCommands() {}
}
