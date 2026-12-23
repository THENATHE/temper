package com.thenathe.temper.client;

import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.history.ItemHistory;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** What a named item has been through, on one line, and who named it on another. */
final class HistoryTooltip {
    private HistoryTooltip() {
    }

    static void add(ItemStack stack, List<Component> lines) {
        ItemHistory history = ItemHistory.of(stack);
        if (!HistoryKeeper.isOn() || !ItemHistory.isKeptFor(stack) || history.equals(ItemHistory.NONE)) {
            return;
        }
        MutableComponent counts = Component.empty().withStyle(ChatFormatting.DARK_GRAY);
        append(counts, "blocks", history.blocks());
        append(counts, "kills", history.kills());
        append(counts, "repairs", history.repairs());
        append(counts, "breaks", history.breaks());
        if (!counts.getSiblings().isEmpty()) {
            lines.add(counts);
        }
        if (!history.namedBy().isEmpty()) {
            lines.add(Component.translatable("temper.tooltip.history.named_by", history.namedBy()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void append(MutableComponent counts, String name, int count) {
        if (count > 0) {
            counts.append(counts.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("temper.tooltip.history." + name, String.format("%,d", count)));
        }
    }
}
