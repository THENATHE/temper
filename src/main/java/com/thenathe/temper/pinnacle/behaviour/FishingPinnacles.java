package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.durability.DisabledEnchantments;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/**
 * Lure IV: fish bite as fast under a roof as under the open sky. Luck of the Sea IV: treasure instead of junk, and only
 * the better enchantments on it.
 */
public final class FishingPinnacles {
    private FishingPinnacles() {
    }

    public static boolean ignoresRoof(FishingHook hook) {
        Player owner = hook.getPlayerOwner();
        return owner != null && BehaviourPinnacles.has(rodOf(owner), Enchantments.LURE);
    }

    /** The rod whose line is out, which is the one in the main hand if both hands hold one. */
    private static ItemStack rodOf(Player player) {
        return player.getMainHandItem().is(Items.FISHING_ROD) ? player.getMainHandItem() : player.getOffhandItem();
    }

    private static boolean isLuckyCatch(LootContext context) {
        return context.getOptional(LootContextParams.THIS_ENTITY) instanceof FishingHook
                && context.getOptional(LootContextParams.TOOL) instanceof ItemStack rod
                && BehaviourPinnacles.has(rod, Enchantments.LUCK_OF_THE_SEA);
    }

    /** The treasure to give in place of a table's own items, or null if this catch isn't junk or the rod isn't lucky. */
    public static @Nullable LootTable treasureInsteadOf(LootTable table, LootContext context) {
        if (!isLuckyCatch(context)) {
            return null;
        }
        var tables = context.getLevel().getServer().reloadableRegistries();
        return table == tables.getLootTable(BuiltInLootTables.FISHING_JUNK) ? tables.getLootTable(BuiltInLootTables.FISHING_TREASURE) : null;
    }

    /**
     * What a lucky catch is enchanted with: the rare enchantments and those the game counts as treasure, but no curses
     * and nothing that is only found in its own structure. An item that none of them suits has the ordinary choice.
     */
    public static Optional<HolderSet<Enchantment>> options(Optional<HolderSet<Enchantment>> ordinary, ItemStack stack, LootContext context) {
        if (!isLuckyCatch(context)) {
            return ordinary;
        }
        HolderLookup<Enchantment> enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> better = Stream.of(TemperTags.RARE, EnchantmentTags.TREASURE)
                .flatMap(tag -> members(enchantments, tag))
                .distinct()
                .filter(enchantment -> !enchantment.is(EnchantmentTags.CURSE) && !enchantment.is(TemperTags.UNIQUE))
                .filter(enchantment -> !DisabledEnchantments.isDisabled(enchantment))
                .filter(enchantment -> stack.is(Items.BOOK) || enchantment.value().isPrimaryItem(stack))
                .toList();
        return better.isEmpty() ? ordinary : Optional.of(HolderSet.direct(better));
    }

    private static Stream<Holder<Enchantment>> members(HolderLookup<Enchantment> enchantments, TagKey<Enchantment> tag) {
        return enchantments.get(tag).stream().flatMap(HolderSet::stream);
    }
}
