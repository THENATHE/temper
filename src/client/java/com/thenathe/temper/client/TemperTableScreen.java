package com.thenathe.temper.client;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.network.TemperNetworking.ChooseEnchantmentPayload;
import com.thenathe.temper.table.TableChoice;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/** The enchanting table: a list of what the item could have, with what each enchantment takes. */
final class TemperTableScreen extends AbstractContainerScreen<TemperTableMenu> {
    private static final Identifier BACKGROUND = Temper.id("textures/gui/enchanting_table.png");
    private static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enchantment/enchanting_table_book.png");
    private static final Identifier GRINDSTONE_FOUND = Temper.id("enchanting_table/grindstone");
    private static final Identifier GRINDSTONE_MISSING = Temper.id("enchanting_table/grindstone_missing");
    private static final Identifier BOOKS_ICON = Temper.id("enchanting_table/books");

    private static final int WIDTH = 210;
    private static final int HEIGHT = 186;
    private static final int TEXTURE_SIZE = 256;
    private static final int LIST_X = 71;
    private static final int LIST_Y = 17;
    private static final int LIST_HEIGHT = 5 * TableChoiceButton.HEIGHT;
    private static final int SCROLLBAR_SPACING = 4;
    private static final int BOOK_X = 17;
    private static final int BOOK_Y = 26;
    private static final int BOOK_WIDTH = 38;
    private static final int BOOK_HEIGHT = 31;
    private static final float BOOK_SCALE = 40.0F;
    private static final int COUNT_Y = 18;
    private static final int GRINDSTONE_X = 53;
    private static final int GRINDSTONE_Y = 17;
    private static final int ICON_SIZE = 9;
    private static final int BARGAIN_X = 16;
    private static final int BARGAIN_Y = 79;
    private static final int LABEL_COLOR = 0xFF404040;

    private @Nullable ScrollableLayout list;
    private List<TableChoice> shown = List.of();
    /** The item the list was made for, whose own names it shows. */
    private ItemStack shownFor = ItemStack.EMPTY;
    /** Whether the rows shown are those of a cursed bargain. */
    private boolean bargaining;
    private @Nullable BargainButton bargainButton;
    private @Nullable BookModel bookModel;
    private final RandomSource random = RandomSource.create();
    private float open;
    private float previousOpen;
    private float page;
    private float previousPage;
    private float wantedPage;

    TemperTableScreen(TemperTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        inventoryLabelX = TemperTableMenu.ITEM_X;
        inventoryLabelY = TemperTableMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        bookModel = new BookModel(minecraft.getEntityModels().bakeLayer(ModelLayers.BOOK));
        shown = menu.choices();
        shownFor = item().copy();
        bargaining = menu.isBargaining();
        list = null;
        buildList();
        bargainButton = addRenderableWidget(new BargainButton(leftPos + BARGAIN_X, topPos + BARGAIN_Y, button -> toggleBargain()));
        bargainButton.update(menu);
    }

    private void buildList() {
        double scrolled = 0;
        if (list != null) {
            scrolled = list.getScrollAmount();
            list.visitWidgets(this::removeWidget);
        }
        LinearLayout rows = LinearLayout.vertical();
        List<Holder<Enchantment>> curses = bargaining ? menu.possibleCurses() : List.of();
        boolean curseHeading = false;
        for (TableChoice choice : shown) {
            if (!curseHeading && TableChoiceButton.isCurseForSale(shownFor, choice)) {
                Component heading = Component.translatable("temper.table.curses").withColor(TableChoiceButton.CURSE_COLOR);
                rows.addChild(new StringWidget(TableChoiceButton.WIDTH - TableChoiceButton.TEXT_X, TableChoiceButton.HEIGHT, heading, font),
                        settings -> settings.paddingLeft(TableChoiceButton.TEXT_X));
                curseHeading = true;
            }
            rows.addChild(new TableChoiceButton(shownFor, choice, menu.surroundings().books(), menu.isTransferring(), button -> choose(choice), curses));
        }
        list = new ScrollableLayout(minecraft, rows, LIST_HEIGHT, AbstractScrollArea.defaultSettings(TableChoiceButton.HEIGHT), SCROLLBAR_SPACING,
                ScrollableLayout.ReserveStrategy.RIGHT, null);
        list.setMinWidth(TableChoiceButton.WIDTH);
        list.arrangeElements();
        list.setPosition(leftPos + LIST_X, topPos + LIST_Y);
        list.setScrollAmount(scrolled);
        list.visitWidgets(this::addRenderableWidget);
    }

