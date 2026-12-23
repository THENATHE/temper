package com.thenathe.temper;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.lang.reflect.Field;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.Test;

class EnchantmentDescriptionsTest {
    @Test
    void everyEnchantmentOfTheGameIsDescribed() throws IllegalAccessException {
        JsonObject language = TestResources.language();
        for (Field field : Enchantments.class.getFields()) {
            if (field.get(null) instanceof ResourceKey<?> key) {
                String name = key.identifier().getPath();
                // Mending depends on its mode, and has a text for each.
                String text = "temper.enchantment." + (name.equals("mending") ? "mending.keeps" : name) + ".desc";
                assertTrue(language.has(text), text);
            }
        }
    }
}
