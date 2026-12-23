package com.thenathe.temper.deeds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.thenathe.temper.Temper;
import java.lang.reflect.Field;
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
        assertEquals(1, DeedRules.points(unknown, Deed.WEAR));
        assertEquals(0, DeedRules.points(unknown, Deed.KILL));
    }

    @Test
    void withARuleOnlyTheRuleCounts() {
        assertEquals(0, DeedRules.points(Enchantments.SMITE, Deed.WEAR));
        assertEquals(0, DeedRules.points(Enchantments.SMITE, Deed.KILL));
        assertEquals(5, DeedRules.points(Enchantments.SMITE, Deed.UNDEAD_KILL));
    }
}
