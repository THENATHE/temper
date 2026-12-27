package com.thenathe.temper.client;

import com.thenathe.temper.EnchantmentDescriptions;
import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.compat.AttachedElytra;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.durability.NeverWears;
import com.thenathe.temper.durability.PvpArmorWear;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoices;
import com.thenathe.temper.trading.UnidentifiedBooks;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** What Temper changes in the list of enchantments in an item's tooltip. */
public final class EnchantmentTooltips {
    private static final Component INDENT = Component.literal("  ");
    private static final int DESCRIPTION_COLOR = 0x9A9AA6;
    /** Where the game breaks the lines of a tooltip. */
    private static final int TOOLTIP_WIDTH = 170;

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
            return withStarIfItFits(name.copy().withStyle(ChatFormatting.LIGHT_PURPLE), described, enchantment, level);
        }
        boolean onBook = described != null && TableChoices.isBook(described);
        if (onBook && level == 1 && !enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS)) {
            ChatFormatting color = enchantment.is(EnchantmentTags.CURSE) ? ChatFormatting.RED : ChatFormatting.GRAY;
            return enchantment.value().description().copy().withStyle(color);
        }
        return withStarIfItFits(name, described, enchantment, level);
    }

    /** A long name would leave the star alone on the next line of the tooltip, so that one goes without. */
    private static Component withStarIfItFits(Component name, @Nullable ItemStack stack, Holder<Enchantment> enchantment, int level) {
        Component starred = withStar(name, stack, enchantment, level);
        return Minecraft.getInstance().font.width(starred) <= TOOLTIP_WIDTH ? starred : name;
    }

    /** Adds the star of one that is at its maximum, or above it. Books and curses have nowhere to go, so they get none. */
    static Component withStar(Component name, @Nullable ItemStack stack, Holder<Enchantment> enchantment, int level) {
        boolean hasStar = stack != null && !TableChoices.isBook(stack) && ClientSettings.get().maximumStars
                && level >= enchantment.value().getMaxLevel() && !enchantment.is(EnchantmentTags.CURSE)
                && !DisabledEnchantments.isDisabled(enchantment);
        return hasStar ? Component.empty().append(name).append(" ").append(TooltipGlyphs.star(Pinnacle.isRaised(enchantment, level))) : name;
    }

    /** Lines that go right below one enchantment. */
    public static void addBelow(Holder<Enchantment> enchantment, int level, Consumer<Component> lines) {
        boolean neverWears = described != null && !TableChoices.isBook(described) && enchantment.is(Enchantments.UNBREAKING)
                && NeverWears.isLevel(level) && !Curses.isBrittle(described);
        addBelow(enchantment, level, true, neverWears, lines);
    }

    /**
     * @param working    false for one that is switched off or at rest
     * @param neverWears whether to say that instead of what the enchantment does
     */
    private static void addBelow(Holder<Enchantment> enchantment, int level, boolean working, boolean neverWears, Consumer<Component> lines) {
        ItemStack stack = described;
        if (stack == null || level <= 0) {
            return;
        }
        boolean onBook = TableChoices.isBook(stack);
        if (!neverWears && ClientSettings.get().disabledDescriptions().explains(isShowingDescriptions(), working)) {
            descriptions(stack, enchantment, level).forEach(text -> wrap(text).forEach(line -> lines.accept(INDENT.copy().append(line))));
        }
        if (onBook) {
            return;
        }
        if (neverWears) {
            String key = PvpArmorWear.concerns(stack) ? "temper.tooltip.wears_by_players" : "temper.tooltip.never_wears";
            lines.accept(INDENT.copy().append(Component.translatable(key).withStyle(ChatFormatting.BLUE)));
        }
        if (!isShowingProgress() || !ItemProgress.canProgress(stack, enchantment, level)) {
            return;
        }
        int width = ClientSettings.get().progressBarWidth();
        int points = enchantment.unwrapKey().map(ItemProgress.get(stack)::of).orElse(0);
        int needed = ItemProgress.pointsNeeded(stack, enchantment, level + 1);
        lines.accept(line(width, (float) points / needed, Component.literal(points + " / " + needed)));
    }

    /** What to say about an enchantment, on request. For one under another name that includes what it really is. */
    static List<Component> descriptions(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        return isShowingDescriptions() ? explanation(stack, enchantment, level) : List.of();
    }

    /** The same, whether or not descriptions are showing. */
    static List<Component> explanation(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        return EnchantmentNames.ownDescription(stack, enchantment).map(List::of)
                .orElseGet(() -> EnchantmentDescriptions.of(stack, enchantment, level));
    }

    /** The game would break long lines too, but without the indent. */
    private static List<Component> wrap(Component description) {
        Font font = Minecraft.getInstance().font;
        return font.getSplitter().splitLines(description, TOOLTIP_WIDTH - font.width(INDENT), Style.EMPTY).stream()
                .<Component>map(line -> Component.literal(line.getString(Integer.MAX_VALUE)).withColor(DESCRIPTION_COLOR)).toList();
    }

    private static Component line(int width, float progress, Component label) {
        return INDENT.copy().append(TooltipGlyphs.bar(width, progress)).append(" ").append(label.copy().withStyle(ChatFormatting.DARK_GRAY));
    }

    /** What the item has at rest or switched off goes under everything that is active, and darker. */
    public static void addResting(HolderLookup.@Nullable Provider registries, Consumer<Component> lines) {
        ItemStack stack = described;
        if (stack == null || registries == null) {
            return;
        }
        addInactive(stack, registries, lines);
        if (ClientSettings.get().showKeyHint && TemperKeys.canSwap() && !EnchantmentSwaps.choices(stack, registries).isEmpty()) {
            lines.accept(Component.translatable("temper.tooltip.swap_hint", TemperKeys.swapKeyName()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void addInactive(ItemStack stack, HolderLookup.Provider registries, Consumer<Component> lines) {
        Set<Holder<Enchantment>> switchedOff = EnchantmentSwaps.switchedOff(stack, registries).keySet();
        EnchantmentSwaps.resting(stack, registries).forEach((enchantment, level) -> {
            ChatFormatting color = Pinnacle.isRaised(enchantment, level) ? ChatFormatting.DARK_PURPLE : ChatFormatting.DARK_GRAY;
            String name = EnchantmentNames.full(stack, enchantment, level).getString();
            String key = switchedOff.contains(enchantment) ? "temper.tooltip.switched_off" : "temper.tooltip.resting";
            Component line = Component.translatable(key, name).withStyle(color);
            lines.accept(withStarIfItFits(line, stack, enchantment, level));
            addBelow(enchantment, level, false, false, lines);
        });
    }

    /**
     * What an elytra joined to a chestplate has, in the same form as the chestplate's own. Its Unbreaking doesn't say that
     * it never wears out, because here that would be read as the chestplate's.
     */
    static void addAllOf(ItemStack elytra, HolderLookup.Provider registries, Consumer<Component> lines) {
        describe(elytra, () -> {
            for (Holder<Enchantment> enchantment : EnchantmentOrder.inTooltips(registries)) {
                int level = elytra.getEnchantments().getLevel(enchantment);
                if (level > 0) {
                    lines.accept(name(Enchantment.getFullname(enchantment, level), enchantment, level));
                    addBelow(enchantment, level, true, false, lines);
                }
            }
            addInactive(elytra, registries, lines);
        });
    }

    static Component names(ItemStack stack, List<Holder<Enchantment>> enchantments) {
        MutableComponent names = Component.empty();
        for (int i = 0; i < enchantments.size(); i++) {
            names.append(i == 0 ? "" : ", ").append(EnchantmentNames.of(stack, enchantments.get(i)));
        }
        return names;
    }

    public static void addHint(HolderLookup.@Nullable Provider registries, Consumer<Component> lines) {
        if (described == null || !ClientSettings.get().showKeyHint) {
            return;
        }
        ItemStack elytra = registries == null ? ItemStack.EMPTY : AttachedElytra.read(described, registries);
        boolean progress = TemperKeys.canShowProgress() && !isShowingProgress() && !TableChoices.isBook(described)
                && (levelsUp(described) || levelsUp(elytra));
        boolean descriptions = mayHintAtDescriptions() && (hasEnchantments(described) || hasEnchantments(elytra));
        if (progress && descriptions) {
            lines.accept(hint("temper.tooltip.hint_both", TemperKeys.progressKeyName(), TemperKeys.descriptionsKeyName()));
        } else if (progress) {
            lines.accept(hint("temper.tooltip.hint", TemperKeys.progressKeyName()));
        } else if (descriptions) {
            lines.accept(descriptionsHint());
        }
    }

    static boolean mayHintAtDescriptions() {
        return ClientSettings.get().showKeyHint && TemperKeys.canShowDescriptions() && !isShowingDescriptions();
    }

    static Component descriptionsHint() {
        return hint("temper.tooltip.hint_descriptions", TemperKeys.descriptionsKeyName());
    }

    private static Component hint(String key, Object... keyNames) {
        return Component.translatable(key, keyNames).withStyle(ChatFormatting.DARK_GRAY);
    }

    private static boolean hasEnchantments(ItemStack stack) {
        return !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty() && !UnidentifiedBooks.isUnidentified(stack);
    }

    private static boolean levelsUp(ItemStack stack) {
        return stack.getEnchantments().entrySet().stream()
                .anyMatch(entry -> ItemProgress.canProgress(stack, entry.getKey(), entry.getIntValue()));
    }

    /** The key shows them, or hides them for players who would rather have them there all the time. */
    static boolean isShowingDescriptions() {
        return ClientSettings.get().alwaysShowDescriptions != TemperKeys.isHoldingDescriptions();
    }

    static boolean isShowingProgress() {
        return ClientSettings.get().alwaysShowProgress || TemperConfig.get(Settings.ALWAYS_SHOW_PROGRESS) || TemperKeys.isShowingProgress();
    }
}
