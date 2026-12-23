package com.thenathe.temper.client;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/** Below the table's slots: buys what is chosen next for less, along with a random curse. */
final class BargainButton extends Button {
    private static final int WIDTH = 40;
    private static final int HEIGHT = 12;
    private static final int TEXT_Y = 2;
    private static final int EXPLANATION_WIDTH = 230;

    private static final int ON_FILL = 0xFF7A1C1C;
    private static final int ON_TEXT = 0xFFFFD0D0;
    private static final int OFF_FILL = 0xFF55505C;
    private static final int OFF_FILL_HOVERED = 0xFF6B6474;
    private static final int OFF_TEXT = 0xFFFF9A9A;
    private static final int UNAVAILABLE_FILL = 0xFFA0A0A0;
    private static final int UNAVAILABLE_TEXT = 0xFF707070;
    private static final int BORDER = 0xFF2A2530;
    private static final int ON_BORDER = 0xFFFF6B6B;

    private boolean on;
    private @Nullable List<Holder<Enchantment>> curses;
    private Component explanation = CommonComponents.EMPTY;

    BargainButton(int x, int y, OnPress onPress) {
        super(x, y, WIDTH, HEIGHT, Component.translatable("temper.table.bargain"), onPress, DEFAULT_NARRATION);
    }

    void update(TemperTableMenu menu) {
        visible = TemperConfig.get(Settings.CURSED_BARGAINS);
        List<Holder<Enchantment>> possible = menu.possibleCurses();
        on = menu.isBargaining();
        if (!possible.equals(curses)) {
            curses = possible;
            active = !possible.isEmpty();
            explanation = explain(possible);
        }
    }

    private static Component explain(List<Holder<Enchantment>> possible) {
        if (possible.isEmpty()) {
            return Component.translatable("temper.table.bargain.none").withStyle(ChatFormatting.GRAY);
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("temper.table.bargain.offer", TemperConfig.get(Settings.CURSED_PRICE_PERCENT)));
        possible.forEach(curse -> lines.add(describe(curse)));
        lines.add(Component.translatable("temper.table.bargain.lifting").withStyle(ChatFormatting.GRAY));
        return CommonComponents.joinLines(lines);
    }

    /** The game's own two have no description, and other mods' may not either. */
    private static Component describe(Holder<Enchantment> curse) {
        Component name = curse.value().description().copy().withStyle(ChatFormatting.RED);
        String key = curse.unwrapKey().map(id -> id.identifier().getNamespace().equals("minecraft")
                ? "temper.curse." + id.identifier().getPath() + ".desc"
                : id.identifier().toLanguageKey("enchantment", "desc")).orElse("");
        return Language.getInstance().has(key) ? Component.translatable("temper.table.bargain.curse", name, Component.translatable(key)) : name;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        Font font = Minecraft.getInstance().font;
        int fill = !active ? UNAVAILABLE_FILL : on ? ON_FILL : isHighlighted() ? OFF_FILL_HOVERED : OFF_FILL;
        graphics.fill(getX(), getY(), getX() + width, getY() + height, fill);
        graphics.outline(getX(), getY(), width, height, !active ? UNAVAILABLE_TEXT : on ? ON_BORDER : BORDER);
        int left = getX() + (width - font.width(getMessage())) / 2;
        graphics.text(font, getMessage(), left, getY() + TEXT_Y, !active ? UNAVAILABLE_TEXT : on ? ON_TEXT : OFF_TEXT, false);
        if (isHovered() || isHighlighted()) {
            // A widget's own tooltip is narrower and isn't kept on the screen, which this many lines need.
            graphics.setTooltipForNextFrame(font, font.split(explanation, EXPLANATION_WIDTH),
                    isHovered() ? graphics.mouseX() : getRight(), isHovered() ? graphics.mouseY() : getBottom());
        }
    }

    @Override
    protected void updateTooltipNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.HINT, explanation);
    }
}
