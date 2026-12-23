package com.thenathe.temper.client;

import com.thenathe.temper.compat.AttachedElytra;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/** Names what an elytra joined to a chestplate has of its own that works on the chestplate too. */
final class ElytraTooltip {
    private static final List<CustomEnchantment> SHOWN = List.of(CustomEnchantments.STREAMLINE, CustomEnchantments.CUSHION);

    private ElytraTooltip() {
    }

    static void add(ItemStack stack, HolderLookup.@Nullable Provider registries, List<Component> lines) {
        for (CustomEnchantment enchantment : SHOWN) {
            int level = AttachedElytra.level(stack, enchantment.key());
            if (level > 0 && registries != null) {
                registries.lookupOrThrow(Registries.ENCHANTMENT).get(enchantment.key()).ifPresent(holder -> lines.add(Component.translatable(
                        "temper.tooltip.on_elytra", Enchantment.getFullname(holder, level).getString()).withStyle(ChatFormatting.GRAY)));
            }
        }
    }
}
