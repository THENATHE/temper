package com.thenathe.temper.leveling;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.durability.MendingRepair;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.swapping.RestingEnchantments;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Reads and changes the progress stored on an item. */
public final class ItemProgress {
    public record LevelUp(Holder<Enchantment> enchantment, int level) {
    }

    private ItemProgress() {
    }

    public static UseProgress get(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.PROGRESS, UseProgress.NONE);
    }

    private static void set(ItemStack stack, Map<ResourceKey<Enchantment>, Integer> points) {
        points.values().removeIf(value -> value <= 0);
        if (points.isEmpty()) {
            stack.remove(TemperComponents.PROGRESS);
        } else {
            stack.set(TemperComponents.PROGRESS, new UseProgress(points));
        }
    }

    /** Points this item needs to bring the enchantment to {@code level} from the level below. */
    public static int pointsNeeded(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        if (enchantment.is(Enchantments.MENDING)) {
            return scaled(MendingRepair.pointsToGrow(stack.getMaxDamage(), TemperConfig.get(Settings.MENDING_GROWTH_REPAIRS)));
        }
        return Leveling.sped(scaled(Leveling.pointsNeeded(factor(stack), enchantment.value().getMaxCost(level))), speed(stack));
    }

    private static int scaled(int points) {
        return Leveling.scaled(points, TemperConfig.get(Settings.LEVELING_COST_PERCENT));
    }

    private static int factor(ItemStack stack) {
        return stack.is(TemperTags.LEVELS_AT_BASIC_RATE) ? 1 : Leveling.itemFactor(stack.getMaxDamage());
    }

    private static int speed(ItemStack stack) {
        return TemperConfig.get(Settings.GOLD_LEVELS_FASTER) && stack.is(TemperTags.LEVELS_AS_GOLD) ? TemperConfig.get(Settings.GOLD_LEVELING_SPEED) : 1;
    }

    /**
     * Fits the progress on {@code after} to what that item needs, once {@code before} has been turned into it. Each
     * enchantment stays as far along as it was, whatever the two items need for a level.
     */
    public static void refit(ItemStack before, ItemStack after) {
        double share = (double) (factor(after) * speed(before)) / (factor(before) * speed(after));
        double mendingShare = (double) after.getMaxDamage() / Math.max(1, before.getMaxDamage());
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>(get(after).points());
        points.replaceAll((key, value) -> (int) (value * (key.equals(Enchantments.MENDING) ? mendingShare : share)));
        set(after, points);
    }

    /**
     * False for enchantments that data packs exempt, and for items that never earn anything. Swiftness learns from
     * distance, which it can on any item.
     */
    public static boolean holdsProgress(ItemStack stack, Holder<Enchantment> enchantment) {
        return (!stack.is(TemperTags.STARTS_AT_MAXIMUM) || enchantment.is(CustomEnchantments.SWIFTNESS.key())) && !enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS);
    }

    /** Whether there is a level left to work towards. One at its maximum, or above it, is done. */
    public static boolean canProgress(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        return level < enchantment.value().getMaxLevel() && holdsProgress(stack, enchantment);
    }

    /** Mending is the exception: where it has levels, it earns them from repairs. What is switched off earns nothing. */
    public static boolean levelsThroughUse(ItemStack stack, Holder<Enchantment> enchantment) {
        return holdsProgress(stack, enchantment) && !enchantment.is(Enchantments.MENDING) && !CustomEnchantments.isSwitchedOff(enchantment);
    }

    /** Gives every active enchantment on the item the same number of points, and says which of them went up. */
    public static List<LevelUp> add(ItemStack stack, int amount) {
        return add(stack, enchantment -> amount);
    }

    /** Gives each active enchantment on the item the points that {@code points} says, and says which of them went up. */
    public static List<LevelUp> add(ItemStack stack, ToIntFunction<Holder<Enchantment>> points) {
        return addTo(stack, enchantment -> levelsThroughUse(stack, enchantment) ? points.applyAsInt(enchantment) : 0);
    }

    /** Gives Mending a point for each point of durability an anvil restored, in the mode where it grows. */
    public static List<LevelUp> addRepair(ItemStack stack, int restored) {
        if (TemperConfig.get(Settings.MENDING) != MendingMode.GROWS) {
            return List.of();
        }
        return addTo(stack, enchantment -> enchantment.is(Enchantments.MENDING) && holdsProgress(stack, enchantment) ? restored : 0);
    }

    private static List<LevelUp> addTo(ItemStack stack, ToIntFunction<Holder<Enchantment>> earned) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return List.of();
        }
        UseProgress before = get(stack);
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>(before.points());
        List<LevelUp> levelUps = new ArrayList<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            ResourceKey<Enchantment> key = enchantment.unwrapKey().orElse(null);
            int amount = earned.applyAsInt(enchantment);
            if (key == null || amount <= 0) {
                continue;
            }
            Leveling.Standing standing = settle(stack, enchantment, entry.getIntValue(), (long) before.of(key) + amount);
            points.put(key, standing.points());
            if (standing.level() > entry.getIntValue()) {
                levelUps.add(new LevelUp(enchantment, standing.level()));
                if (standing.level() == enchantment.value().getMaxLevel()) {
                    EarnedMaximums.note(stack, key);
                }
            }
        }
        if (!points.equals(before.points())) {
            set(stack, points);
        }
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
        // Mending's second level has to be earned, however the item was made.
        if (TemperConfig.get(Settings.MENDING) == MendingMode.GROWS && MendingRepair.levelOn(stack) > 1) {
            EnchantmentHelper.updateEnchantments(stack, levels -> List.copyOf(levels.keySet()).stream()
                    .filter(enchantment -> enchantment.is(Enchantments.MENDING)).forEach(mending -> levels.set(mending, 1)));
        }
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
        UseProgress progress = stack.get(TemperComponents.PROGRESS);
        if (progress == null) {
            return;
        }
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        RestingEnchantments resting = RestingEnchantments.on(stack);
        UseProgress kept = progress.keeping(key -> resting.has(key) || enchantments.keySet().stream().anyMatch(enchantment -> enchantment.is(key)));
        if (kept != progress) {
            set(stack, new HashMap<>(kept.points()));
        }
    }

    /** Sets how far an enchantment on the item, active or at rest, is towards its next level. */
    public static void put(ItemStack stack, ResourceKey<Enchantment> enchantment, int points) {
        Map<ResourceKey<Enchantment>, Integer> all = new HashMap<>(get(stack).points());
        all.put(enchantment, points);
        set(stack, all);
    }

    public static void forget(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>(get(stack).points());
        points.remove(enchantment);
        set(stack, points);
    }

    /** Brings everything on the item, active or at rest, to its maximum. What is above it stays there. */
    public static void maximize(ItemStack stack, HolderLookup.Provider registries) {
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(stack).levels());
        HolderLookup<Enchantment> known = registries.lookupOrThrow(Registries.ENCHANTMENT);
        resting.replaceAll((key, level) -> known.get(key).map(enchantment -> Math.max(level, enchantment.value().getMaxLevel())).orElse(level));
        RestingEnchantments.put(stack, resting);
        EnchantmentHelper.updateEnchantments(stack, levels -> List.copyOf(levels.keySet())
                .forEach(enchantment -> levels.set(enchantment, Math.max(levels.getLevel(enchantment), enchantment.value().getMaxLevel()))));
        set(stack, new HashMap<>());
    }

    /**
     * Gives the outcome of combining two items in an anvil the progress of both, and what either has at rest.
     * {@code result} already holds the merged levels; an enchantment that now has enough points for another level goes
     * up at once.
     *
     * @param setAside enchantments of the second item that exclude something on the first, and go on at rest
     */
    public static void combine(ItemStack first, ItemStack second, ItemStack result, Set<ResourceKey<Enchantment>> setAside,
            HolderLookup.Provider registries) {
        Map<ResourceKey<Enchantment>, Integer> points = new HashMap<>();
        Set<ResourceKey<Enchantment>> toRest = new HashSet<>(setAside);
        toRest.addAll(RestingEnchantments.on(first).levels().keySet());
        toRest.addAll(RestingEnchantments.on(second).levels().keySet());
        toRest.addAll(RestingEnchantments.on(result).levels().keySet());

        ItemEnchantments.Mutable levels = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(result));
        for (Holder<Enchantment> enchantment : List.copyOf(levels.keySet())) {
            ResourceKey<Enchantment> key = enchantment.unwrapKey().orElse(null);
            if (key == null) {
                continue;
            }
            // The level comes from the result: the anvil may have refused or capped what the second item offered. It
            // doesn't look at what is at rest, though.
            int level = toRest.remove(key) ? combinedLevel(first, second, enchantment, key) : levels.getLevel(enchantment);
            Leveling.Standing settled = combined(first, second, result, enchantment, key, level);
            levels.set(enchantment, settled.level());
            points.put(key, settled.points());
        }

        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>();
        HolderLookup<Enchantment> known = registries.lookupOrThrow(Registries.ENCHANTMENT);
        for (ResourceKey<Enchantment> key : toRest) {
            Holder<Enchantment> enchantment = known.get(key).orElse(null);
            Leveling.Standing standing = enchantment == null
                    ? Leveling.combine(standing(first, key), standing(second, key))
                    : combined(first, second, result, enchantment, key, combinedLevel(first, second, enchantment, key));
            resting.put(key, standing.level());
            points.put(key, standing.points());
        }
        // What only the second item had stays switched off as well.
        Set<ResourceKey<Enchantment>> off = new HashSet<>(RestingEnchantments.on(first).switchedOff());
        off.addAll(RestingEnchantments.on(second).switchedOff());
        RestingEnchantments.put(result, resting, off);
        EnchantmentHelper.setEnchantments(result, levels.toImmutable());
        set(result, points);
    }

    private static Leveling.Standing combined(ItemStack first, ItemStack second, ItemStack result, Holder<Enchantment> enchantment,
            ResourceKey<Enchantment> key, int level) {
        if (!holdsProgress(result, enchantment)) {
            return new Leveling.Standing(level, 0);
        }
        Leveling.Standing combined = Leveling.combine(standing(first, key), standing(second, key));
        return combined.level() == level ? settle(result, enchantment, level, combined.points()) : new Leveling.Standing(level, 0);
    }

    /** The higher level of the two, but the second item can't bring one above the maximum, as in any anvil. */
    private static int combinedLevel(ItemStack first, ItemStack second, Holder<Enchantment> enchantment, ResourceKey<Enchantment> key) {
        return Math.max(standing(first, key).level(), Math.min(standing(second, key).level(), enchantment.value().getMaxLevel()));
    }

    /** How far an item has come with an enchantment, active or at rest. */
    private static Leveling.Standing standing(ItemStack stack, ResourceKey<Enchantment> key) {
        int level = RestingEnchantments.on(stack).of(key);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            if (entry.getKey().is(key)) {
                level = Math.max(level, entry.getIntValue());
            }
        }
        return new Leveling.Standing(level, get(stack).of(key));
    }
}
