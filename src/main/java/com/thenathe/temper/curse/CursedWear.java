package com.thenathe.temper.curse;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.enchantment.CustomEnchantments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** How curses change what an item's use costs. */
public final class CursedWear {
    private CursedWear() {
    }

    /**
     * @param asked the wear the use would cost without any enchantments
     * @param left what Unbreaking and the like leave of it
     */
    public static int onUse(ItemStack stack, int asked, int left, RandomSource random, @Nullable ServerPlayer player) {
        boolean creative = player != null && player.hasInfiniteMaterials();
        if (asked <= 0 || creative || !stack.isDamageableItem() || BrokenItems.isBroken(stack)) {
            return left;
        }
        if (player != null && CustomEnchantments.level(stack, CustomEnchantments.HUNGER) > 0) {
            player.causeFoodExhaustion(TemperConfig.get(Settings.CURSE_HUNGER_EXHAUSTION).floatValue());
        }
        // Unbreaking has no say in Brittle's share. At its highest level there would be no price to pay otherwise.
        int wear = CustomEnchantments.level(stack, CustomEnchantments.BRITTLE) > 0 ? left + asked : left;
        if (Curses.isBargain(stack, Enchantments.BINDING_CURSE)) {
            wear = half(wear, random);
        }
        return Curses.refusesRepair(stack) ? half(wear, random) : wear;
    }

    /** Half of an odd number is rounded either way with even odds. */
    static int half(int wear, RandomSource random) {
        return wear % 2 == 0 ? wear / 2 : wear / 2 + random.nextInt(2);
    }
}
