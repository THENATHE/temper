package com.thenathe.temper.client.wheel;

import static com.thenathe.temper.client.wheel.RadialStyle.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.client.settings.Ink;
import com.thenathe.temper.client.wheel.WheelLabels.Side;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * Picks one of several options on a wheel around the cursor. While the key that opened it is held, letting go chooses.
 * Without a held key, as when another mod pressed it or after a quick tap, the screen stays open until a click.
 */
public final class ChooserScreen extends ChoosingScreen {
    /** Letting go sooner than this without pointing at anything was a tap, not a change of mind. */
    private static final long TAP_MILLIS = 300;
    private static final int TEXT_MARGIN = 8;
    /** Between what choosing does and what stands below it. */
    private static final int EFFECT_GAP = HINT_OFFSET - EFFECT_OFFSET - LINE_HEIGHT;

    private final InputConstants.Key opener;
    private final long openedAt = Util.getMillis();
    private final double cursorBeforeX;
    private final double cursorBeforeY;
    private boolean held;

    private int centerX;
    private int centerY;
    private int radius;
    private int innerRadius;
    /** How many lines the text under the wheel can take below the first one about what choosing does. */
    private int linesBelow;
    private List<RadialGeometry.Run> ring = List.of();
    private List<WheelLabels.Label> labels = List.of();

    /**
     * @param parent   the screen to go back to, which stays visible behind this one, or null if there was none
     * @param opener   the key that chooses, by letting go or with another press
     * @param held     whether that key is down
     * @param onRemoved told when this screen goes away, whatever the reason
     */
    public ChooserScreen(Component title, @Nullable Screen parent, List<ChooserOption> options, InputConstants.Key opener, boolean held,
            IntConsumer onChosen, Runnable onRemoved) {
        super(title, parent, options, onChosen, onRemoved);
        this.opener = opener;
        this.held = held;
        this.cursorBeforeX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        this.cursorBeforeY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
    }

    /** Opens it with the cursor in the middle. */
    public void open() {
        minecraft.gui.setScreen(this);
        centerCursor();
    }

    @Override
    protected void init() {
        layOut();
        centerCursor();
    }

    private void layOut() {
        centerX = width / 2;
        linesBelow = Math.max(hintLines().size(), options.stream()
                .mapToInt(option -> wrap(option.effect()).size() - 1 + describe(option, textWidth()).size()).max().orElse(0));
        RadialGeometry.Layout layout = RadialGeometry.layout(width, height, linesBelow);
        centerY = layout.centerY();
        radius = layout.radius();
        innerRadius = (int) (radius * INNER_RADIUS_RATIO);
        ring = RadialGeometry.ring(innerRadius, radius, options.size());
        labels = WheelLabels.place(radius, options.size());
    }

    private void centerCursor() {
        RadialCursor.moveTo(centerX, centerY, width, height);
    }

    @Override
    public void resize(int width, int height) {
        if (parent != null) {
            parent.resize(width, height);
        }
        super.resize(width, height);
    }

    private List<FormattedCharSequence> hintLines() {
        String key = "temper.chooser.hint.wheel" + (held ? ".held" : ".click");
        return wrap(Component.translatable(key));
    }

    private List<FormattedCharSequence> wrap(Component text) {
        return font.split(text, textWidth());
    }

    private int textWidth() {
        return width - 2 * TEXT_MARGIN;
    }

    // Choosing

