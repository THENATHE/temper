package com.thenathe.temper.client;

import com.thenathe.temper.EnchantmentDescriptions;
import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.CursePurchase;
import com.thenathe.temper.station.CurseCleanser;
import com.thenathe.temper.swapping.RestingEnchantments;
import com.thenathe.temper.table.BookFeeding;
import com.thenathe.temper.table.TableChoice;
import com.thenathe.temper.table.TableChoice.Status;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/** One enchantment in the table's list, with what it takes to get it. */
final class TableChoiceButton extends Button {
    static final int WIDTH = 122;
    static final int HEIGHT = 16;

    private static final Identifier ROW = Temper.id("enchanting_table/row");
    private static final Identifier ROW_HOVERED = Temper.id("enchanting_table/row_hovered");
    private static final Identifier ROW_DISABLED = Temper.id("enchanting_table/row_disabled");
    private static final Identifier BOOKS_ICON = Temper.id("enchanting_table/books");
    private static final Identifier LEVELS_ICON = Temper.id("enchanting_table/levels");
    private static final FontDescription UNREADABLE = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));

    private static final int NAME_COLOR = 0xFFF2E9FF;
    private static final int DISABLED_NAME_COLOR = 0xFF9A90A8;
    static final int CURSE_COLOR = 0xFFFF6B6B;
    private static final int BOOKS_COLOR = 0xFFFFC94D;
    private static final int LEVELS_COLOR = 0xFF80FF20;
    private static final int SHORT_COLOR = 0xFFFF6060;
    private static final int DIMMED_COLOR = 0xFF7B7388;
    private static final int ICON_SIZE = 7;
    private static final int TEXT_Y = 4;
    private static final int GAP = 3;
    static final int TEXT_X = GAP + 1;

    private final TableChoice choice;
    private final int booksPresent;
    private final boolean cursed;
    private final Supplier<Component> explanation;
    private boolean explainsEnchantment;

    /** @param curses those one of which comes with the enchantment, if this is a bargain */
    TableChoiceButton(ItemStack item, TableChoice choice, int booksPresent, boolean transferring, OnPress onPress,
            List<Holder<Enchantment>> curses) {
        super(0, 0, WIDTH, HEIGHT, name(item, choice), onPress, DEFAULT_NARRATION);
        this.choice = choice;
        this.booksPresent = booksPresent;
        this.active = choice.isReady();
        this.cursed = !curses.isEmpty() && !isOnItem(choice) && choice.status() != Status.LOCKED;
        this.explanation = () -> {
            Component explanation = explain(item, choice, booksPresent, transferring);
            if (!cursed) {
                return explanation;
            }
            Component warning = Component.translatable("temper.table.bargain.warning", EnchantmentTooltips.names(item, curses))
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
            return CommonComponents.joinLines(explanation, warning);
        };
        updateTooltip();
    }

    private void updateTooltip() {
        explainsEnchantment = EnchantmentTooltips.isShowingDescriptions();
        setTooltip(Tooltip.create(explanation.get()));
    }

    private static Component name(ItemStack item, TableChoice choice) {
        MutableComponent name = EnchantmentNames.of(item, choice.enchantment()).copy();
        if (choice.status() == Status.LOCKED) {
            return name.withStyle(style -> style.withFont(UNREADABLE));
        }
        int level = EnchantmentNames.levelOn(item, choice.enchantment());
        return level == 0 ? name : EnchantmentTooltips.withStar(name, item, choice.enchantment(), level);
    }

    private static Component explain(ItemStack item, TableChoice choice, int booksPresent, boolean transferring) {
        List<Component> lines = new ArrayList<>();
        Component name = EnchantmentNames.of(item, choice.enchantment());
        if (choice.status() == Status.LOCKED) {
            lines.add(Component.literal(beginningOf(name.getString())).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("temper.table.locked").withStyle(ChatFormatting.RED));
            return CommonComponents.joinLines(lines);
        }
        boolean curseForSale = isCurseForSale(item, choice);
        lines.add(name.copy().withStyle(curseForSale ? ChatFormatting.RED : ChatFormatting.WHITE));
        if (curseForSale) {
            lines.addAll(curseTerms(item, choice.enchantment()));
        } else {
            int level = EnchantmentNames.levelOn(item, choice.enchantment());
            EnchantmentTooltips.descriptions(item, choice.enchantment(), level)
                    .forEach(text -> lines.add(text.copy().withStyle(ChatFormatting.GRAY)));
        }
        switch (choice.status()) {
            case APPLIED -> lines.add(Component.translatable("temper.table.applied").withStyle(ChatFormatting.GRAY));
            case RESTING -> lines.add(Component.translatable(isSwitchedOff(item, choice.enchantment()) ? "temper.table.switched_off" : "temper.table.resting")
                    .withStyle(ChatFormatting.GRAY));
            case CONFLICTING -> lines.add(Component.translatable("temper.table.conflict", EnchantmentTooltips.names(item, choice.conflicts())).withStyle(ChatFormatting.RED));
            case NEEDS_PAYMENT -> lines.add(Component.translatable("temper.table.needs_payment").withStyle(ChatFormatting.RED));
            case RAISED -> lines.add(Component.translatable("temper.table.raised").withStyle(ChatFormatting.RED));
            case CURSED_TARGET -> lines.add(Component.translatable("temper.table.cursed_target").withStyle(ChatFormatting.RED));
            case FEEDS -> lines.add(Component.translatable("temper.table.feeds", BookFeeding.percent(choice.enchantment())).withStyle(ChatFormatting.GRAY));
            default -> {
            }
        }
        if (choice.status() != Status.CONFLICTING && !isOnItem(choice) && !choice.conflicts().isEmpty()) {
            lines.add(Component.translatable("temper.table.will_rest", EnchantmentTooltips.names(item, choice.conflicts())).withStyle(ChatFormatting.YELLOW));
        }
        if (!isOnItem(choice)) {
            if (choice.books() > 0) {
                lines.add(Component.translatable("temper.table.books_needed", choice.books(), booksPresent)
                        .withStyle(booksPresent >= choice.books() ? ChatFormatting.GRAY : ChatFormatting.RED));
            }
            if (choice.levels() > 0) {
                lines.add(levelsNeeded(choice.levels(), transferring)
                        .withStyle(choice.status() == Status.NEEDS_LEVELS ? ChatFormatting.RED : ChatFormatting.GRAY));
            }
        }
        if (!curseForSale && EnchantmentTooltips.mayHintAtDescriptions()) {
            lines.add(EnchantmentTooltips.descriptionsHint());
        }
        return CommonComponents.joinLines(lines);
    }

    private static boolean isSwitchedOff(ItemStack item, Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().filter(RestingEnchantments.on(item)::isSwitchedOff).isPresent();
    }

    static boolean isCurseForSale(ItemStack item, TableChoice choice) {
        return CursePurchase.sells(item, choice.enchantment()) && !isOnItem(choice);
    }

    /** Always in full, without a key to hold: nobody should buy a curse without having read what it does. */
    private static List<Component> curseTerms(ItemStack item, Holder<Enchantment> curse) {
        List<Component> lines = new ArrayList<>(EnchantmentDescriptions.of(item, curse, 0));
        lines.add(Component.translatable("temper.table.curse.alone").withStyle(ChatFormatting.GRAY));
        if (TemperConfig.get(Settings.PINNACLE)) {
            lines.add(Component.translatable("temper.table.curse.upgrades").withStyle(ChatFormatting.GRAY));
        }
        if (CurseCleanser.isOn()) {
            lines.add(Component.translatable("temper.table.bargain.lifting").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    /** Only buying takes lapis lazuli as well. */
    private static MutableComponent levelsNeeded(int levels, boolean transferring) {
        String key = transferring ? "temper.table.transfer_level" : "temper.table.level_needed";
        String keyForMore = transferring ? "temper.table.transfer_levels" : "temper.table.levels_needed";
        return Component.translatable(levels == 1 ? key : keyForMore, levels);
    }

    private static boolean isOnItem(TableChoice choice) {
        return choice.status() == Status.APPLIED || choice.status() == Status.RESTING;
    }

    /** Enough of the name to know what to look for, but not all of it. */
    private static String beginningOf(String name) {
        return name.substring(0, Math.ceilDiv(name.length() * 2, 3)).stripTrailing() + "...";
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        // The table makes its own sound once the server agrees.
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        if (explainsEnchantment != EnchantmentTooltips.isShowingDescriptions()) {
            updateTooltip();
        }
        Font font = Minecraft.getInstance().font;
        Identifier background = !active ? ROW_DISABLED : isHighlighted() ? ROW_HOVERED : ROW;
        graphics.blitSprite(GuiPipeline.TEXTURED, background, getX(), getY(), width, height);
        if (cursed) {
            graphics.outline(getX(), getY(), width, height, CURSE_COLOR);
        }

        int right = getX() + width - GAP;
        if (choice.status() == Status.CONFLICTING) {
            right = drawCost(graphics, font, right, "!", null, SHORT_COLOR);
        } else if (choice.status() == Status.FEEDS) {
            right = drawCost(graphics, font, right, "+" + BookFeeding.percent(choice.enchantment()) + "%", null, LEVELS_COLOR);
        } else if (choice.status() != Status.LOCKED) {
            boolean dimmed = isOnItem(choice);
            if (choice.levels() > 0) {
                int color = dimmed ? DIMMED_COLOR : choice.status() == Status.NEEDS_LEVELS ? SHORT_COLOR : LEVELS_COLOR;
                right = drawCost(graphics, font, right, String.valueOf(choice.levels()), LEVELS_ICON, color);
            }
            if (choice.books() > 0) {
                int color = dimmed ? DIMMED_COLOR : booksPresent < choice.books() ? SHORT_COLOR : BOOKS_COLOR;
                right = drawCost(graphics, font, right, String.valueOf(choice.books()), BOOKS_ICON, color);
            }
        }

        int left = getX() + TEXT_X;
        // One pixel from the costs is enough for a long name.
        graphics.enableScissor(left, getY(), right + GAP - 1, getY() + height);
        graphics.text(font, getMessage(), left, getY() + TEXT_Y, nameColor(), active);
        graphics.disableScissor();
    }

    private int nameColor() {
        if (choice.enchantment().is(EnchantmentTags.CURSE)) {
            return CURSE_COLOR;
        }
        return active ? NAME_COLOR : DISABLED_NAME_COLOR;
    }

    /** Draws a cost that ends at {@code right} and returns where the next one may end. */
    private int drawCost(GuiGraphicsExtractor graphics, Font font, int right, String text, @Nullable Identifier icon, int color) {
        if (icon != null) {
            right -= ICON_SIZE;
            graphics.blitSprite(GuiPipeline.TEXTURED, icon, right, getY() + TEXT_Y, ICON_SIZE, ICON_SIZE);
            right -= 1;
        }
        right -= font.width(text);
        graphics.text(font, text, right, getY() + TEXT_Y, color, true);
        return right - GAP;
    }
}
