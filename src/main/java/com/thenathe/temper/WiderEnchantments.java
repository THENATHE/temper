package com.thenathe.temper;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.Swiftness;
import net.fabricmc.fabric.api.item.v1.EnchantingContext;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Enchantments that Temper lets items take beyond what the game's data says: axes, tridents, maces and spears take what
 * swords do, except Sweeping Edge, because only swords sweep. Bows and crossbows share theirs, and animals' armour takes
 * some of what players' armour does. The data itself stays as it is, so
 * loot and mob equipment never roll these; only the table, the anvil and {@code /enchant} ask here.
 */
public final class WiderEnchantments {
    private static final Item TYPICAL_SWORD = Items.DIAMOND_SWORD;
    private static final Item TYPICAL_TOOL = Items.DIAMOND_PICKAXE;

    private WiderEnchantments() {
    }

    public static boolean accepts(ItemStack stack, Holder<Enchantment> enchantment) {
        return !Swiftness.isIdleOn(stack, enchantment) && (stack.canBeEnchantedWith(enchantment, EnchantingContext.ACCEPTABLE) || isOnlyAcceptedHere(stack, enchantment));
    }

    /** True if the item can take the enchantment because of Temper and for no other reason. */
    public static boolean isOnlyAcceptedHere(ItemStack stack, Holder<Enchantment> enchantment) {
        if (enchantment.value().canEnchant(stack)) {
            return false;
        }
        return takesSwordEnchantments(stack) && !enchantment.is(Enchantments.SWEEPING_EDGE) && fits(enchantment, TYPICAL_SWORD)
                || isSharedByRangedWeapons(stack, enchantment)
                || isForAnimalArmor(stack, enchantment)
                || isForJoinedWings(stack, enchantment);
    }

    private static boolean isSharedByRangedWeapons(ItemStack stack, Holder<Enchantment> enchantment) {
        return TemperConfig.get(Settings.SHARED_RANGED_ENCHANTMENTS)
                && (stack.is(ItemTags.BOW_ENCHANTABLE) && enchantment.is(TemperTags.ON_BOWS)
                || stack.is(ItemTags.CROSSBOW_ENCHANTABLE) && enchantment.is(TemperTags.ON_CROSSBOWS));
    }

    private static boolean isForAnimalArmor(ItemStack stack, Holder<Enchantment> enchantment) {
        return TemperConfig.get(Settings.ANIMAL_ARMOR_ENCHANTMENTS) && stack.is(TemperTags.ANIMAL_ARMOR) && enchantment.is(TemperTags.ON_ANIMAL_ARMOR)
                && !freezesTheWearersWater(stack, enchantment);
    }

    /** A nautilus lives in the water that Frost Walker would turn to ice. */
    public static boolean freezesTheWearersWater(ItemInstance stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.FROST_WALKER) && stack.is(TemperTags.NAUTILUS_ARMOR);
    }

    /** A chestplate that another mod joined an elytra to can have what only the elytra could. */
    private static boolean isForJoinedWings(ItemStack stack, Holder<Enchantment> enchantment) {
        return stack.has(DataComponents.GLIDER) && fits(enchantment, Items.ELYTRA);
    }

    /** Whether the enchantment is about fighting: a sword takes it and a pickaxe doesn't, which rules out Unbreaking and the like. */
    public static boolean isSwordStat(Holder<Enchantment> enchantment) {
        return fits(enchantment, TYPICAL_SWORD) && !fits(enchantment, TYPICAL_TOOL)
                && !enchantment.is(Enchantments.SWEEPING_EDGE) && !enchantment.is(EnchantmentTags.CURSE);
    }

    private static boolean fits(Holder<Enchantment> enchantment, Item item) {
        return enchantment.value().getSupportedItems().contains(BuiltInRegistries.ITEM.wrapAsHolder(item));
    }

    private static boolean takesSwordEnchantments(ItemStack stack) {
        return stack.is(ItemTags.AXES) && TemperConfig.get(Settings.SWORD_ENCHANTMENTS_ON_AXES)
                || stack.is(Items.TRIDENT) && TemperConfig.get(Settings.SWORD_ENCHANTMENTS_ON_TRIDENTS)
                || stack.is(ItemTags.MACE_ENCHANTABLE) && TemperConfig.get(Settings.SWORD_ENCHANTMENTS_ON_MACES)
                || stack.is(ItemTags.SPEARS) && TemperConfig.get(Settings.SWORD_ENCHANTMENTS_ON_SPEARS);
    }

    public static boolean isMendingWithInfinity(Holder<Enchantment> first, Holder<Enchantment> second) {
        return TemperConfig.get(Settings.MENDING_WITH_INFINITY)
                && (first.is(Enchantments.MENDING) && second.is(Enchantments.INFINITY)
                || first.is(Enchantments.INFINITY) && second.is(Enchantments.MENDING));
    }
}
