package com.thenathe.temper.loot;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Makes creatures sure to drop the gear that is worth having, when that setting is on. */
public final class GuaranteedDrops {
    private static final float ALWAYS = 1.0F;

    private GuaranteedDrops() {
    }

    /** Gear counts if it carries more than the enchantments any table offers. */
    public static void markIfWorthwhile(Mob mob, EquipmentSlot slot) {
        if (isWorthwhile(mob.getItemBySlot(slot))) {
            mark(mob, slot);
        }
    }

    private static boolean isWorthwhile(ItemStack stack) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        boolean anyWillDo = !TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES);
        return enchantments.keySet().stream().anyMatch(enchantment -> anyWillDo || !enchantment.is(TemperTags.COMMON));
    }

    public static void markTrident(Mob mob) {
        if (mob.getMainHandItem().is(Items.TRIDENT)) {
            mark(mob, EquipmentSlot.MAINHAND);
        }
    }

    public static void mark(Mob mob, EquipmentSlot slot) {
        if (TemperConfig.get(Settings.SPECIAL_GEAR_ALWAYS_DROPS)) {
            mob.setDropChance(slot, ALWAYS);
        }
    }
}
