package com.thenathe.temper.deeds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.thenathe.temper.Temper;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ProgressSource;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.Test;

class DeedRulesTest {
    @Test
    @SuppressWarnings("unchecked")
    void everyEnchantmentThatLevelsHasARule() throws IllegalAccessException {
        Set<String> without = new TreeSet<>();
        for (Field field : Enchantments.class.getFields()) {
            if (field.get(null) instanceof ResourceKey<?> key && !DeedRules.hasRule((ResourceKey<Enchantment>) key)) {
                without.add(key.identifier().getPath());
            }
        }
        assertEquals(Set.of("mending", "binding_curse", "vanishing_curse"), without);
    }

    @Test
    void withoutARuleWearCounts() {
        ResourceKey<Enchantment> unknown = ResourceKey.create(Registries.ENCHANTMENT, Temper.id("unknown"));
        assertFalse(DeedRules.hasRule(unknown));
        assertEquals(1, DeedRules.points(unknown, Deed.WEAR, ProgressSource.DEEDS));
        assertEquals(0, DeedRules.points(unknown, Deed.KILL, ProgressSource.DEEDS));
    }

    @Test
    void withARuleOnlyTheRuleCounts() {
        assertEquals(0, DeedRules.points(Enchantments.SMITE, Deed.WEAR, ProgressSource.DEEDS));
        assertEquals(0, DeedRules.points(Enchantments.SMITE, Deed.KILL, ProgressSource.DEEDS));
        assertEquals(5, DeedRules.points(Enchantments.SMITE, Deed.UNDEAD_KILL, ProgressSource.DEEDS));
    }

    @Test
    void theSettingSaysWhatCounts() {
        assertEquals(1, DeedRules.points(Enchantments.SMITE, Deed.WEAR, ProgressSource.WEAR));
        assertEquals(0, DeedRules.points(Enchantments.SMITE, Deed.UNDEAD_KILL, ProgressSource.WEAR));
        assertEquals(1, DeedRules.points(Enchantments.SMITE, Deed.WEAR, ProgressSource.BOTH));
        assertEquals(5, DeedRules.points(Enchantments.SMITE, Deed.UNDEAD_KILL, ProgressSource.BOTH));
    }

    @Test
    void whatHardlyWearsGoesByItsDeedsWhateverTheSetting() {
        for (ProgressSource source : ProgressSource.values()) {
            for (CustomEnchantment enchantment : List.of(CustomEnchantments.REFLECT, CustomEnchantments.SPIKES, CustomEnchantments.BRACE)) {
                assertEquals(1, DeedRules.points(enchantment.key(), Deed.BLOCK, source), enchantment + " by " + source);
                assertEquals(0, DeedRules.points(enchantment.key(), Deed.WEAR, source), enchantment + " by " + source);
            }
            assertEquals(1, DeedRules.points(CustomEnchantments.SWIFTNESS.key(), Deed.TRAVEL, source));
            assertEquals(1, DeedRules.points(CustomEnchantments.CUSHION.key(), Deed.FLIGHT_CRASH, source));
            assertEquals(1, DeedRules.points(CustomEnchantments.REPLANTING.key(), Deed.CROP_REPLANTED, source));
        }
    }
}
