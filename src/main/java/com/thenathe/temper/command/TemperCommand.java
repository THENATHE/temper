package com.thenathe.temper.command;

import com.google.gson.JsonParseException;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.thenathe.temper.Temper;
import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.SettingChanges;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.config.UnknownNames;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** {@code /temper}: shows, changes and reloads the settings, and improves held items. For operators. */
public final class TemperCommand {
    /** Who may use the command, and with it change the settings. */
    public static final Predicate<CommandSourceStack> REQUIREMENT = Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);

    private static final DynamicCommandExceptionType BAD_VALUE =
            new DynamicCommandExceptionType(reason -> Component.translatable("commands.temper.set.invalid", String.valueOf(reason)));
    private static final DynamicCommandExceptionType NO_SUCH_SETTING =
            new DynamicCommandExceptionType(name -> Component.translatable("commands.temper.settings.unknown", String.valueOf(name)));
    private static final SimpleCommandExceptionType UNREADABLE =
            new SimpleCommandExceptionType(Component.translatable("commands.temper.reload.failed"));
    private static final SimpleCommandExceptionType NOTHING_ENCHANTED =
            new SimpleCommandExceptionType(Component.translatable("commands.temper.progress.failed"));

    private static final SimpleCommandExceptionType NOTHING_HELD =
            new SimpleCommandExceptionType(Component.translatable("commands.temper.max.failed"));
    private static final SimpleCommandExceptionType NOTHING_TO_RAISE =
            new SimpleCommandExceptionType(Component.translatable("commands.temper.pinnacle.nothing"));
    private static final DynamicCommandExceptionType NOT_RAISED =
            new DynamicCommandExceptionType(enchantment -> Component.translatable("commands.temper.pinnacle.failed", (Component) enchantment));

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
        // Without suggestions, so that names from earlier versions work but nobody is pointed to them.
        settings.then(Commands.argument("former_name", StringArgument.word())
                .executes(context -> show(context.getSource(), byFormerName(context)))
                .then(Commands.argument("value", StringArgument.greedyString())
                        .executes(context -> change(context.getSource(), byFormerName(context), StringArgument.getString(context, "value")))));
        dispatcher.register(Commands.literal("temper")
                .requires(REQUIREMENT)
                .then(settings)
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                .then(Commands.literal("max")
                        .executes(context -> maximize(context.getSource(), self(context), false))
                        .then(Commands.literal("full")
                                .executes(context -> maximize(context.getSource(), self(context), true))
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(context -> maximize(context.getSource(), targets(context), true))))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(context -> maximize(context.getSource(), targets(context), false))))
                .then(Commands.literal("pinnacle")
                        .executes(context -> raise(context.getSource(), self(context), Optional.empty()))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(context -> raise(context.getSource(), targets(context), Optional.empty()))
                                .then(Commands.argument("enchantment", ResourceArgument.resource(Registries.ENCHANTMENT))
                                        .executes(context -> raise(context.getSource(), targets(context),
                                                Optional.of(ResourceArgument.getEnchantment(context, "enchantment")))))))
                .then(Commands.literal("progress")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("points", IntegerArgument.integer(1)).executes(TemperCommand::addProgress)))));
    }

    private static Setting<?> byFormerName(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgument.getString(context, "former_name");
        Setting<?> setting = Settings.byKey(name);
        if (setting == null) {
            throw NO_SUCH_SETTING.create(name);
        }
        return setting;
    }

    private static int list(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("commands.temper.settings"), false);
        Settings.ALL.forEach(setting -> show(source, setting));
        return Settings.ALL.size();
    }

    private static int show(CommandSourceStack source, Setting<?> setting) {
        source.sendSuccess(() -> SettingChanges.describe(setting), false);
        return 1;
    }

    private static <T> int change(CommandSourceStack source, Setting<T> setting, String text) throws CommandSyntaxException {
        try {
            SettingChanges.apply(source, setting, text);
        } catch (JsonParseException problem) {
            throw BAD_VALUE.create(problem.getMessage());
        }
        return 1;
    }

    private static int reload(CommandSourceStack source) throws CommandSyntaxException {
        if (!TemperConfig.reload()) {
            throw UNREADABLE.create();
        }
        SettingChanges.tellPlayers(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.temper.reload"), true);
        Settings.ALL.stream().filter(TemperConfig::isWaiting).forEach(setting -> show(source, setting));
        TemperConfig.problems().forEach(problem -> warn(source, problem));
        for (String problem : UnknownNames.problems()) {
            Temper.LOGGER.warn("config/temper.json: {}", problem);
            warn(source, problem);
        }
        return 1;
    }

    private static void warn(CommandSourceStack source, String problem) {
        source.sendSuccess(() -> Component.literal(problem).withStyle(ChatFormatting.YELLOW), false);
    }

    private static Collection<? extends Entity> self(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return List.of(context.getSource().getEntityOrException());
    }

    private static Collection<? extends Entity> targets(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return EntityArgument.getEntities(context, "targets");
    }

    private static List<ItemStack> heldBy(Collection<? extends Entity> targets) {
        return targets.stream().filter(LivingEntity.class::isInstance).map(entity -> ((LivingEntity) entity).getMainHandItem()).toList();
    }

    private static boolean isEnchanted(ItemStack stack) {
        return stack.isEnchanted() || stack.has(TemperComponents.RESTING_ENCHANTMENTS);
    }

    /** @param full whether to add what the item still needs for a pinnacle upgrade, so that it doesn't have to be enchanted yet */
    private static int maximize(CommandSourceStack source, Collection<? extends Entity> targets, boolean full) throws CommandSyntaxException {
        int items = 0;
        for (ItemStack stack : heldBy(targets)) {
            if (full && Pinnacle.canBeFinished(stack)) {
                Pinnacle.finish(stack, source.getLevel().registryAccess());
                items++;
            } else if (isEnchanted(stack)) {
                ItemProgress.maximize(stack, source.getLevel().registryAccess());
                items++;
            }
        }
        if (items == 0) {
            throw full ? NOTHING_HELD.create() : NOTHING_ENCHANTED.create();
        }
        int changed = items;
        source.sendSuccess(() -> Component.translatable(full ? "commands.temper.max.full" : "commands.temper.max", changed), true);
        return changed;
    }

    private static int raise(CommandSourceStack source, Collection<? extends Entity> targets, Optional<Holder<Enchantment>> wanted)
            throws CommandSyntaxException {
        int raised = 0;
        boolean anyEnchanted = false;
        for (ItemStack stack : heldBy(targets)) {
            if (!isEnchanted(stack)) {
                continue;
            }
            anyEnchanted = true;
            Optional<ItemProgress.LevelUp> result = Pinnacle.raise(stack, wanted, source.getLevel().registryAccess(), source.getLevel().getRandom());
            if (result.isPresent()) {
                Component name = EnchantmentNames.full(stack, result.get().enchantment(), result.get().level());
                source.sendSuccess(() -> Component.translatable("commands.temper.pinnacle", stack.getDisplayName(), name), true);
                raised++;
            }
        }
        if (!anyEnchanted) {
            throw NOTHING_ENCHANTED.create();
        }
        if (raised == 0) {
            throw wanted.isPresent() ? NOT_RAISED.create(EnchantmentNames.of(heldBy(targets).getFirst(), wanted.get())) : NOTHING_TO_RAISE.create();
        }
        return raised;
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
