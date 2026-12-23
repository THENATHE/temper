package com.thenathe.temper;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** What enchantments are called on a particular item. A mace has no edge, so its Sharpness is shown as Blunted. */
public final class EnchantmentNames {
    private EnchantmentNames() {
    }

    private static boolean isBlunted(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.SHARPNESS) && stack.is(ItemTags.MACE_ENCHANTABLE) && TemperConfig.get(Settings.BLUNTED_MACES);
    }

    /** The name without a level. */
    public static Component of(ItemStack stack, Holder<Enchantment> enchantment) {
        return isBlunted(stack, enchantment) ? Component.translatable("temper.enchantment.blunted") : enchantment.value().description();
    }

    /** @param name what the game would call the enchantment, level included; kept unless the item calls for another */
    public static Component rename(ItemStack stack, Holder<Enchantment> enchantment, int level, Component name) {
        return isBlunted(stack, enchantment) ? full(stack, enchantment, level) : name;
    }

    /** The name with its level, in the colour the game gives it. */
    public static Component full(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        if (!isBlunted(stack, enchantment)) {
            return Enchantment.getFullname(enchantment, level);
        }
        return of(stack, enchantment).copy().withStyle(ChatFormatting.GRAY)
                .append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + level));
    }
}
