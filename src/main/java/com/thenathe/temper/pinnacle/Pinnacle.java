package com.thenathe.temper.pinnacle;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.compat.TaxFreeLevels;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.enchantment.ElytraEnchantments;
import com.thenathe.temper.enchantment.Swiftness;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.ItemProgress.LevelUp;
import com.thenathe.temper.pinnacle.PinnacleRules.Kind;
import com.thenathe.temper.pinnacle.PinnacleRules.Levels;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import com.thenathe.temper.pinnacle.PinnacleRules.Verdict;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.RestingEnchantments;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** Pinnacle upgrades: a finished item gets one enchantment to one level above its maximum. */
public final class Pinnacle {
    /** @param item what the enchantment is on, or null where that makes no difference */
    private record Traits(@Nullable ItemStack item) implements PinnacleRules.Traits<Holder<Enchantment>> {
        @Override
        public int maxLevel(Holder<Enchantment> enchantment) {
            return enchantment.value().getMaxLevel();
        }

        @Override
        public boolean isCurse(Holder<Enchantment> enchantment) {
            return enchantment.is(EnchantmentTags.CURSE);
        }

        @Override
        public boolean isExcluded(Holder<Enchantment> enchantment) {
            return DisabledEnchantments.isDisabled(enchantment)
                    || isListed(enchantment) && !mendingHasLevels(enchantment) && !isPickedAnyway(enchantment);
        }

        private boolean isListed(Holder<Enchantment> enchantment) {
            List<Identifier> excluded = TemperConfig.get(Settings.PINNACLE_EXCLUDED);
            return enchantment.unwrapKey().filter(key -> excluded.contains(key.identifier())).isPresent();
        }

        /** In the modes where an upgrade makes Mending repair with experience. */
        private boolean mendingHasLevels(Holder<Enchantment> enchantment) {
            return enchantment.is(Enchantments.MENDING) && TemperConfig.get(Settings.MENDING).hasLevels();
        }

        /**
         * Temper's own enchantments, those on the list of exclusions that an upgrade gives something worth having, and
         * Soul Speed if the settings say so.
         */
        @Override
        public boolean isOptional(Holder<Enchantment> enchantment) {
            return mendingHasLevels(enchantment) || CustomEnchantments.isCustom(enchantment)
                    || isListed(enchantment) && isPickedAnyway(enchantment)
                    || enchantment.is(Enchantments.SOUL_SPEED) && !TemperConfig.get(Settings.PINNACLE_REQUIRES_SOUL_SPEED);
        }

        /** Thorns on the list only gains strength on an animal's armour, but its switch lets upgrades pick it there too. */
        private boolean isPickedAnyway(Holder<Enchantment> enchantment) {
            return hasBehaviour(enchantment) || item != null && item.is(TemperTags.ANIMAL_ARMOR) && BehaviourPinnacles.isOn(enchantment);
        }

        @Override
        public boolean isWorthRaisingFromOne(Holder<Enchantment> enchantment) {
            return mendingHasLevels(enchantment) || hasBehaviour(enchantment)
                    || enchantment.is(Enchantments.SILK_TOUCH) && TemperConfig.get(Settings.SILK_TOUCH_PINNACLE);
        }

        /** Another level of Unbreaking is wasted on an item that already never wears out. */
        @Override
        public boolean isWorthRaising(Holder<Enchantment> enchantment) {
            boolean neverWears = TemperConfig.get(Settings.UNBREAKING_UP_TO_FIVE) && TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS);
            return maxLevel(enchantment) < Enchantment.MAX_LEVEL && !(neverWears && enchantment.is(Enchantments.UNBREAKING));
        }

        @Override
        public boolean areCompatible(Holder<Enchantment> first, Holder<Enchantment> second) {
            return Enchantment.areCompatible(first, second);
        }

        @Override
        public boolean isSwitchedOff(Holder<Enchantment> enchantment) {
            return item != null && enchantment.unwrapKey().filter(RestingEnchantments.on(item)::isSwitchedOff).isPresent();
        }

        @Override
        public Purpose purpose(Holder<Enchantment> enchantment) {
            CustomEnchantment custom = CustomEnchantments.get(enchantment);
            if (custom != null) {
                return custom.purpose();
            }
            if (enchantment.is(Enchantments.UNBREAKING)) {
                return Purpose.DURABILITY;
            }
            if (enchantment.is(Enchantments.EFFICIENCY) || enchantment.is(Enchantments.FORTUNE) || enchantment.is(Enchantments.SILK_TOUCH)) {
                return Purpose.UTILITY;
            }
            if (enchantment.is(Enchantments.LOYALTY) || enchantment.is(Enchantments.RIPTIDE) || enchantment.is(Enchantments.CHANNELING)) {
                return Purpose.THROWING;
            }
            boolean combat = enchantment.is(Enchantments.IMPALING) || WiderEnchantments.isSwordStat(enchantment);
            return combat ? Purpose.COMBAT : Purpose.OTHER;
        }

