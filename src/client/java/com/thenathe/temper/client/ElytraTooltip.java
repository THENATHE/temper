package com.thenathe.temper.client;

import com.thenathe.temper.compat.AttachedElytra;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Lists the enchantments of an elytra joined to a chestplate, which has them besides its own. */
final class ElytraTooltip {
    private ElytraTooltip() {
    }

    static void add(ItemStack stack, HolderLookup.@Nullable Provider registries, List<Component> lines) {
        if (registries == null) {
            return;
        }
        List<Component> enchantments = new ArrayList<>();
        EnchantmentTooltips.addAllOf(AttachedElytra.read(stack, registries), registries, enchantments::add);
        if (!enchantments.isEmpty()) {
            lines.add(CommonComponents.EMPTY);
            lines.add(Component.translatable("temper.tooltip.on_elytra").withStyle(ChatFormatting.GRAY));
            lines.addAll(enchantments);
        }
    }
}
