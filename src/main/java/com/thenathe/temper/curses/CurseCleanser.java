package com.thenathe.temper.curses;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * An amethyst shard in a grindstone lifts the curses from an item, leaves the rest of it as it was and turns into an
 * echo shard. Carried over from the Amethyst Curse Cleanser.
 */
public final class CurseCleanser {
    /** Which grindstone slot holds the cursed item and which the shard. */
    public record Match(int itemSlot, int shardSlot) {
    }

    private CurseCleanser() {
    }

    public static boolean isOn() {
        return TemperConfig.get(Settings.CURSE_CLEANSER);
    }

    public static boolean isShard(ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD);
    }

    /** What lies in the grindstone, whatever the setting says. No other use of a grindstone has both of these in it. */
    public static Optional<Match> find(ItemStack top, ItemStack bottom, HolderLookup.Provider registries) {
        if (isShard(bottom) && isCursed(top, registries)) {
            return Optional.of(new Match(0, 1));
        }
        if (isShard(top) && isCursed(bottom, registries)) {
            return Optional.of(new Match(1, 0));
        }
        return Optional.empty();
    }

    /** The enchantments in a book aren't the book's own, so a book of curses doesn't count. */
    private static boolean isCursed(ItemStack stack, HolderLookup.Provider registries) {
        ItemEnchantments active = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        return !stack.is(Items.ENCHANTED_BOOK) && (active.keySet().stream().anyMatch(enchantment -> enchantment.is(EnchantmentTags.CURSE))
                || EnchantmentSwaps.resting(stack, registries).keySet().stream().anyMatch(enchantment -> enchantment.is(EnchantmentTags.CURSE)));
    }

    public static ItemStack cleanse(ItemStack stack, HolderLookup.Provider registries) {
        ItemStack result = stack.copyWithCount(1);
        // Curses never come to rest, but a data pack can make a curse of something that already does.
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(result).levels());
        EnchantmentSwaps.resting(result, registries).keySet().stream()
                .filter(enchantment -> enchantment.is(EnchantmentTags.CURSE))
                .forEach(curse -> curse.unwrapKey().ifPresent(resting::remove));
        RestingEnchantments.put(result, resting);
        EnchantmentHelper.updateEnchantments(result, enchantments -> enchantments.removeIf(enchantment -> enchantment.is(EnchantmentTags.CURSE)));
        EnchantmentSwaps.wake(result, registries);
        return result;
    }

    /** Uses up one item and one shard and gives the echo shard, which drops at the player's feet if there is no room. */
    static void payFor(Match match, Container inputs, Player player) {
        inputs.removeItem(match.itemSlot(), 1);
        inputs.removeItem(match.shardSlot(), 1);
        player.getInventory().placeItemBackInInventory(new ItemStack(Items.ECHO_SHARD), Prediction.SERVER_ONLY);
    }
}