    private ItemStack item() {
        return menu.getSlot(TemperTableMenu.ITEM_SLOT).getItem();
    }

    private void choose(TableChoice choice) {
        ClientPlayNetworking.send(new ChooseEnchantmentPayload(menu.containerId, choice.enchantment(), bargaining));
    }

    private void toggleBargain() {
        if (menu.clickMenuButton(minecraft.player, TemperTableMenu.BARGAIN_BUTTON)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, TemperTableMenu.BARGAIN_BUTTON);
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        minecraft.player.experienceDisplayStartTick = minecraft.player.tickCount;
        List<TableChoice> current = menu.choices();
        bargainButton.update(menu);
        if (!current.equals(shown) || bargaining != menu.isBargaining()) {
            shown = current;
            shownFor = item().copy();
            bargaining = menu.isBargaining();
            wantedPage += random.nextInt(4) - random.nextInt(4);
            buildList();
        } else if (!ItemStack.isSameItemSameComponents(shownFor, item())) {
            shownFor = item().copy();
            buildList();
        }
        previousOpen = open;
        open = Math.clamp(open + (shown.isEmpty() ? -0.2F : 0.2F), 0.0F, 1.0F);
        previousPage = page;
        page += Math.clamp((wantedPage - page) * 0.4F, -0.2F, 0.2F);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        int left = leftPos + BOOK_X;
        int top = topPos + BOOK_Y;
        graphics.book(bookModel, BOOK_TEXTURE, BOOK_SCALE, Mth.lerp(partialTick, previousOpen, open), Mth.lerp(partialTick, previousPage, page),
                left, top, left + BOOK_WIDTH, top + BOOK_HEIGHT);
        graphics.blitSprite(GuiPipeline.TEXTURED, BOOKS_ICON, leftPos + TemperTableMenu.ITEM_X, topPos + COUNT_Y, 7, 7);
        graphics.blitSprite(GuiPipeline.TEXTURED, menu.canMove() ? GRINDSTONE_FOUND : GRINDSTONE_MISSING,
                leftPos + GRINDSTONE_X, topPos + GRINDSTONE_Y, ICON_SIZE, ICON_SIZE);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        graphics.text(font, String.valueOf(menu.surroundings().books()), TemperTableMenu.ITEM_X + 10, COUNT_Y, LABEL_COLOR, false);
        if (shown.isEmpty()) {
            boolean waiting = menu.getSlot(TemperTableMenu.ITEM_SLOT).hasItem();
            Component hint = Component.translatable(waiting ? "temper.table.nothing" : "temper.table.empty");
            int x = LIST_X + 6;
            int y = LIST_Y + 6;
            for (var line : font.split(hint, TableChoiceButton.WIDTH)) {
                graphics.text(font, line, x, y, 0xFFB8AEC6, false);
                y += font.lineHeight;
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (isHovering(GRINDSTONE_X, GRINDSTONE_Y, ICON_SIZE, ICON_SIZE, graphics.mouseX(), graphics.mouseY())) {
            tooltip(graphics, grindstoneHint());
        } else if (isHovering(TemperTableMenu.ITEM_X, COUNT_Y - 1, 32, 10, graphics.mouseX(), graphics.mouseY())) {
            tooltip(graphics, "temper.table.books_found");
        }
    }

    private String grindstoneHint() {
        if (!menu.canMove()) {
            return "temper.table.cannot_move";
        }
        return TemperConfig.get(Settings.TRANSFER_ENCHANTMENTS) ? "temper.table.can_transfer" : "temper.table.can_move";
    }

    private void tooltip(GuiGraphicsExtractor graphics, String key) {
        Component text = Component.translatable(key, menu.surroundings().books());
        graphics.setTooltipForNextFrame(font, font.split(text, 160), graphics.mouseX(), graphics.mouseY());
    }
}
