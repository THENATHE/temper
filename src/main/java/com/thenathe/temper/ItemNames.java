package com.thenathe.temper;

import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.RainbowNames;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Marks broken, cursed and pinnacle items in the names shown to players, without storing anything on the items. */
public final class ItemNames {
    private ItemNames() {
    }

    public static boolean isMarked(ItemStack stack) {
        return BrokenItems.looksBroken(stack) || Curses.hasRedName(stack) || Pinnacle.isPinnacle(stack);
    }

    /** @param name the item's name as the game would show it */
    public static Component mark(ItemStack stack, Component name) {
        if (BrokenItems.looksBroken(stack)) {
            return Component.translatable("temper.broken_name", name.copy().withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.RED);
        }
        if (Curses.hasRedName(stack)) {
            return name.copy().withStyle(ChatFormatting.RED);
        }
        if (!Pinnacle.isPinnacle(stack)) {
            return name;
        }
        return RainbowNames.has(stack) ? RainbowNames.color(name) : name.copy().withStyle(ChatFormatting.LIGHT_PURPLE);
    }
}