    private int selection() {
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()) - centerX;
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()) - centerY;
        return RadialGeometry.selection(x, y, innerRadius, radius + OUTSIDE_MARGIN, options.size());
    }

    /** Closes without a change where there is nothing that can be chosen. */
    @Override
    protected void choose(int index) {
        if (index >= 0 && options.get(index).canChoose()) {
            super.choose(index);
        } else {
            onClose();
        }
    }

    /** A click on something that can't be chosen leaves the screen open, so that its explanation can be read. */
    private void click() {
        int selected = selection();
        if (selected < 0 || options.get(selected).canChoose()) {
            choose(selected);
        }
    }

    private void letGo() {
        if (!held) {
            return;
        }
        int selected = selection();
        if (selected < 0 && Util.getMillis() - openedAt < TAP_MILLIS) {
            held = false;
            layOut();
        } else {
            choose(selected);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - InputConstants.KEY_1;
        if (event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
        } else if (opener.equals(InputConstants.getKey(event))) {
            if (!held && !event.repeat()) {
                click();
            }
        } else if (number >= 0 && number < Math.min(NUMBER_KEYS, options.size())) {
            choose(number);
        }
        // Every other key is swallowed, so nothing reaches the game or another wheel while this one is open.
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (opener.equals(InputConstants.getKey(event))) {
            letGo();
        }
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean isOpener = opener.equals(InputConstants.Type.MOUSE.getOrCreate(event.button()));
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT || isOpener) {
            click();
        } else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            onClose();
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (opener.equals(InputConstants.Type.MOUSE.getOrCreate(event.button()))) {
            letGo();
        }
        return true;
    }

    @Override
    public void tick() {
        // Letting go while the window is in the background is never heard of. It cancels rather than guess.
        if (!minecraft.isWindowActive()) {
            onClose();
        }
    }

    @Override
    public void onClose() {
        super.onClose();
        if (parent != null) {
            RadialCursor.moveTo((int) cursorBeforeX, (int) cursorBeforeY, width, height);
        }
    }

    // Drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        if (parent != null) {
            extractBackgroundScreen(graphics, parent);
            graphics.nextStratum();
        }
        graphics.fill(0, 0, width, height, parent != null ? INVENTORY_DIM : SCREEN_DIM);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int selected = selection();
        for (RadialGeometry.Run run : ring) {
            boolean hovered = run.sector() == selected;
            double angle = RadialGeometry.angle(run.sector(), options.size());
            int push = hovered ? HOVER_OFFSET : 0;
            int x = centerX + run.x() + (int) Math.round(Math.cos(angle) * push);
            int y = centerY + run.y() + (int) Math.round(Math.sin(angle) * push);
            graphics.fill(x, y, x + run.length(), y + 1, hovered ? SECTOR_HOVERED : isRival(run.sector(), selected) ? RIVAL : SECTOR);
        }
        for (int index = 0; index < options.size(); index++) {
            drawSlot(graphics, index, index == selected, isRival(index, selected));
        }
        graphics.centeredText(font, title, centerX, Math.max(2, centerY - radius - TITLE_ABOVE), GOLD);
        graphics.fill(centerX - 2, centerY - 2, centerX + 2, centerY + 2, GOLD);
        graphics.centeredText(font, Component.translatable("temper.chooser.cancel"), centerX, centerY + 7, selected < 0 ? GOLD : DIM);

        int rim = centerY + radius;
        graphics.fill(0, rim + 14, width, rim + HINT_OFFSET + LINE_HEIGHT * linesBelow + 2, TEXT_BAND);
        if (selected >= 0) {
            ChooserOption option = options.get(selected);
            graphics.centeredText(font, fitted(option.name(), textWidth()), centerX, rim + NAME_OFFSET, TEXT);
            int below = drawLines(graphics, wrap(option.effect()), rim + EFFECT_OFFSET, GOLD);
            drawLines(graphics, describe(option, textWidth()), below + EFFECT_GAP, TEXT);
        } else {
            drawLines(graphics, hintLines(), rim + HINT_OFFSET, DIM);
        }
    }

    private void drawSlot(GuiGraphicsExtractor graphics, int index, boolean hovered, boolean rival) {
        ChooserOption option = options.get(index);
        double angle = RadialGeometry.angle(index, options.size());
        double distance = radius * MARK_RADIUS_RATIO + (hovered ? HOVER_OFFSET : 0);
        int markX = centerX + (int) Math.round(Math.cos(angle) * distance);
        int markY = centerY + (int) Math.round(Math.sin(angle) * distance);
        drawMark(graphics, option.mark(), option.canChoose(), markX, markY, rival);

        WheelLabels.Label label = labels.get(index);
        int room = label.side() == Side.MIDDLE ? textWidth() : width / 2 - Math.abs(label.x()) - 4;
        String name = fitted(option.name(), room);
        int nameWidth = font.width(name);
        int x = centerX + switch (label.side()) {
            case LEFT -> label.x() - nameWidth;
            case MIDDLE -> -nameWidth / 2;
            case RIGHT -> label.x();
        };
        int y = centerY + label.y() - 4;
        if (rival) {
            graphics.fill(x - 2, y - 1, x + nameWidth + 2, y + LINE_HEIGHT - 1, RIVAL);
        }
        graphics.text(font, name, x, y, hovered ? GOLD : nameColor(option, rival), true);
    }

    /** On red the usual grey would be hard to read. The mark still tells the state. */
    private static int nameColor(ChooserOption option, boolean rival) {
        return rival || option.mark() == ChooserOption.Mark.ON ? TEXT : DIM;
    }

    private String fitted(Component text, int room) {
        return Ink.trim(font, text.getString(), room);
    }
}
