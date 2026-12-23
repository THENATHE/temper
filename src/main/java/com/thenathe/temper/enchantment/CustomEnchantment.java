package com.thenathe.temper.enchantment;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * An enchantment that comes with Temper. What it goes on, its levels and its costs are in
 * {@code data/temper/enchantment/<name>.json}.
 *
 * @param setting its switch, {@code enchantment.<name>}
 * @param purpose what it makes of an axe or a trident that has it, for pinnacle upgrades
 */
public record CustomEnchantment(ResourceKey<Enchantment> key, Setting<Boolean> setting, Purpose purpose, Earns earns) {
    /** What brings an enchantment its progress. */
    public enum Earns {
        /** The wear on the item, as with the game's own enchantments. */
        FROM_WEAR,
        /** Only what its own code reports to {@link com.thenathe.temper.leveling.ProgressEvents#onDeed}. */
        FROM_DEEDS
    }

    static CustomEnchantment of(String name, Purpose purpose, Earns earns) {
        return new CustomEnchantment(ResourceKey.create(Registries.ENCHANTMENT, Temper.id(name)),
                Setting.flag("enchantment." + name, true), purpose, earns);
    }
}
