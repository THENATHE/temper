package com.thenathe.temper.client;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRules.Verdict;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** What the smithing table's screen says about pinnacle upgrades. */
public final class PinnacleSmithing {
    private static final int AFFORDABLE_COLOR = 0xFF80FF20;
    private static final int SHORT_COLOR = 0xFFFF6060;
    private static final int BACKDROP_COLOR = 0x4F000000;
    /** Under the title, where the game leaves room. */
    private static final int PRICE_X = 44;
    private static final int PRICE_Y = 29;
    private static final int MOST_NAMED = 6;

    private PinnacleSmithing() {
    }

    public static void drawPrice(SmithingMenu menu, GuiGraphicsExtractor graphics, int left, int top) {
        ItemStack result = menu.getSlot(SmithingMenu.RESULT_SLOT).getItem();
        Minecraft minecraft = Minecraft.getInstance();
        if (!Pinnacle.isPreview(result) || minecraft.player.hasInfiniteMaterials()) {
            return;
        }
        Font font = minecraft.font;
        Component price = Component.translatable("temper.pinnacle.price", Pinnacle.price(result));
        int x = left + PRICE_X;
        int y = top + PRICE_Y;
        graphics.fill(x - 2, y - 2, x + font.width(price) + 2, y + 10, BACKDROP_COLOR);
        graphics.text(font, price, x, y, Pinnacle.canAfford(minecraft.player, result) ? AFFORDABLE_COLOR : SHORT_COLOR);
    }

    /** Why the item can't be upgraded, or the game's own message if this isn't a pinnacle upgrade. */
    public static Component explain(SmithingMenu menu, Component gameMessage) {
        if (!menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem().is(PinnacleTemplate.ITEM)) {
            return gameMessage;
        }
        ItemStack base = menu.getSlot(SmithingMenu.BASE_SLOT).getItem();
        return Pinnacle.judge(base, Minecraft.getInstance().level.registryAccess())
                .filter(verdict -> !verdict.isReady())
                .map(verdict -> explain(base, verdict))
                .orElse(gameMessage);
    }

    private static Component explain(ItemStack base, Verdict<Holder<Enchantment>> verdict) {
        return switch (verdict.problem()) {
            case BELOW_MAXIMUM -> Component.translatable("temper.pinnacle.below_maximum", names(base, verdict.about()));
            case CURSED -> Component.translatable("temper.pinnacle.cursed");
            case NEEDS_COMBAT -> Component.translatable("temper.pinnacle.needs_combat");
            case NEEDS_COMBAT_OR_UTILITY -> Component.translatable("temper.pinnacle.needs_combat_or_utility");
            case MISSING -> Component.translatable("temper.pinnacle.missing", names(base, verdict.about()));
            case NOTHING_TO_RAISE, NONE -> Component.translatable("temper.pinnacle.nothing_to_raise");
        };
    }

    private static Component names(ItemStack base, List<Holder<Enchantment>> enchantments) {
        MutableComponent names = Component.empty();
        for (int i = 0; i < Math.min(enchantments.size(), MOST_NAMED); i++) {
            names.append(i == 0 ? "" : ", ").append(EnchantmentNames.of(base, enchantments.get(i)));
        }
        return enchantments.size() > MOST_NAMED ? names.append(", ...") : names;
    }
}
