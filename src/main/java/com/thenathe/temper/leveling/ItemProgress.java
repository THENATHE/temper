package com.thenathe.temper.leveling;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.TemperTags;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Reads and changes the progress stored on an item. */
public final class ItemProgress {
    public record LevelUp(Holder<Enchantment> enchantment, int level) {
    }

    private ItemProgress() {
    }

    public static EnchantmentProgress get(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.PROGRESS, EnchantmentProgress.NONE);
    }

    private static void set(ItemStack stack, Map<ResourceKey<Enchantment>, Integer> points) {
        points.values().removeIf(value -> value <= 0);
        if (points.isEmpty()) {
            stack.remove(TemperComponents.PROGRESS);
        } else {
            stack.set(TemperComponents.PROGRESS, new EnchantmentProgress(points));
        }
    }

    /** Points this item needs to bring the enchantment to {@code level} from the level below. */
    public static int pointsNeeded(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        int factor = stack.is(TemperTags.LEVELS_AT_BASIC_RATE) ? 1 : Leveling.itemFactor(stack.getMaxDamage());
        return Leveling.pointsNeeded(factor, enchantment.value().getMaxCost(level));
    }

    /** False for enchantments that data packs exempt, and for items that never earn anything. */
    public static boolean levelsThroughUse(ItemStack stack, Holder<Enchantment> enchantment) {
        return !stack.is(TemperTags.STARTS_AT_MAXIMUM) && !enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS);
    }

    /** Gives every enchantment on the item the same number of points, and says which of them went up. */
    public static List<LevelUp> add(ItemStack stack, int amount) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (amount <= 0 || enchantments.isEmpty()) {
            return List.of();
        }
        EnchantmentProgress before = get(stack);
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>(before.points());
        List<LevelUp> levelUps = new ArrayList<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            ResourceKey<Enchantment> key = enchantment.unwrapKey().orElse(null);
            if (key == null || !levelsThroughUse(stack, enchantment)) {
                continue;
            }
            Leveling.Standing standing = settle(stack, enchantment, entry.getIntValue(), (long) before.of(key) + amount);
            points.put(key, standing.points());
            if (standing.level() > entry.getIntValue()) {
                levelUps.add(new LevelUp(enchantment, standing.level()));
            }
        }
        set(stack, points);
        if (!levelUps.isEmpty()) {
            EnchantmentHelper.updateEnchantments(stack, levels -> levelUps.forEach(up -> levels.set(up.enchantment(), up.level())));
        }
        return levelUps;
    }

    private static Leveling.Standing settle(ItemStack stack, Holder<Enchantment> enchantment, int level, long points) {
        return Leveling.settle(level, points, enchantment.value().getMaxLevel(), next -> pointsNeeded(stack, enchantment, next));
    }

    /** Found gear has been used before: each enchantment starts up to halfway to its next level. */
    public static void addPastUse(ItemStack stack, RandomSource random) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>(get(stack).points());
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int level = entry.getIntValue();
            if (level < enchantment.value().getMaxLevel() && levelsThroughUse(stack, enchantment)) {
                int half = pointsNeeded(stack, enchantment, level + 1) / 2;
                enchantment.unwrapKey().ifPresent(key -> points.putIfAbsent(key, random.nextInt(half + 1)));
            }
        }
        set(stack, points);
    }

    /** Forgets the progress of enchantments the item no longer has, so putting one back starts it afresh. */
    public static void forgetRemoved(ItemStack stack) {
        EnchantmentProgress progress = stack.get(TemperComponents.PROGRESS);
        if (progress == null) {
            return;
        }
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        EnchantmentProgress kept = progress.keeping(key -> enchantments.keySet().stream().anyMatch(enchantment -> enchantment.is(key)));
        if (kept != progress) {
            set(stack, new HashMap<>(kept.points()));
        }
    }

    /**
     * Gives the outcome of combining two items in an anvil the progress of both. {@code result} already holds the
     * merged levels; an enchantment that now has enough points for another level goes up at once.
     */
    public static void combine(ItemStack first, ItemStack second, ItemStack result) {
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>();
        ItemEnchantments.Mutable levels = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(result));
        for (Holder<Enchantment> enchantment : List.copyOf(levels.keySet())) {
            ResourceKey<Enchantment> key = enchantment.unwrapKey().orElse(null);
            if (key == null || !levelsThroughUse(result, enchantment)) {
                continue;
            }
            Leveling.Standing combined = Leveling.combine(standing(first, enchantment, key), standing(second, enchantment, key));
            // The level comes from the result: the anvil may have refused or capped what the second item offered.
            Leveling.Standing settled = combined.level() == levels.getLevel(enchantment)
                    ? settle(result, enchantment, combined.level(), combined.points())
                    : new Leveling.Standing(levels.getLevel(enchantment), 0);
            levels.set(enchantment, settled.level());
            points.put(key, settled.points());
        }
        EnchantmentHelper.setEnchantments(result, levels.toImmutable());
        set(result, points);
    }

    private static Leveling.Standing standing(ItemStack stack, Holder<Enchantment> enchantment, ResourceKey<Enchantment> key) {
        return new Leveling.Standing(EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment), get(stack).of(key));
    }
}
