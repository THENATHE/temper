package com.thenathe.temper.durability;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Items that Mending kept in place at zero durability. Being broken isn't stored: it is simply having no durability
 * left, so whatever repairs the item restores it.
 */
public final class BrokenItems {
    private BrokenItems() {
    }

    public static boolean isBroken(ItemStack stack) {
        return stack.isBroken();
    }

    /**
     * Whether the name says so. Wings already stop working with one point left, and never lose that one. Armour with
     * wings attached, which other mods make, still protects at that point.
     */
    public static boolean looksBroken(ItemStack stack) {
        boolean justWings = stack.has(DataComponents.GLIDER) && !stack.is(TemperTags.LEVELS_AS_ARMOR);
        return isBroken(stack) || justWings && stack.nextDamageWillBreak();
    }

    /** Whether using the item does nothing. Broken armour can still be put on. */
    public static boolean refusesUse(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return isBroken(stack) && (equippable == null || !equippable.swappable());
    }

    /** Whether the item stays when it runs out of durability, rather than disappearing as in vanilla. */
    public static boolean staysWhenBroken(ItemStack stack) {
        return TemperConfig.get(Settings.MENDING) == MendingMode.KEEPS && hasMending(stack);
    }

    private static boolean hasMending(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.MENDING)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Creatures look at the held item themselves: a sheep at shears, a creeper at a fire starter. They never ask the
     * item, so a broken one has to be turned away before they see it.
     */
    public static boolean isBrokenHandTool(ItemStack stack) {
        return isBroken(stack) && (stack.is(Items.SHEARS) || stack.is(Items.BRUSH) || stack.is(ItemTags.CREEPER_IGNITERS));
    }
}
