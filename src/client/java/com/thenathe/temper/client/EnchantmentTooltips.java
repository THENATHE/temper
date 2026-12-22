package com.thenathe.temper.client;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.UnbreakingRule;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.table.TableChoices;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** What Temper changes in the list of enchantments in an item's tooltip. */
public final class EnchantmentTooltips {
    private static final Component INDENT = Component.literal("  ");

    /** The item whose tooltip is being put together; the enchantment list itself isn't told. */
    private static @Nullable ItemStack described;

    private EnchantmentTooltips() {
    }

    public static void describe(ItemStack stack, Runnable tooltip) {
        ItemStack before = described;
        described = stack;
        try {
            tooltip.run();
        } finally {
            described = before;
        }
    }

    /** @param name what the game would call the enchantment, level included */
    public static Component name(Component name, Holder<Enchantment> enchantment, int level) {
        if (level > enchantment.value().getMaxLevel()) {
            return name.copy().withStyle(ChatFormatting.LIGHT_PURPLE);
        }
        boolean onBook = described != null && TableChoices.isBook(described);
        if (onBook && level == 1 && !enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS)) {
            ChatFormatting color = enchantment.is(EnchantmentTags.CURSE) ? ChatFormatting.RED : ChatFormatting.GRAY;
            return enchantment.value().description().copy().withStyle(color);
        }
        return name;
    }

    /** Lines that go right below one enchantment. */
    public static void addBelow(Holder<Enchantment> enchantment, int level, Consumer<Component> lines) {
        ItemStack stack = described;
        if (stack == null || TableChoices.isBook(stack) || level <= 0) {
            return;
        }
        if (enchantment.is(Enchantments.UNBREAKING) && level >= UnbreakingRule.MAX_LEVEL
                && TemperConfig.get(Settings.DURABILITY_REWORK) && TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS)) {
            lines.accept(INDENT.copy().append(Component.translatable("temper.tooltip.never_wears").withStyle(ChatFormatting.BLUE)));
        }
        int maximum = enchantment.value().getMaxLevel();
        if (!isShowingProgress() || maximum <= 1 || !ItemProgress.levelsThroughUse(stack, enchantment)) {
            return;
        }
        int width = ClientSettings.get().progressBarWidth();
        if (level >= maximum) {
            lines.accept(line(width, 1.0F, Component.translatable("temper.tooltip.maximum")));
            return;
        }
        int points = enchantment.unwrapKey().map(ItemProgress.get(stack)::of).orElse(0);
        int needed = ItemProgress.pointsNeeded(stack, enchantment, level + 1);
        lines.accept(line(width, (float) points / needed, Component.literal(points + " / " + needed)));
    }

    private static Component line(int width, float progress, Component label) {
        return INDENT.copy().append(TooltipGlyphs.bar(width, progress)).append(" ").append(label.copy().withStyle(ChatFormatting.DARK_GRAY));
    }

    public static void addHint(Consumer<Component> lines) {
        boolean wanted = ClientSettings.get().showKeyHint && ProgressKey.isBound() && !isShowingProgress();
        if (wanted && described != null && !TableChoices.isBook(described) && !described.is(TemperTags.STARTS_AT_MAXIMUM) && described.isEnchanted()) {
            lines.accept(Component.translatable("temper.tooltip.hint", ProgressKey.name()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    static boolean isShowingProgress() {
        return ClientSettings.get().alwaysShowProgress || ProgressKey.isHeld();
    }
}
