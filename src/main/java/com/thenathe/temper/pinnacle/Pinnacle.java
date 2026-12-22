package com.thenathe.temper.pinnacle;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.compat.TaxFreeLevels;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.pinnacle.PinnacleRules.Kind;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import com.thenathe.temper.pinnacle.PinnacleRules.Verdict;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Pinnacle upgrades: a finished item gets one enchantment to one level above its maximum. */
public final class Pinnacle {
    private static final PinnacleRules.Traits<Holder<Enchantment>> TRAITS = new PinnacleRules.Traits<>() {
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
            List<Identifier> excluded = TemperConfig.get(Settings.PINNACLE_EXCLUDED);
            return DisabledEnchantments.isDisabled(enchantment)
                    || enchantment.unwrapKey().filter(key -> excluded.contains(key.identifier())).isPresent();
        }

        /** Another level of Unbreaking is wasted on an item that already never wears out. */
        @Override
        public boolean isWorthRaising(Holder<Enchantment> enchantment) {
            boolean neverWears = TemperConfig.get(Settings.DURABILITY_REWORK) && TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS);
            return maxLevel(enchantment) < Enchantment.MAX_LEVEL && !(neverWears && enchantment.is(Enchantments.UNBREAKING));
        }

        @Override
        public boolean areCompatible(Holder<Enchantment> first, Holder<Enchantment> second) {
            return Enchantment.areCompatible(first, second);
        }

        @Override
        public Purpose purpose(Holder<Enchantment> enchantment) {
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
    };

    private Pinnacle() {
    }

    private static Kind kind(ItemStack stack) {
        if (stack.is(ItemTags.AXES)) {
            return Kind.AXE;
        }
        return stack.is(Items.TRIDENT) ? Kind.TRIDENT : Kind.ORDINARY;
    }

    private static Map<Holder<Enchantment>, Integer> levels(ItemStack stack) {
        Map<Holder<Enchantment>, Integer> levels = new LinkedHashMap<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            levels.put(entry.getKey(), entry.getIntValue());
        }
        return levels;
    }

    /** Only a single piece of gear that wears out can be upgraded; for anything else this is empty. */
    public static Optional<Verdict<Holder<Enchantment>>> judge(ItemStack stack, HolderLookup.Provider registries) {
        if (!TemperConfig.get(Settings.PINNACLE) || !stack.isDamageableItem() || stack.getMaxStackSize() > 1) {
            return Optional.empty();
        }
        List<Holder<Enchantment>> applicable = registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(enchantment -> enchantment.value().canEnchant(stack))
                .<Holder<Enchantment>>map(enchantment -> enchantment)
                .toList();
        return Optional.of(PinnacleRules.judge(kind(stack), levels(stack), applicable, TRAITS));
    }

    public static boolean isReady(ItemStack stack, HolderLookup.Provider registries) {
        return judge(stack, registries).filter(Verdict::isReady).isPresent();
    }

    /** Whether the item has something on it for this purpose, for telling combat axes from utility axes. */
    public static boolean serves(ItemStack stack, Purpose purpose) {
        return levels(stack).keySet().stream().anyMatch(enchantment -> TRAITS.purpose(enchantment) == purpose);
    }

    /** True once an upgrade has raised something on the item. */
    public static boolean isPinnacle(ItemStack stack) {
        return !PinnacleRules.raised(levels(stack), TRAITS).isEmpty();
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
        Map<Holder<Enchantment>, Integer> upgraded = PinnacleRules.upgrade(kind(stack), levels(stack),
                TemperConfig.get(Settings.PINNACLE_PER_ITEM), TRAITS, player.getRandom()::nextInt);
        EnchantmentHelper.updateEnchantments(stack, enchantments -> upgraded.forEach(enchantments::set));
        PinnacleHistory history = history(stack).next();
        stack.set(TemperComponents.PINNACLE_HISTORY, history);
        if (!player.hasInfiniteMaterials()) {
            TaxFreeLevels.pay(player, price);
        }
        TemperTriggers.PINNACLE_UPGRADES.trigger(player, history.upgrades());
        Temper.LOGGER.debug("{} made a pinnacle upgrade for {} levels", player.getPlainTextName(), price);
    }

    /** Counts what the player carries and wears, for the advancement that asks for a full set. */
    public static void countCarried(ServerPlayer player) {
        int count = 0;
        for (ItemStack stack : player.getInventory()) {
            if (isPinnacle(stack)) {
                count++;
            }
        }
        if (count > 0) {
            TemperTriggers.PINNACLE_ITEMS.trigger(player, count);
        }
    }
}
