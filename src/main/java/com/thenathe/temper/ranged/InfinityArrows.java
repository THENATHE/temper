package com.thenathe.temper.ranged;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Infinity shoots plain arrows for a player who carries nothing to shoot. */
public final class InfinityArrows {
    private InfinityArrows() {
    }

    /**
     * What the weapon shoots, on the server as well as on the client, which decides by it whether to draw at all.
     *
     * @param carried what the player has for it, or an empty stack
     */
    public static ItemStack orPlain(Player player, ItemStack weapon, ItemStack carried) {
        if (!carried.isEmpty() || !TemperConfig.get(Settings.INFINITY_NEEDS_NO_ARROW)
                || !(weapon.getItem() instanceof ProjectileWeaponItem ranged)) {
            return carried;
        }
        var infinity = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.INFINITY);
        ItemStack arrow = new ItemStack(Items.ARROW);
        if (infinity.isEmpty() || EnchantmentHelper.getItemEnchantmentLevel(infinity.get(), weapon) == 0
                || !ranged.getAllSupportedProjectiles().test(arrow)) {
            return carried;
        }
        // Nobody can pick it up, even where a data pack makes Infinity use up arrows.
        arrow.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        return arrow;
    }
}
