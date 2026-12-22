package com.thenathe.temper.command;

import com.google.gson.JsonParseException;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.network.TemperNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** {@code /temper}: shows, changes and reloads the settings, and gives held items progress. For operators. */
public final class TemperCommand {
    private static final DynamicCommandExceptionType BAD_VALUE =
            new DynamicCommandExceptionType(reason -> Component.translatable("commands.temper.set.invalid", String.valueOf(reason)));
    private static final SimpleCommandExceptionType UNREADABLE =
            new SimpleCommandExceptionType(Component.translatable("commands.temper.reload.failed"));
    private static final SimpleCommandExceptionType NOTHING_ENCHANTED =
            new SimpleCommandExceptionType(Component.translatable("commands.temper.progress.failed"));

    private TemperCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> settings = Commands.literal("settings").executes(context -> list(context.getSource()));
        for (Setting<?> setting : Settings.ALL) {
            LiteralArgumentBuilder<CommandSourceStack> named = Commands.literal(setting.key())
                    .executes(context -> show(context.getSource(), setting))
                    .then(Commands.argument("value", StringArgument.greedyString())
                            .executes(context -> change(context.getSource(), setting, StringArgument.getString(context, "value"))));
            // The usual values are offered as words of their own.
            for (String example : setting.examples()) {
                named.then(Commands.literal(example).executes(context -> change(context.getSource(), setting, example)));
            }
            settings.then(named);
        }
        dispatcher.register(Commands.literal("temper")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(settings)
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                .then(Commands.literal("progress")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("points", IntegerArgument.integer(1)).executes(TemperCommand::addProgress)))));
    }

    private static int list(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("commands.temper.settings"), false);
        Settings.ALL.forEach(setting -> show(source, setting));
        return Settings.ALL.size();
    }

    private static int show(CommandSourceStack source, Setting<?> setting) {
        source.sendSuccess(() -> describe(setting), false);
        return 1;
    }

    private static MutableComponent describe(Setting<?> setting) {
        Component value = Component.literal(TemperConfig.saved().describe(setting)).withStyle(ChatFormatting.GREEN);
        MutableComponent line = Component.translatable("commands.temper.setting", setting.key(), value);
        if (TemperConfig.isWaiting(setting)) {
            line.append(" ").append(Component.translatable("commands.temper.waiting").withStyle(ChatFormatting.YELLOW));
        }
        return line;
    }

    private static <T> int change(CommandSourceStack source, Setting<T> setting, String text) throws CommandSyntaxException {
        try {
            TemperConfig.change(setting, setting.parse(text));
        } catch (JsonParseException problem) {
            throw BAD_VALUE.create(problem.getMessage());
        }
        TemperNetworking.sendSettingsToAll(source.getServer());
        source.sendSuccess(() -> describe(setting), true);
        return 1;
    }

    private static int reload(CommandSourceStack source) throws CommandSyntaxException {
        if (!TemperConfig.reload()) {
            throw UNREADABLE.create();
        }
        TemperNetworking.sendSettingsToAll(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.temper.reload"), true);
        Settings.ALL.stream().filter(TemperConfig::isWaiting).forEach(setting -> show(source, setting));
        return 1;
    }

    private static int addProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int points = IntegerArgument.getInteger(context, "points");
        int items = 0;
        for (Entity entity : EntityArgument.getEntities(context, "targets")) {
            if (entity instanceof LivingEntity living && living.getMainHandItem().isEnchanted()) {
                ItemProgress.add(living.getMainHandItem(), points);
                items++;
            }
        }
        if (items == 0) {
            throw NOTHING_ENCHANTED.create();
        }
        int changed = items;
        context.getSource().sendSuccess(() -> Component.translatable("commands.temper.progress", points, changed), true);
        return changed;
    }
}
