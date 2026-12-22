package com.thenathe.temper.pinnacle;

import com.thenathe.temper.Temper;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;

/** The smithing template that upgrades ask for. */
public final class PinnacleTemplate {
    private static final String DESCRIPTION = "item.temper.pinnacle_smithing_template.";
    private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, Temper.id("pinnacle_smithing_template"));

    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY, new SmithingTemplateItem(
            text("applies_to").withStyle(ChatFormatting.BLUE),
            text("ingredients").withStyle(ChatFormatting.BLUE),
            text("base_slot"),
            text("addition_slot"),
            slotIcons("sword", "pickaxe", "axe", "helmet", "chestplate", "leggings", "boots"),
            List.of(Temper.id("container/slot/shard_outline")),
            new Item.Properties().setId(KEY).rarity(Rarity.EPIC).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    private PinnacleTemplate() {
    }

    public static void register() {
        // Loading the class registers the item.
    }

    private static MutableComponent text(String name) {
        return Component.translatable(DESCRIPTION + name);
    }

    private static List<Identifier> slotIcons(String... names) {
        return Stream.of(names).map(name -> Identifier.withDefaultNamespace("container/slot/" + name)).toList();
    }
}
