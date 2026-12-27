package com.thenathe.temper.client.wheel;

import static com.thenathe.temper.client.wheel.RadialStyle.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.client.settings.Glyphs;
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
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Picks one of several options, on a wheel around the cursor or on a strip above the hotbar. The first scroll turns the
 * wheel into the strip. While the key that opened it is held, letting go chooses. Without a held key, as when another
 * mod pressed it or after a quick tap, the screen stays open until a click.
 */
public final class ChooserScreen extends Screen {
    private static final int NUMBER_KEYS = 9;
    /** Letting go sooner than this without pointing at anything was a tap, not a change of mind. */
    private static final long TAP_MILLIS = 300;
    private static final int TEXT_MARGIN = 8;

    private static final int CELL_HEIGHT = 18;
    private static final int CELL_PADDING = 5;
    private static final int MARK_WIDTH = 9;
    /** Clears the name of the held item, which the game shows above the hotbar. */
    private static final int STRIP_ABOVE_HUD = 46;

    private static final int ON_COLOR = 0xFF8FD694;
    private static final int OFF_COLOR = 0xFFE58B7B;

    private final @Nullable Screen parent;
    private final List<ChooserOption> options;
    private final InputConstants.Key opener;
    private final IntConsumer onChosen;
    private final Runnable onRemoved;
    private final long openedAt = Util.getMillis();
    private final double cursorBeforeX;
    private final double cursorBeforeY;
    /** The inventory screen clears this as it makes way for this one, and the server wouldn't send it again. */
    private final ItemStack craftingResult;
    private boolean held;
    private boolean strip;
    private int stripIndex = -1;

    private int centerX;
    private int centerY;
    private int radius;
    private int innerRadius;
    private List<RadialGeometry.Run> ring = List.of();
    private List<WheelLabels.Label> labels = List.of();

    /**
     * @param parent   the screen to go back to, which stays visible behind this one, or null if there was none
     * @param strip    whether it opens as the strip
     * @param opener   the key that chooses, by letting go or with another press
     * @param held     whether that key is down
     * @param onRemoved told when this screen goes away, whatever the reason
     */
    public ChooserScreen(Component title, @Nullable Screen parent, List<ChooserOption> options, boolean strip, InputConstants.Key opener, boolean held,
            IntConsumer onChosen, Runnable onRemoved) {
        super(title);
        this.parent = parent;
        this.options = options;
        this.strip = strip;
        this.opener = opener;
        this.held = held;
        this.onChosen = onChosen;
        this.onRemoved = onRemoved;
        this.craftingResult = craftingResultSlot().getItem().copy();
        this.cursorBeforeX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        this.cursorBeforeY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
    }

    /** Opens it with the cursor in the middle. */
    public void open() {
        minecraft.gui.setScreen(this);
        centerCursor();
    }

    private Slot craftingResultSlot() {
        return minecraft.player.inventoryMenu.getSlot(InventoryMenu.RESULT_SLOT);
    }

    @Override
    public void added() {
        super.added();
        craftingResultSlot().set(craftingResult);
    }

    @Override
    protected void init() {
        layOut();
        centerCursor();
    }

    private void layOut() {
        centerX = width / 2;
        RadialGeometry.Layout layout = RadialGeometry.layout(width, height, hintLines().size());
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
        String key = "temper.chooser.hint." + (strip ? "strip" : "wheel") + (held ? ".held" : ".click");
        return font.split(Component.translatable(key), width - 2 * TEXT_MARGIN);
    }

    // Choosing

