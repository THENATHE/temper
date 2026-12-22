package com.thenathe.temper.durability;

import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * What Mending does for an item whose Unbreaking is at its maximum. Such an item hardly needs repairs, so Mending gives
 * it something else, as far as the settings say so. Nothing is stored on the item.
 */
public final class MendingPerks {
    private MendingPerks() {
    }

    public static boolean isEligible(ItemInstance item) {
        if (!TemperConfig.get(Settings.MENDING_PERKS) || TemperConfig.get(Settings.MENDING) == MendingMode.OFF) {
            return false;
        }
        boolean mends = false;
        boolean lasts = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : item.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            mends |= enchantment.is(Enchantments.MENDING);
            lasts |= enchantment.is(Enchantments.UNBREAKING) && entry.getIntValue() >= enchantment.value().getMaxLevel();
        }
        return mends && lasts;
    }

    /** What an experience orb is worth to someone, with a share more for each such item they hold or wear. */
    public static int experienceFor(LivingEntity entity, int value) {
        int percent = TemperConfig.get(Settings.MENDING_PERK_EXPERIENCE_PERCENT);
        if (percent == 0 || !TemperConfig.get(Settings.MENDING_PERKS)) {
            return value;
        }
        int items = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (isEligible(stack) && !BrokenItems.isBroken(stack)) {
                items++;
            }
        }
        return items == 0 ? value : withBonus(value, items * percent, entity.getRandom().nextFloat());
    }

    /**
     * Adds a percentage in whole points. What is left over becomes one more point with matching odds, so that small orbs
     * aren't left without their share.
     *
     * @param roll a random number from 0 up to, but not including, 1
     */
    static int withBonus(int value, int percent, float roll) {
        return (int) Math.min(Integer.MAX_VALUE, value + (long) ((long) value * percent / 100.0 + roll));
    }

    /**
     * The level that Looting counts at.
     *
     * @param roll a random number from 0 up to, but not including, 1, the same for everything one kill drops
     */
    public static int lootingLevel(Holder<Enchantment> enchantment, int level, LivingEntity killer, float roll) {
        if (level == 0 || !enchantment.is(Enchantments.LOOTING) || !raises(Settings.MENDING_PERK_LOOTING_PERCENT, roll)) {
            return level;
        }
        boolean fromEligible = enchantment.value().getSlotItems(killer).values().stream()
                .anyMatch(stack -> isEligible(stack) && !BrokenItems.isBroken(stack) && levelOn(stack, enchantment) == level);
        return fromEligible ? level + 1 : level;
    }

    /** The level that Fortune counts at. {@code roll} is as for {@link #lootingLevel}, for one block. */
    public static int fortuneLevel(Holder<Enchantment> enchantment, int level, ItemInstance tool, float roll) {
        boolean raised = level > 0 && enchantment.is(Enchantments.FORTUNE) && raises(Settings.MENDING_PERK_FORTUNE_PERCENT, roll) && isEligible(tool);
        return raised ? level + 1 : level;
    }

    private static int levelOn(ItemStack stack, Holder<Enchantment> enchantment) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(enchantment);
    }

    private static boolean raises(Setting<Integer> percent, float roll) {
        return succeeds(TemperConfig.get(percent), roll);
    }

    static boolean succeeds(int percent, float roll) {
        return roll * 100 < percent;
    }

    /** Whether time stands still for an item that lies in the world. */
    public static boolean neverDespawns(ItemEntity item) {
        return isLyingInWorld(item, Settings.MENDING_PERK_NO_DESPAWN);
    }

    /** Whether an item that lies in the world comes to no harm in fire and lava. */
    public static boolean isLavaProof(ItemEntity item) {
        return isLyingInWorld(item, Settings.MENDING_PERK_LAVA_PROOF);
    }

    private static boolean isLyingInWorld(ItemEntity item, Setting<Boolean> perk) {
        return !item.level().isClientSide() && TemperConfig.get(perk) && isEligible(item.getItem());
    }
}
