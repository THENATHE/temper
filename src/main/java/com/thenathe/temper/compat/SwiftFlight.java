package com.thenathe.temper.compat;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The harness enchantment of Vanilla+ Features, which that mod leaves to Temper's Swiftness when both are there. Items that
 * have it get Swiftness instead: on an animal, and wherever a player has them or looks at them.
 */
public final class SwiftFlight {
    private static final ResourceKey<Enchantment> KEY =
            ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("swift_flight", "swift_flight"));

    private SwiftFlight() {
    }

    /** Only where Swiftness does the same job. Otherwise items keep what they have. */
    private static boolean isReplacing() {
        return CustomEnchantments.isEnabled(CustomEnchantments.SWIFTNESS) && TemperConfig.get(Settings.SWIFTNESS_ON_ANIMAL_ARMOR);
    }

    public static boolean isReplaced(Holder<Enchantment> enchantment) {
        return enchantment.is(KEY) && isReplacing();
    }

    /** Goes through what the player carries and whatever container is open. */
    public static void convertWithin(ServerPlayer player) {
        if (!isReplacing() || player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(KEY).isEmpty()) {
            return;
        }
        for (ItemStack stack : player.getInventory()) {
            convert(stack, player.registryAccess());
        }
        for (Slot slot : player.containerMenu.slots) {
            if (convert(slot.getItem(), player.registryAccess())) {
                slot.setChanged();
            }
        }
    }

    /** Also for books. The level stays, or the higher one if the item has both, and progress starts afresh. */
    public static boolean convert(ItemStack stack, HolderLookup.Provider registries) {
        int level = 0;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            if (isReplaced(entry.getKey())) {
                level = entry.getIntValue();
            }
        }
        if (level == 0) {
            return false;
        }
        int found = level;
        Holder<Enchantment> swiftness = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(CustomEnchantments.SWIFTNESS.key());
        EnchantmentHelper.updateEnchantments(stack, levels -> {
            levels.removeIf(enchantment -> enchantment.is(KEY));
            if (levels.getLevel(swiftness) < found) {
                levels.set(swiftness, found);
                ItemProgress.forget(stack, CustomEnchantments.SWIFTNESS.key());
            }
        });
        ItemProgress.forget(stack, KEY);
        return true;
    }
}