    private int selection() {
        if (strip) {
            return stripIndex;
        }
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()) - centerX;
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()) - centerY;
        return RadialGeometry.selection(x, y, innerRadius, radius + OUTSIDE_MARGIN, options.size());
    }

    private void choose(int index) {
        onClose();
        if (index >= 0 && options.get(index).canChoose()) {
            onChosen.accept(index);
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            strip = true;
            stripIndex = StripLayout.step(stripIndex, scrollY > 0 ? -1 : 1, options.size());
        }
        return true;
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
        minecraft.gui.setScreen(parent);
        if (parent != null) {
            craftingResultSlot().set(craftingResult);
            RadialCursor.moveTo((int) cursorBeforeX, (int) cursorBeforeY, width, height);
        }
    }

    @Override
    public void removed() {
        onRemoved.run();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    // Drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        if (parent != null) {
            extractBackgroundScreen(graphics, parent);
            graphics.nextStratum();
        }
        if (parent != null || !strip) {
            graphics.fill(0, 0, width, height, parent != null ? INVENTORY_DIM : SCREEN_DIM);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        if (strip) {
            drawStrip(graphics);
        } else {
            drawWheel(graphics);
        }
    }

    private void drawWheel(GuiGraphicsExtractor graphics) {
        int selected = selection();
        for (RadialGeometry.Run run : ring) {
            boolean hovered = run.sector() == selected;
            double angle = RadialGeometry.angle(run.sector(), options.size());
            int push = hovered ? HOVER_OFFSET : 0;
            int x = centerX + run.x() + (int) Math.round(Math.cos(angle) * push);
            int y = centerY + run.y() + (int) Math.round(Math.sin(angle) * push);
            graphics.fill(x, y, x + run.length(), y + 1, hovered ? SECTOR_HOVERED : SECTOR);
        }
        for (int index = 0; index < options.size(); index++) {
            drawSlot(graphics, index, index == selected);
        }
        graphics.centeredText(font, title, centerX, Math.max(2, centerY - radius - TITLE_ABOVE), GOLD);
        graphics.fill(centerX - 2, centerY - 2, centerX + 2, centerY + 2, GOLD);
        graphics.centeredText(font, Component.translatable("temper.chooser.cancel"), centerX, centerY + 7, selected < 0 ? GOLD : DIM);

        int rim = centerY + radius;
        List<FormattedCharSequence> hint = hintLines();
        graphics.fill(0, rim + 14, width, rim + HINT_OFFSET + LINE_HEIGHT * hint.size() + 2, TEXT_BAND);
        if (selected >= 0) {
            graphics.centeredText(font, fitted(options.get(selected).name(), width - 2 * TEXT_MARGIN), centerX, rim + NAME_OFFSET, TEXT);
            graphics.centeredText(font, fitted(options.get(selected).effect(), width - 2 * TEXT_MARGIN), centerX, rim + EFFECT_OFFSET, GOLD);
        }
        drawHint(graphics, hint, rim + HINT_OFFSET);
    }

    private void drawSlot(GuiGraphicsExtractor graphics, int index, boolean hovered) {
        ChooserOption option = options.get(index);
        double angle = RadialGeometry.angle(index, options.size());
        double distance = radius * MARK_RADIUS_RATIO + (hovered ? HOVER_OFFSET : 0);
        int markX = centerX + (int) Math.round(Math.cos(angle) * distance);
        int markY = centerY + (int) Math.round(Math.sin(angle) * distance);
        drawMark(graphics, option, markX, markY);

        WheelLabels.Label label = labels.get(index);
        int room = label.side() == Side.MIDDLE ? width - 2 * TEXT_MARGIN : width / 2 - Math.abs(label.x()) - 4;
        String name = fitted(option.name(), room);
        int nameWidth = font.width(name);
        int x = centerX + switch (label.side()) {
            case LEFT -> label.x() - nameWidth;
            case MIDDLE -> -nameWidth / 2;
            case RIGHT -> label.x();
        };
        graphics.text(font, name, x, centerY + label.y() - 4, hovered ? GOLD : nameColor(option), true);
    }

    private void drawStrip(GuiGraphicsExtractor graphics) {
        List<Integer> widths = options.stream().map(option -> font.width(option.name()) + MARK_WIDTH + 3 * CELL_PADDING).toList();
        StripLayout layout = StripLayout.of(widths, stripIndex, width, 2 * TEXT_MARGIN);
        int top = height - HUD_HEIGHT - STRIP_ABOVE_HUD;
        List<FormattedCharSequence> hint = hintLines();
        int hintTop = top - 5 - LINE_HEIGHT * hint.size();
        int textTop = hintTop - LINE_HEIGHT - 3;
        graphics.fill(0, textTop - 4, width, top + CELL_HEIGHT + 4, TEXT_BAND);

        graphics.enableScissor(2 * TEXT_MARGIN - 1, top - 1, width - 2 * TEXT_MARGIN + 1, top + CELL_HEIGHT + 1);
        for (int index = 0; index < options.size(); index++) {
            ChooserOption option = options.get(index);
            boolean selected = index == stripIndex;
            int left = layout.lefts()[index];
            int right = left + widths.get(index);
            if (selected) {
                graphics.fill(left - 1, top - 1, right + 1, top + CELL_HEIGHT + 1, GOLD);
            }
            graphics.fill(left, top, right, top + CELL_HEIGHT, selected ? 0xFF53616C : SECTOR);
            drawMark(graphics, option, left + CELL_PADDING + MARK_WIDTH / 2, top + CELL_HEIGHT / 2);
            graphics.text(font, option.name(), left + 2 * CELL_PADDING + MARK_WIDTH, top + 5, selected ? TEXT : nameColor(option), true);
        }
        graphics.disableScissor();
        if (layout.moreLeft()) {
            graphics.text(font, "<", TEXT_MARGIN, top + 5, GOLD, true);
        }
        if (layout.moreRight()) {
            graphics.text(font, ">", width - TEXT_MARGIN - font.width(">"), top + 5, GOLD, true);
        }
        Component text = stripIndex < 0 ? title : options.get(stripIndex).effect();
        graphics.centeredText(font, fitted(text, width - 2 * TEXT_MARGIN), centerX, textTop, GOLD);
        drawHint(graphics, hint, hintTop);
    }

    private void drawHint(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int y) {
        for (FormattedCharSequence line : lines) {
            graphics.centeredText(font, line, centerX, y, DIM);
            y += LINE_HEIGHT;
        }
    }

    /** Centred on this point. */
    private static void drawMark(GuiGraphicsExtractor graphics, ChooserOption option, int x, int y) {
        switch (option.mark()) {
            case ON -> Glyphs.CHECK.drawCentred(graphics, x, y, 0, 0, option.canChoose() ? ON_COLOR : DIM);
            case OFF -> Glyphs.CROSS.drawCentred(graphics, x, y, 0, 0, OFF_COLOR);
            case RESTING -> graphics.fill(x - 3, y - 1, x + 4, y + 1, DIM);
        }
    }

    private static int nameColor(ChooserOption option) {
        return option.mark() == ChooserOption.Mark.ON ? TEXT : DIM;
    }

    private String fitted(Component text, int room) {
        return Ink.trim(font, text.getString(), room);
    }
}
