package com.thenathe.temper.enchantment;

import com.thenathe.temper.compat.AttachedElytra;
import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;

/**
 * Swiftness and Cushion on elytra. On a chestplate with an elytra joined to it they work whichever of the two has them,
 * at the higher level if both do.
 */
public final class ElytraEnchantments {
    private static final double DRAG_SHARE_PER_LEVEL = 0.08;
    private static final float CUSHION_SHARE_PER_LEVEL = 0.2F;
    /** What the game multiplies the speed of a glider by each tick. */
    private static final double GAME_HORIZONTAL_DRAG = 0.99F;
    private static final double GAME_VERTICAL_DRAG = 0.98F;

    private ElytraEnchantments() {
    }

    /** Whether this is on a chestplate from when it had an elytra joined to it, and has to wait for the next one. */
    public static boolean lackWings(ItemStack stack, Holder<Enchantment> enchantment) {
        return (enchantment.is(CustomEnchantments.CUSHION.key()) || enchantment.is(CustomEnchantments.SWIFTNESS.key()))
                && !stack.has(DataComponents.GLIDER) && !enchantment.value().canEnchant(stack);
    }

    private static int level(ItemStack wings, CustomEnchantment enchantment) {
        if (!CustomEnchantments.isEnabled(enchantment) || BrokenItems.isBroken(wings)
                || enchantment == CustomEnchantments.SWIFTNESS && !Swiftness.worksOn(wings)) {
            return 0;
        }
        return Math.max(CustomEnchantments.level(wings, enchantment), AttachedElytra.level(wings, enchantment.key()));
    }

    private static int wornLevel(LivingEntity wearer, CustomEnchantment enchantment) {
        int highest = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack worn = wearer.getItemBySlot(slot);
            if (LivingEntity.canGlideUsing(worn, slot)) {
                highest = Math.max(highest, level(worn, enchantment));
            }
        }
        return highest;
    }

    /** @param movement the speed of a glider after the game has slowed it down for this tick */
    public static Vec3 easeDrag(Vec3 movement, LivingEntity glider) {
        int level = wornLevel(glider, CustomEnchantments.SWIFTNESS);
        if (level == 0) {
            return movement;
        }
        double horizontal = eased(GAME_HORIZONTAL_DRAG, level) / GAME_HORIZONTAL_DRAG;
        return movement.multiply(horizontal, eased(GAME_VERTICAL_DRAG, level) / GAME_VERTICAL_DRAG, horizontal);
    }

    static double eased(double drag, int level) {
        return 1 - (1 - drag) * Math.max(0, 1 - level * DRAG_SHARE_PER_LEVEL);
    }

    /** What flying into a wall does to the wearer. The harder it would have been, the more Cushion learns from it. */
    public static float cushion(LivingEntity glider, float damage) {
        int level = wornLevel(glider, CustomEnchantments.CUSHION);
        if (level == 0) {
            return damage;
        }
        learn(glider, CustomEnchantments.CUSHION, Deed.FLIGHT_CRASH, Mth.ceil(damage));
        return damage * cushioned(level);
    }

    static float cushioned(int level) {
        return Math.max(0, 1 - level * CUSHION_SHARE_PER_LEVEL);
    }

    /** Gives points to the enchantment on whatever keeps the wearer in the air. */
    static void learn(LivingEntity glider, CustomEnchantment enchantment, Deed deed, int times) {
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack worn = glider.getItemBySlot(slot);
            if (times > 0 && LivingEntity.canGlideUsing(worn, slot)) {
                learn(glider, worn, enchantment, deed, times);
            }
        }
    }

    private static void learn(LivingEntity wearer, ItemStack wings, CustomEnchantment enchantment, Deed deed, int times) {
        if (level(wings, enchantment) == 0) {
            return;
        }
        Deeds.report(deed, wings, times, wearer);
        if (AttachedElytra.level(wings, enchantment.key()) > 0) {
            AttachedElytra.update(wings, wearer.registryAccess(), elytra -> Deeds.report(deed, elytra, times, wearer));
        }
    }
}