        private boolean hasBehaviour(Holder<Enchantment> enchantment) {
            return item == null ? BehaviourPinnacles.isOn(enchantment) : BehaviourPinnacles.replacesLevel(enchantment, item);
        }
    }

    private static final Traits TRAITS = new Traits(null);

    private Pinnacle() {
    }

    private static Kind kind(ItemStack stack) {
        if (stack.is(ItemTags.AXES)) {
            return Kind.AXE;
        }
        return stack.is(Items.TRIDENT) ? Kind.TRIDENT : Kind.ORDINARY;
    }

    /** While swapping is off, what an item has at rest is out of the game's sight altogether. */
    private static Levels<Holder<Enchantment>> levels(ItemStack stack, HolderLookup.Provider registries) {
        Map<Holder<Enchantment>, Integer> resting = EnchantmentSwaps.areOn() ? EnchantmentSwaps.resting(stack, registries) : new HashMap<>();
        resting.keySet().removeAll(EnchantmentSwaps.switchedOff(stack, registries).keySet());
        resting.keySet().removeIf(CustomEnchantments::isSwitchedOff);
        resting.replaceAll(Pinnacle::meaningful);
        return new Levels<>(present(stack, registries), resting);
    }

    /** What is active, along with what the player switched off, which must not make an item any easier to finish. */
    private static Map<Holder<Enchantment>, Integer> present(ItemStack stack, HolderLookup.Provider registries) {
        Map<Holder<Enchantment>, Integer> levels = active(stack);
        EnchantmentSwaps.switchedOff(stack, registries).forEach((enchantment, level) -> {
            if (!isIdle(stack, enchantment, level)) {
                levels.put(enchantment, meaningful(enchantment, level));
            }
        });
        return levels;
    }

    /** Without those of Temper's own that are switched off or have no use on the item, which neither help nor hinder an upgrade. */
    private static Map<Holder<Enchantment>, Integer> active(ItemStack stack) {
        Map<Holder<Enchantment>, Integer> levels = new LinkedHashMap<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            if (!isIdle(stack, entry.getKey(), entry.getIntValue())) {
                levels.put(entry.getKey(), meaningful(entry.getKey(), entry.getIntValue()));
            }
        }
        return levels;
    }

    private static boolean isIdle(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        return CustomEnchantments.isSwitchedOff(enchantment) || Swiftness.isIdleOn(stack, enchantment)
                || ElytraEnchantments.lackWings(stack, enchantment) && level <= enchantment.value().getMaxLevel();
    }

    /**
     * Levels of Mending, Silk Touch and a single-level enchantment with a behaviour that the settings give no meaning at
     * the moment don't count as raised, and so aren't put back either. The item keeps them for when the settings change
     * again.
     */
    private static int meaningful(Holder<Enchantment> enchantment, int level) {
        return canPassMaximum(enchantment) ? level : Math.min(level, enchantment.value().getMaxLevel());
    }

    private static boolean canPassMaximum(Holder<Enchantment> enchantment) {
        boolean needsMeaning = enchantment.is(Enchantments.MENDING) || enchantment.is(Enchantments.SILK_TOUCH)
                || TRAITS.maxLevel(enchantment) == 1 && BehaviourPinnacles.exists(enchantment);
        return !needsMeaning || TRAITS.isWorthRaisingFromOne(enchantment);
    }

    /** Whether this level counts as raised by an upgrade. */
    public static boolean isRaised(Holder<Enchantment> enchantment, int level) {
        return meaningful(enchantment, level) > enchantment.value().getMaxLevel();
    }

    /** Only a single piece of gear that wears out, or that an animal wears, can be upgraded; for anything else this is empty. */
    public static Optional<Verdict<Holder<Enchantment>>> judge(ItemStack stack, HolderLookup.Provider registries) {
        if (!TemperConfig.get(Settings.PINNACLE) || !canBeFinished(stack)) {
            return Optional.empty();
        }
        return Optional.of(PinnacleRules.judge(kind(stack), levels(stack, registries), applicable(stack, registries),
                TemperConfig.get(Settings.PINNACLE_PER_ITEM), new Traits(stack)));
    }

    public static boolean canBeFinished(ItemStack stack) {
        return (stack.isDamageableItem() || stack.is(TemperTags.ANIMAL_ARMOR) || stack.is(ItemTags.HARNESSES)) && stack.getMaxStackSize() == 1;
    }

    /** What Temper lets items take on top is a choice, except on animals' armour, where a tag says what is needed. */
    private static boolean isApplicable(ItemStack stack, Holder<Enchantment> enchantment) {
        boolean fits = enchantment.value().canEnchant(stack);
        if (stack.is(TemperTags.ANIMAL_ARMOR)) {
            return enchantment.is(TemperTags.NEEDED_ON_ANIMAL_ARMOR) && (fits || WiderEnchantments.isOnlyAcceptedHere(stack, enchantment));
        }
        return fits;
    }

    private static List<Holder<Enchantment>> applicable(ItemStack stack, HolderLookup.Provider registries) {
        return registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(enchantment -> isApplicable(stack, enchantment))
                .<Holder<Enchantment>>map(enchantment -> enchantment)
                .toList();
    }

    public static boolean isReady(ItemStack stack, HolderLookup.Provider registries) {
        return judge(stack, registries).filter(Verdict::isReady).isPresent();
    }

    /** Whether the item has something on it for this purpose, for telling combat axes from utility axes. */
    public static boolean serves(ItemStack stack, Purpose purpose, HolderLookup.Provider registries) {
        return present(stack, registries).keySet().stream().anyMatch(enchantment -> TRAITS.purpose(enchantment) == purpose);
    }

    /** True if an upgrade has raised something that is active on the item. */
    public static boolean isPinnacle(ItemStack stack) {
        return !PinnacleRules.raised(new Levels<>(active(stack)), TRAITS).isEmpty();
    }

    /** Whether a pinnacle item has all the upgrades it can take, so that another one could at most move a level elsewhere. */
    static boolean isComplete(ItemStack stack, HolderLookup.Provider registries) {
        return TemperConfig.get(Settings.PINNACLE) && canBeFinished(stack)
                && PinnacleRules.isComplete(kind(stack), levels(stack, registries), applicable(stack, registries),
                        TemperConfig.get(Settings.PINNACLE_PER_ITEM), new Traits(stack));
    }

    /** Brings everything on the item to its maximum and adds what it still needs for an upgrade. */
    public static void finish(ItemStack stack, HolderLookup.Provider registries) {
        ItemProgress.maximize(stack, registries);
        if (canBeFinished(stack)) {
            Map<Holder<Enchantment>, Integer> before = present(stack, registries);
            Map<Holder<Enchantment>, Integer> after = PinnacleRules.finish(kind(stack), before, applicable(stack, registries),
                    Comparator.comparing(Holder::getRegisteredName), new Traits(stack));
            writeActive(stack, before, after);
        }
    }

    /**
     * Raises one enchantment above its maximum outside the smithing table: for free, whatever the item lacks, and
     * without regard to how many it may have.
     *
     * @param wanted the one to raise, active or at rest; if empty, a random active one that an upgrade could pick
     * @return what was raised, with its new level, or empty if there was nothing
     */
    public static Optional<LevelUp> raise(ItemStack stack, Optional<Holder<Enchantment>> wanted, HolderLookup.Provider registries, RandomSource random) {
        Levels<Holder<Enchantment>> levels = levels(stack, registries);
        Optional<Holder<Enchantment>> picked = wanted.isPresent()
                ? wanted.filter(enchantment -> canBeRaisedByName(levels, enchantment))
                : Util.getRandomSafe(PinnacleRules.raisable(kind(stack), levels.active(), new Traits(stack)), random);
        return picked.map(enchantment -> {
            int level = TRAITS.maxLevel(enchantment) + 1;
            if (levels.active().containsKey(enchantment)) {
                EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.set(enchantment, level));
            } else {
                enchantment.unwrapKey().ifPresent(key -> EnchantmentSwaps.rest(stack, key, level));
            }
            enchantment.unwrapKey().ifPresent(key -> ItemProgress.forget(stack, key));
            return new LevelUp(enchantment, level);
        });
    }

    private static boolean canBeRaisedByName(Levels<Holder<Enchantment>> levels, Holder<Enchantment> enchantment) {
        Integer level = levels.active().getOrDefault(enchantment, levels.resting().get(enchantment));
        return level != null && !isRaised(enchantment, level) && canPassMaximum(enchantment)
                && !TRAITS.isCurse(enchantment) && TRAITS.maxLevel(enchantment) < Enchantment.MAX_LEVEL;
    }

    /** Writes only the levels that differ, so that those {@link #meaningful} hides stay as they are. */
    private static void writeActive(ItemStack stack, Map<Holder<Enchantment>, Integer> before, Map<Holder<Enchantment>, Integer> after) {
        Map<Holder<Enchantment>, Integer> changed = new LinkedHashMap<>(after);
        changed.entrySet().removeAll(before.entrySet());
        Map<ResourceKey<Enchantment>, Integer> outOfAction = new HashMap<>(RestingEnchantments.on(stack).levels());
        changed.entrySet().removeIf(entry -> {
            ResourceKey<Enchantment> key = entry.getKey().unwrapKey().filter(RestingEnchantments.on(stack)::isSwitchedOff).orElse(null);
            return key != null && outOfAction.put(key, entry.getValue()) != null;
        });
        RestingEnchantments.put(stack, outOfAction);
        EnchantmentHelper.updateEnchantments(stack, enchantments -> changed.forEach(enchantments::set));
    }

    private static void writeResting(ItemStack stack, Map<Holder<Enchantment>, Integer> before, Map<Holder<Enchantment>, Integer> after) {
        Map<ResourceKey<Enchantment>, Integer> levels = new HashMap<>(RestingEnchantments.on(stack).levels());
        after.forEach((enchantment, level) -> {
            if (!level.equals(before.get(enchantment))) {
                enchantment.unwrapKey().ifPresent(key -> levels.put(key, level));
            }
        });
        RestingEnchantments.put(stack, levels);
    }

    /** What the next upgrade of this item costs in levels. */
    public static int price(ItemStack stack) {
        long price = TemperConfig.get(Settings.PINNACLE_BASE_COST)
                + (long) TemperConfig.get(Settings.PINNACLE_COST_STEP) * history(stack).upgrades();
        return (int) Math.clamp(price, 0, Integer.MAX_VALUE);
    }

    private static PinnacleHistory history(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.PINNACLE_HISTORY, PinnacleHistory.NONE);
    }

    /** What a smithing table shows: the item as it is. Which enchantment goes up is only decided once it is paid for. */
    static ItemStack preview(ItemStack stack) {
        ItemStack preview = stack.copyWithCount(1);
        preview.set(TemperComponents.PINNACLE_PREVIEW, Unit.INSTANCE);
        return preview;
    }

    public static boolean isPreview(ItemStack stack) {
        return stack.has(TemperComponents.PINNACLE_PREVIEW);
    }

    public static boolean canAfford(Player player, ItemStack preview) {
        return player.hasInfiniteMaterials() || player.experienceLevel >= price(preview);
    }

    /**
     * Turns a preview into the upgraded item and takes the payment. Every way of taking the result comes through here,
     * and a second call does nothing, because the first leaves no preview behind.
     */
    public static void complete(ServerPlayer player, ItemStack stack) {
        if (!isPreview(stack)) {
            return;
        }
        int price = price(stack);
        stack.remove(TemperComponents.PINNACLE_PREVIEW);
        Levels<Holder<Enchantment>> before = levels(stack, player.registryAccess());
        Levels<Holder<Enchantment>> after = PinnacleRules.upgrade(kind(stack), before,
                TemperConfig.get(Settings.PINNACLE_PER_ITEM), new Traits(stack), player.getRandom()::nextInt);
        writeActive(stack, before.active(), after.active());
        writeResting(stack, before.resting(), after.resting());
        PinnacleHistory history = history(stack).next();
        stack.set(TemperComponents.PINNACLE_HISTORY, history);
        if (!player.hasInfiniteMaterials()) {
            TaxFreeLevels.pay(player, price);
        }
        TemperTriggers.PINNACLE_UPGRADES.trigger(player, history.upgrades());
        boolean hasNewBehaviour = after.active().entrySet().stream()
                .anyMatch(entry -> !entry.getValue().equals(before.active().get(entry.getKey()))
                        && entry.getValue() > TRAITS.maxLevel(entry.getKey()) && BehaviourPinnacles.replacesLevel(entry.getKey(), stack));
        if (hasNewBehaviour) {
            TemperTriggers.BEHAVIOUR_PINNACLE.trigger(player, 1);
        }
        Temper.LOGGER.debug("{} made a pinnacle upgrade for {} levels", player.getPlainTextName(), price);
    }

    /** Counts what the player carries and wears, for the advancement that asks for a full set. */
    public static void countCarried(ServerPlayer player) {
        int count = 0;
        boolean ready = false;
        for (ItemStack stack : player.getInventory()) {
            if (isPinnacle(stack)) {
                count++;
            }
            ready |= isReady(stack, player.registryAccess());
        }
        // Items can get ready without their owner seeing it, or have been ready since before there was an advancement.
        if (ready) {
            TemperTriggers.READY_ITEM.trigger(player, 1);
        }
        if (count > 0) {
            TemperTriggers.PINNACLE_ITEMS.trigger(player, count);
        }
    }
}
