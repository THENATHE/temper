package com.thenathe.temper.station;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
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
 * An amethyst shard in a grindstone or a smithing table lifts the curses from an item, leaves the rest of it as it was
 * and turns into an echo shard. Carried over from the Amethyst Curse Cleanser.
 */
public final class CurseCleanser {
    private CurseCleanser() {
    }

    public static boolean isOn() {
        return TemperConfig.get(Settings.CURSE_CLEANSER);
    }

    public static boolean isShard(ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD);
    }

    /** Whether these two make a job for the cleanser, whatever the setting says. */
    public static boolean applies(ItemStack item, ItemStack shard, HolderLookup.Provider registries) {
        return isShard(shard) && isCursed(item, registries);
    }

    /** The enchantments in a book aren't the book's own, so a book of curses doesn't count. */
    public static boolean isCursed(ItemStack stack, HolderLookup.Provider registries) {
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
        result.remove(TemperComponents.BARGAINED_CURSE);
        EnchantmentSwaps.wake(result, registries);
        return result;
    }

    /** @param cursed the item as it was. One whose curse was bought at the table for a lower price gives nothing back. */
    public static void giveEchoShard(ItemStack cursed, Player player) {
        if (!CurseBargain.isBargained(cursed)) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.ECHO_SHARD), Prediction.SERVER_ONLY);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            TemperTriggers.LIFTED_CURSE.trigger(serverPlayer, 1);
        }
    }

    /** Uses up one item and one shard and gives the echo shard, which drops at the player's feet if there is no room. */
    public static void payFor(Container inputs, int itemSlot, int shardSlot, Player player) {
        ItemStack cursed = inputs.removeItem(itemSlot, 1);
        inputs.removeItem(shardSlot, 1);
        giveEchoShard(cursed, player);
    }
}
