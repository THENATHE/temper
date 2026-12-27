package com.thenathe.temper.client.wheel;

import static com.thenathe.temper.client.wheel.RadialStyle.*;

import com.thenathe.temper.client.settings.Glyphs;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What the wheel and the menu have in common: one of several options is chosen, and then the screen before comes back. */
abstract class ChoosingScreen extends Screen {
    static final int NUMBER_KEYS = 9;
    private static final int ON_COLOR = 0xFF8FD694;
    private static final int OFF_COLOR = 0xFFE58B7B;

    protected final @Nullable Screen parent;
    protected final List<ChooserOption> options;
    private final IntConsumer onChosen;
    private final Runnable onRemoved;
    /** The inventory screen clears this as it makes way for this one, and the server wouldn't send it again. */
    private final ItemStack craftingResult;

    /**
     * @param parent    the screen to go back to, or null if there was none
     * @param onRemoved told when this screen goes away, whatever the reason
     */
    ChoosingScreen(Component title, @Nullable Screen parent, List<ChooserOption> options, IntConsumer onChosen, Runnable onRemoved) {
        super(title);
        this.parent = parent;
        this.options = options;
        this.onChosen = onChosen;
        this.onRemoved = onRemoved;
        this.craftingResult = craftingResultSlot().getItem().copy();
    }

    private Slot craftingResultSlot() {
        return minecraft.player.inventoryMenu.getSlot(InventoryMenu.RESULT_SLOT);
    }

    protected void choose(int index) {
        onClose();
        onChosen.accept(index);
    }

    protected boolean isRival(int index, int selected) {
        return selected >= 0 && options.get(selected).rivals().contains(index);
    }

    protected List<FormattedCharSequence> describe(ChooserOption option, int room) {
        return option.description().stream().flatMap(text -> font.split(text, room).stream()).toList();
    }

    /** Returns where the next line would go. */
    protected int drawLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int y, int color) {
        for (FormattedCharSequence line : lines) {
            graphics.centeredText(font, line, width / 2, y, color);
            y += LINE_HEIGHT;
        }
        return y;
    }

    /**
     * Centred on this point.
     *
     * @param bright for a background that the usual colours would be hard to see on
     */
    static void drawMark(GuiGraphicsExtractor graphics, ChooserOption.Mark mark, boolean canChoose, int x, int y, boolean bright) {
        switch (mark) {
            case ON -> Glyphs.CHECK.drawCentred(graphics, x, y, 0, 0, canChoose ? ON_COLOR : bright ? TEXT : DIM);
            case OFF -> Glyphs.CROSS.drawCentred(graphics, x, y, 0, 0, bright ? TEXT : OFF_COLOR);
            case RESTING -> graphics.fill(x - 3, y - 1, x + 4, y + 1, bright ? TEXT : DIM);
        }
    }

    @Override
    public void added() {
        super.added();
        craftingResultSlot().set(craftingResult);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
        if (parent != null) {
            craftingResultSlot().set(craftingResult);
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
}
