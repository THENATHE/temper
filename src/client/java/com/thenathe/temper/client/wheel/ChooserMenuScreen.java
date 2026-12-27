package com.thenathe.temper.client.wheel;

import static com.thenathe.temper.client.wheel.RadialStyle.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.client.settings.Ink;
import com.thenathe.temper.client.wheel.ChooserOption.Mark;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Picks one of several options from a list of buttons, with a click or its number. Those that take each other's place are
 * in a section of their own, above those that are switched on and off.
 */
public final class ChooserMenuScreen extends ChoosingScreen {
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int HEADING_HEIGHT = 14;
    private static final int ROW_SPACING = 2;
    private static final int SPACING = 4;
    private static final int SCREEN_MARGIN = 6;
    private static final int WIDEST_TEXT = 300;
    private static final int MARK_X = 11;
    private static final int LABEL_MARGIN = 20;
    private static final int INACTIVE_LABEL = 0xFFA0A0A0;

    private final Component itemName;
    private final InputConstants.Key opener;
    private final List<Row> rows = new ArrayList<>();
    private int textTop;
    private int textHeight;
    private int highlighted = -1;

    /** @param opener the key that opened it, which also closes it */
    public ChooserMenuScreen(Component title, Component itemName, @Nullable Screen parent, List<ChooserOption> options, InputConstants.Key opener,
            IntConsumer onChosen, Runnable onRemoved) {
        super(title, parent, options, onChosen, onRemoved);
        this.itemName = itemName;
        this.opener = opener;
    }

