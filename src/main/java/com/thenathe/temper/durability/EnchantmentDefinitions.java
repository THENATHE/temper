package com.thenathe.temper.durability;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.mixin.EnchantmentBuilderAccessor;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;
import net.minecraft.world.item.enchantment.effects.RemoveBinomial;

/**
 * Redefines Unbreaking, Mending and what animals' armour needs as a world loads its enchantments. The changed definitions reach clients with the
 * rest of the world's data.
 */
public final class EnchantmentDefinitions {
    /** What one level of the new Unbreaking costs to earn, on vanilla's scale of enchanting costs. */
    private static final Enchantment.Cost UNBREAKING_MAX_COST = Enchantment.dynamicCost(35, 20);
    private static final Enchantment.Cost UNBREAKING_MIN_COST = Enchantment.dynamicCost(5, 8);
    private static final int UNBREAKING_ANVIL_COST = 1;

    private EnchantmentDefinitions() {
    }

    public static void register() {
        EnchantmentEvents.MODIFY_WITH_LOOKUP.register((key, builder, source, lookup) -> {
            if (key.equals(Enchantments.UNBREAKING) && TemperConfig.get(Settings.UNBREAKING_UP_TO_FIVE)) {
                redefineUnbreaking(builder, TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS));
            }
            if (key.equals(Enchantments.MENDING) && TemperConfig.get(Settings.MENDING) == MendingMode.GROWS) {
                letMendingGrow(builder);
            }
            boolean worksOnFeet = key.equals(Enchantments.FROST_WALKER) || key.equals(Enchantments.SOUL_SPEED)
                    || key.equals(Enchantments.DEPTH_STRIDER);
            if (worksOnFeet && TemperConfig.get(Settings.ANIMAL_ARMOR_ENCHANTMENTS)) {
                letAnimalsUse(builder);
            }
        });
    }

    private static void redefineUnbreaking(Enchantment.Builder builder, boolean fiveNeverWears) {
        EnchantmentBuilderAccessor access = (EnchantmentBuilderAccessor) builder;
        Enchantment.EnchantmentDefinition old = access.temper$definition();
        access.temper$setDefinition(new Enchantment.EnchantmentDefinition(old.supportedItems(), old.primaryItems(), old.weight(), UnbreakingRule.MAX_LEVEL,
                UNBREAKING_MIN_COST, UNBREAKING_MAX_COST, UNBREAKING_ANVIL_COST, old.slots()));

        LevelBasedValue pastTheTop = LevelBasedValue.constant(UnbreakingRule.chanceToIgnore(UnbreakingRule.MAX_LEVEL + 1, fiveNeverWears));
        LevelBasedValue chance = LevelBasedValue.lookup(UnbreakingRule.chances(fiveNeverWears), pastTheTop);
        List<ConditionalEffect<EnchantmentValueEffect>> effects =
                effects(builder, EnchantmentEffectComponents.ITEM_DAMAGE);
        effects.clear();
        builder.withEffect(EnchantmentEffectComponents.ITEM_DAMAGE, new RemoveBinomial(chance));
    }

    private static void letMendingGrow(Enchantment.Builder builder) {
        EnchantmentBuilderAccessor access = (EnchantmentBuilderAccessor) builder;
        Enchantment.EnchantmentDefinition old = access.temper$definition();
        access.temper$setDefinition(new Enchantment.EnchantmentDefinition(old.supportedItems(), old.primaryItems(), old.weight(),
                MendingMode.GROWN_LEVEL, old.minCost(), old.maxCost(), old.anvilCost(), old.slots()));
        // Fabric only takes the builder's outcome if one of the builder's own methods was called.
        builder.exclusiveWith(access.temper$exclusiveSet());
    }

    /** These only work on feet, which animals' armour doesn't count as. The rest of what it takes works in any armour slot. */
    private static void letAnimalsUse(Enchantment.Builder builder) {
        EnchantmentBuilderAccessor access = (EnchantmentBuilderAccessor) builder;
        Enchantment.EnchantmentDefinition old = access.temper$definition();
        List<EquipmentSlotGroup> slots = Stream.concat(old.slots().stream(), Stream.of(EquipmentSlotGroup.BODY)).distinct().toList();
        access.temper$setDefinition(new Enchantment.EnchantmentDefinition(old.supportedItems(), old.primaryItems(), old.weight(),
                old.maxLevel(), old.minCost(), old.maxCost(), old.anvilCost(), slots));
        builder.exclusiveWith(access.temper$exclusiveSet());
    }

    private static <E> List<E> effects(Enchantment.Builder builder, DataComponentType<List<E>> type) {
        return ((EnchantmentBuilderAccessor) builder).temper$effects(type);
    }
}
