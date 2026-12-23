package com.thenathe.temper;

import com.thenathe.temper.enchantment.EffectiveLevels;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The names Temper's tooltips and screens draw for enchantments, which depend on the item: a pinnacle can give one a name
 * of its own. Nothing here is ever stored, so the item, commands and other mods only know the real enchantment.
 */
public final class EnchantmentNames {
    private EnchantmentNames() {
    }

    /** The name to draw for an enchantment on this item, without its level. */
    public static Component of(ItemStack stack, Holder<Enchantment> enchantment) {
        return ownName(stack, enchantment).orElse(enchantment.value().description());
    }

    /** The name that replaces the enchantment's and its level, or empty if this item shows the ordinary one. */
    public static Optional<Component> ownName(ItemStack stack, Holder<Enchantment> enchantment) {
        return key(stack, enchantment).map(Component::translatable);
    }

    /** What a renamed enchantment does, and which one it really is, at the level it works at. */
    public static Optional<Component> ownDescription(ItemStack stack, Holder<Enchantment> enchantment) {
        return key(stack, enchantment).map(key -> {
            int level = EffectiveLevels.of(enchantment, stack, levelOn(stack, enchantment));
            return Component.translatable("temper.enchantment.really", Component.translatable(key + ".desc"),
                    Enchantment.getFullname(enchantment, level).getString());
        });
    }

    private static Optional<String> key(ItemStack stack, Holder<Enchantment> enchantment) {
        return BehaviourPinnacles.shownName(enchantment, stack, levelOn(stack, enchantment)).map(name -> "temper.pinnacle." + name);
    }

    private static int levelOn(ItemStack stack, Holder<Enchantment> enchantment) {
        int active = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
        return active > 0 ? active : enchantment.unwrapKey().map(RestingEnchantments.on(stack)::of).orElse(0);
    }
}
