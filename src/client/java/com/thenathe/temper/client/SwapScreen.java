package com.thenathe.temper.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.EnchantmentDescriptions;
import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/** Asks which of several resting enchantments to make active. A click or its number picks one. */
final class SwapScreen extends Screen {
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int SPACING = 4;
    private static final int NUMBER_KEYS = 9;
    /** Room for the title, the item's name, the last button and some air. */
    private static final int REST_OF_SCREEN = 110;

    /** The screen to go back to, or null if there was none. */
    private final @Nullable Screen parent;
    private final Player player;
    private final ItemStack stack;
    private final List<Holder<Enchantment>> choices;
    private final Consumer<Holder<Enchantment>> onChosen;
    /** The inventory screen clears this as it makes way for this one, and the server wouldn't send it again. */
    private final ItemStack craftingResult;

    SwapScreen(@Nullable Screen parent, Player player, ItemStack stack, List<Holder<Enchantment>> choices, Consumer<Holder<Enchantment>> onChosen) {
        super(Component.translatable("temper.swap.title"));
        this.parent = parent;
        this.player = player;
        this.stack = stack;
        this.choices = choices;
        this.onChosen = onChosen;
        this.craftingResult = craftingResultSlot().getItem().copy();
    }

    private Slot craftingResultSlot() {
        return player.inventoryMenu.getSlot(InventoryMenu.RESULT_SLOT);
    }

    @Override
    protected void init() {
        LinearLayout rows = LinearLayout.vertical().spacing(SPACING);
        for (int i = 0; i < choices.size(); i++) {
            rows.addChild(button(i));
        }
        ScrollableLayout list = new ScrollableLayout(minecraft, rows, Math.max(BUTTON_HEIGHT, height - REST_OF_SCREEN),
                AbstractScrollArea.defaultSettings(BUTTON_HEIGHT), SPACING, ScrollableLayout.ReserveStrategy.BOTH, null);

        LinearLayout layout = LinearLayout.vertical().spacing(SPACING * 2);
        layout.defaultCellSetting().alignHorizontallyCenter();
        layout.addChild(new StringWidget(title, font));
        layout.addChild(new StringWidget(stack.getStyledHoverName(), font).setMaxWidth(BUTTON_WIDTH));
        layout.addChild(list);
        layout.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).size(BUTTON_WIDTH, BUTTON_HEIGHT).build());
        layout.arrangeElements();
        FrameLayout.centerInRectangle(layout, getRectangle());
        layout.visitWidgets(this::addRenderableWidget);
    }

    private Button button(int index) {
        Holder<Enchantment> enchantment = choices.get(index);
        int level = EnchantmentSwaps.resting(stack, player.registryAccess()).getOrDefault(enchantment, 1);
        String name = EnchantmentNames.full(stack, enchantment, level).getString();
        List<Holder<Enchantment>> excluded = EnchantmentSwaps.excludedBy(stack, enchantment, player.registryAccess());
        Button.Builder<?> button = Button.builder(Component.translatable("temper.swap.choice", index + 1, name), pressed -> choose(index))
                .size(BUTTON_WIDTH, BUTTON_HEIGHT);
        List<Component> explanation = new ArrayList<>(EnchantmentNames.ownDescription(stack, enchantment).map(List::of)
                .orElseGet(() -> EnchantmentDescriptions.of(stack, enchantment, level)));
        if (!excluded.isEmpty()) {
            explanation.add(Component.translatable("temper.swap.rests", EnchantmentTooltips.names(stack, excluded)).withStyle(ChatFormatting.GRAY));
        }
        if (!explanation.isEmpty()) {
            button.tooltip(CommonComponents.joinLines(explanation));
        }
        return button.build();
    }

    private void choose(int index) {
        onChosen.accept(choices.get(index));
        onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int index = event.key() - InputConstants.KEY_1;
        if (index >= 0 && index < Math.min(NUMBER_KEYS, choices.size())) {
            choose(index);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
        if (parent != null) {
            craftingResultSlot().set(craftingResult);
        }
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
