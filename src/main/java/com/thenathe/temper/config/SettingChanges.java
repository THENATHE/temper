package com.thenathe.temper.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.thenathe.temper.advancement.HiddenAdvancements;
import com.thenathe.temper.command.TemperCommand;
import com.thenathe.temper.network.TemperNetworking;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The one way settings change while a world runs, for the command and for the settings screen. */
public final class SettingChanges {
    /** So that a player who turned over a whole page isn't buried in chat. */
    private static final int MOST_LINES = 5;

    private SettingChanges() {
    }

    /** Whoever may use the command may use the screen. */
    public static boolean mayChange(ServerPlayer player) {
        return TemperCommand.REQUIREMENT.test(player.createCommandSourceStack());
    }

    /** @throws JsonParseException with the reason, and nothing changed, if the value makes no sense */
    public static <T> void apply(CommandSourceStack source, Setting<T> setting, String text) {
        TemperConfig.change(setting, setting.parse(text));
        announce(source, List.of(setting));
    }

    /**
     * Settings with their new values. Those this version doesn't have are passed over.
     *
     * @throws JsonParseException with the reason, and nothing changed, if any of the values makes no sense
     */
    public static void apply(CommandSourceStack source, JsonObject changes) {
        SettingValues changed = TemperConfig.saved();
        List<Setting<?>> settings = new ArrayList<>();
        for (Map.Entry<String, JsonElement> change : changes.entrySet()) {
            Setting<?> setting = Settings.byKey(change.getKey());
            if (setting != null) {
                try {
                    changed = changed.parsing(setting, change.getValue().toString());
                } catch (JsonParseException problem) {
                    throw new JsonParseException(setting.key() + ": " + problem.getMessage());
                }
                settings.add(setting);
            }
        }
        if (!settings.isEmpty()) {
            TemperConfig.changeAll(changed, settings);
            announce(source, settings);
        }
    }

    private static void announce(CommandSourceStack source, List<Setting<?>> settings) {
        tellPlayers(source.getServer());
        settings.stream().limit(MOST_LINES).forEach(setting -> source.sendSuccess(() -> describe(setting), true));
        int more = settings.size() - MOST_LINES;
        if (more > 0) {
            source.sendSuccess(() -> Component.translatable("commands.temper.settings.more", more), true);
        }
        UnknownNames.problems().stream()
                .filter(problem -> settings.stream().anyMatch(setting -> problem.startsWith(setting.key() + ":")))
                .forEach(problem -> source.sendSuccess(() -> Component.literal(problem).withStyle(ChatFormatting.YELLOW), false));
    }

    /** Everything that has to hear about new settings. */
    public static void tellPlayers(MinecraftServer server) {
        TemperNetworking.sendSettingsToAll(server);
        HiddenAdvancements.refresh(server);
    }

    public static MutableComponent describe(Setting<?> setting) {
        Component value = Component.literal(TemperConfig.saved().describe(setting)).withStyle(ChatFormatting.GREEN);
        MutableComponent line = Component.translatable("commands.temper.setting", setting.key(), value);
        if (TemperConfig.isWaiting(setting)) {
            line.append(" ").append(Component.translatable("commands.temper.waiting").withStyle(ChatFormatting.YELLOW));
        }
        return line;
    }
}
