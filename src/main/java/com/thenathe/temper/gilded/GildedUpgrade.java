package com.thenathe.temper.gilded;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;

/** The template that takes gold gear straight to netherite, and where it is found. */
public final class GildedUpgrade {
    private static final String DESCRIPTION = "item.temper.gilded_upgrade_smithing_template.";
    private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, Temper.id("gilded_upgrade_smithing_template"));
    private static final int TEMPLATE_OUT_OF = 4;

    public static final Item TEMPLATE = Registry.register(BuiltInRegistries.ITEM, KEY, new SmithingTemplateItem(
            text("applies_to").withStyle(ChatFormatting.BLUE),
            text("ingredients").withStyle(ChatFormatting.BLUE),
            text("base_slot"),
            text("addition_slot"),
            slotIcons("sword", "pickaxe", "axe", "hoe", "shovel", "helmet", "chestplate", "leggings", "boots"),
            slotIcons("ingot"),
            new Item.Properties().setId(KEY).rarity(Rarity.RARE)));

    private GildedUpgrade() {
    }

    public static void register() {
        GildedRecipe.register();
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.insertAfter(PinnacleTemplate.ITEM, TEMPLATE));
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (isOn() && key.equals(BuiltInLootTables.BASTION_TREASURE)) {
                table.withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TEMPLATE))
                        .add(EmptyLootItem.emptyItem().setWeight(TEMPLATE_OUT_OF - 1)));
            }
        });
    }

    static boolean isOn() {
        return TemperConfig.get(Settings.GILDED_UPGRADE);
    }

    private static MutableComponent text(String name) {
        return Component.translatable(DESCRIPTION + name);
    }

    private static List<Identifier> slotIcons(String... names) {
        return Stream.of(names).map(name -> Identifier.withDefaultNamespace("container/slot/" + name)).toList();
    }
}
