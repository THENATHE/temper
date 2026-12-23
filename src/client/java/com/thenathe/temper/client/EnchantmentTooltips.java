package com.thenathe.temper.client;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.durability.NeverWears;
import com.thenathe.temper.durability.PvpArmorWear;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoices;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
        name = described == null ? name : EnchantmentNames.rename(described, enchantment, level, name);
        if (Pinnacle.isRaised(enchantment, level)) {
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
        EnchantmentNames.ownDescription(stack, enchantment)
                .ifPresent(text -> lines.accept(INDENT.copy().append(text.copy().withStyle(ChatFormatting.DARK_GRAY))));
        if (enchantment.is(Enchantments.UNBREAKING) && NeverWears.isLevel(level) && !Curses.isBrittle(stack)) {
            String key = PvpArmorWear.concerns(stack) ? "temper.tooltip.wears_by_players" : "temper.tooltip.never_wears";
            lines.accept(INDENT.copy().append(Component.translatable(key).withStyle(ChatFormatting.BLUE)));
        }
        int maximum = enchantment.value().getMaxLevel();
        if (!isShowingProgress() || maximum <= 1 || !ItemProgress.holdsProgress(stack, enchantment)) {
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

    /** What the item has at rest goes under everything that is active, and darker. */
    public static void addResting(HolderLookup.@Nullable Provider registries, Consumer<Component> lines) {
        ItemStack stack = described;
        if (stack == null || registries == null) {
            return;
        }
        EnchantmentSwaps.resting(stack, registries).forEach((enchantment, level) -> {
            ChatFormatting color = Pinnacle.isRaised(enchantment, level) ? ChatFormatting.DARK_PURPLE : ChatFormatting.DARK_GRAY;
            String name = EnchantmentNames.full(stack, enchantment, level).getString();
            lines.accept(Component.translatable("temper.tooltip.resting", name).withStyle(color));
            addBelow(enchantment, level, lines);
        });
        if (ClientSettings.get().showKeyHint && TemperKeys.canSwap() && !EnchantmentSwaps.choices(stack, registries).isEmpty()) {
            lines.accept(Component.translatable("temper.tooltip.swap_hint", TemperKeys.swapKeyName()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    static Component names(ItemStack stack, List<Holder<Enchantment>> enchantments) {
        MutableComponent names = Component.empty();
        for (int i = 0; i < enchantments.size(); i++) {
            names.append(i == 0 ? "" : ", ").append(EnchantmentNames.of(stack, enchantments.get(i)));
        }
        return names;
    }

    public static void addHint(Consumer<Component> lines) {
        boolean wanted = ClientSettings.get().showKeyHint && TemperKeys.canShowProgress() && !isShowingProgress();
        if (wanted && described != null && !TableChoices.isBook(described) && levelsUp(described)) {
            lines.accept(Component.translatable("temper.tooltip.hint", TemperKeys.progressKeyName()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static boolean levelsUp(ItemStack stack) {
        return stack.getEnchantments().keySet().stream().anyMatch(enchantment -> ItemProgress.holdsProgress(stack, enchantment));
    }

    static boolean isShowingProgress() {
        return ClientSettings.get().alwaysShowProgress || TemperConfig.get(Settings.ALWAYS_SHOW_PROGRESS) || TemperKeys.isShowingProgress();
    }
}