    @Override
    protected void init() {
        rows.clear();
        highlighted = -1;
        LinearLayout list = LinearLayout.vertical().spacing(ROW_SPACING);
        MenuSections sections = MenuSections.of(options);
        addSection(list, "temper.chooser.switch_between", sections.switchBetween(), false);
        addSection(list, "temper.chooser.toggle", sections.toggle(), true);

        textHeight = LINE_HEIGHT * Math.max(hint().size(), rows.stream()
                .mapToInt(row -> wrap(row.effect()).size() + describe(options.get(row.index), textWidth()).size()).max().orElse(0));
        int restOfScreen = 2 * (SCREEN_MARGIN + font.lineHeight) + textHeight + BUTTON_HEIGHT + 4 * SPACING;
        list.arrangeElements();
        int listHeight = Math.min(list.getHeight(), Math.max(BUTTON_HEIGHT, height - restOfScreen));
        ScrollableLayout scrolling = new ScrollableLayout(minecraft, list, listHeight,
                AbstractScrollArea.defaultSettings(BUTTON_HEIGHT), SPACING, ScrollableLayout.ReserveStrategy.BOTH, null);

        LinearLayout layout = LinearLayout.vertical().spacing(SPACING);
        layout.defaultCellSetting().alignHorizontallyCenter();
        layout.addChild(new StringWidget(title, font));
        layout.addChild(new StringWidget(itemName, font).setMaxWidth(BUTTON_WIDTH));
        layout.addChild(scrolling);
        SpacerElement text = layout.addChild(new SpacerElement(BUTTON_WIDTH, textHeight));
        layout.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).size(BUTTON_WIDTH, BUTTON_HEIGHT).build());
        layout.arrangeElements();
        FrameLayout.centerInRectangle(layout, getRectangle());
        layout.visitWidgets(this::addRenderableWidget);
        textTop = text.getY();
    }

    private void addSection(LinearLayout list, String heading, List<Integer> indexes, boolean toggles) {
        if (indexes.isEmpty()) {
            return;
        }
        if (!rows.isEmpty()) {
            list.addChild(new SpacerElement(BUTTON_WIDTH, SPACING));
        }
        list.addChild(new Heading(Component.translatable(heading)));
        for (int index : indexes) {
            Row row = new Row(index, rows.size() + 1, toggles);
            rows.add(row);
            list.addChild(row);
        }
    }

    private int textWidth() {
        return Math.min(WIDEST_TEXT, width - 2 * SCREEN_MARGIN);
    }

    private List<FormattedCharSequence> wrap(Component text) {
        return font.split(text, textWidth());
    }

    private List<FormattedCharSequence> hint() {
        return wrap(Component.translatable("temper.chooser.hint.menu"));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - InputConstants.KEY_1;
        if (number >= 0 && number < Math.min(NUMBER_KEYS, rows.size())) {
            if (rows.get(number).active) {
                choose(rows.get(number).index);
            }
        } else if (opener.equals(InputConstants.getKey(event))) {
            if (!event.repeat()) {
                onClose();
            }
        } else {
            super.keyPressed(event);
        }
        // As on the wheel, nothing reaches the game or another mod's wheel while this is open.
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Row pointedAt = rows.stream().filter(AbstractWidget::isHovered).findFirst()
                .orElseGet(() -> rows.stream().filter(AbstractWidget::isFocused).findFirst().orElse(null));
        highlighted = pointedAt == null ? -1 : pointedAt.index;
        super.extractRenderState(graphics);
        int halfWidth = textWidth() / 2 + 2;
        graphics.fill(width / 2 - halfWidth, textTop - 2, width / 2 + halfWidth, textTop + textHeight, TEXT_BAND);
        if (pointedAt == null) {
            drawLines(graphics, hint(), textTop, DIM);
        } else {
            int below = drawLines(graphics, wrap(pointedAt.effect()), textTop, GOLD);
            drawLines(graphics, describe(options.get(pointedAt.index), textWidth()), below, TEXT);
        }
    }

    /** The name of a section between two lines. */
    private final class Heading extends AbstractWidget {
        private Heading(Component text) {
            super(0, 0, BUTTON_WIDTH, HEADING_HEIGHT, text);
            active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int middle = getX() + width / 2;
            int half = font.width(getMessage()) / 2 + 5;
            int lineY = getY() + height / 2 - 1;
            graphics.fill(getX(), lineY, middle - half, lineY + 1, GOLD);
            graphics.fill(middle + half, lineY, getX() + width, lineY + 1, GOLD);
            graphics.centeredText(font, getMessage(), middle, getY() + 2, GOLD);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    private final class Row extends Button {
        private final int index;
        private final boolean toggles;

        private Row(int index, int number, boolean toggles) {
            super(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, label(options.get(index), number), pressed -> choose(index), DEFAULT_NARRATION);
            this.index = index;
            this.toggles = toggles;
            this.active = options.get(index).canChoose() && (toggles || options.get(index).mark() != Mark.ON);
        }

        private static Component label(ChooserOption option, int number) {
            String name = option.name().getString();
            return number > NUMBER_KEYS ? Component.literal(name) : Component.translatable("temper.chooser.numbered", number, name);
        }

        /** Where one is chosen instead of another, the one that is on now can't be. Switching it off is for the other section. */
        private Component effect() {
            ChooserOption option = options.get(index);
            return !toggles && option.mark() == Mark.ON ? Component.translatable("temper.swap.active") : option.effect();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            boolean rival = isRival(index, highlighted);
            extractDefaultSprite(graphics);
            if (rival) {
                graphics.fill(getX() + 1, getY() + 1, getRight() - 1, getBottom() - 1, RIVAL);
            }
            if (isHovered() || isFocused()) {
                graphics.outline(getX(), getY(), width, height, GOLD);
            }
            Mark mark = options.get(index).mark();
            drawMark(graphics, mark, active, getX() + MARK_X, getY() + height / 2, rival || active && mark == Mark.RESTING);
            String name = Ink.trim(font, getMessage().getString(), width - 2 * LABEL_MARGIN);
            graphics.centeredText(font, name, getX() + width / 2, getY() + (height - 8) / 2, active || rival ? TEXT : INACTIVE_LABEL);
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return CommonComponents.joinForNarration(super.createNarrationMessage(), effect());
        }
    }
}
