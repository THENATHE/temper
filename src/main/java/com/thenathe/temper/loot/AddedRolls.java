package com.thenathe.temper.loot;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;

/** Extra chances of a book, and of the pinnacle template, in the game's chests. */
public final class AddedRolls {
    /** One extra roll that gives at most one book; each enchantment comes up one time in {@code outOf}. */
    private record BookRoll(String table, int outOf, List<ResourceKey<Enchantment>> enchantments) {
    }

    private static final List<BookRoll> BOOKS = List.of(
            roll("chests/simple_dungeon", 16, Enchantments.SILK_TOUCH, Enchantments.FORTUNE),
            roll("chests/abandoned_mineshaft", 10, Enchantments.SILK_TOUCH, Enchantments.FORTUNE),
            roll("chests/desert_pyramid", 10, Enchantments.THORNS),
            roll("chests/jungle_temple", 5, Enchantments.INFINITY),
            roll("chests/igloo_chest", 5, Enchantments.FROST_WALKER),
            roll("chests/pillager_outpost", 5, Enchantments.MULTISHOT),
            roll("chests/nether_bridge", 8, Enchantments.FIRE_ASPECT, Enchantments.FLAME),
            roll("chests/ruined_portal", 16, Enchantments.FIRE_ASPECT, Enchantments.FLAME),
            roll("chests/bastion_other", 8, Enchantments.LUNGE),
            roll("chests/shipwreck_treasure", 20, Enchantments.RESPIRATION, Enchantments.DEPTH_STRIDER),
            roll("chests/underwater_ruin_small", 10, Enchantments.RESPIRATION, Enchantments.DEPTH_STRIDER),
            roll("chests/underwater_ruin_small", 20, Enchantments.CHANNELING, Enchantments.RIPTIDE),
            roll("chests/underwater_ruin_big", 10, Enchantments.RESPIRATION, Enchantments.DEPTH_STRIDER),
            roll("chests/underwater_ruin_big", 20, Enchantments.CHANNELING, Enchantments.RIPTIDE),
            roll("chests/buried_treasure", 2, Enchantments.CHANNELING, Enchantments.RIPTIDE),
            roll("chests/buried_treasure", 10, Enchantments.RESPIRATION, Enchantments.DEPTH_STRIDER),
            roll("chests/trial_chambers/reward_rare", 13, Enchantments.DENSITY, Enchantments.BREACH));

    private static final Identifier ANCIENT_CITY = Identifier.withDefaultNamespace("chests/ancient_city");
    private static final int TEMPLATE_OUT_OF = 10;
    private static final Identifier END_CITY = Identifier.withDefaultNamespace("chests/end_city_treasure");
    private static final int END_CITY_TEMPLATE_OUT_OF = 25;

    private AddedRolls() {
    }

    @SafeVarargs
    private static BookRoll roll(String table, int outOf, ResourceKey<Enchantment>... enchantments) {
        return new BookRoll(table, outOf, List.of(enchantments));
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            Identifier id = key.identifier();
            if (TemperConfig.get(Settings.LOOT_REWORK) && id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
                BOOKS.stream().filter(roll -> roll.table().equals(id.getPath())).forEach(roll -> addBook(table, roll, registries));
            }
            if (TemperConfig.get(Settings.PINNACLE) && id.equals(ANCIENT_CITY)) {
                addTemplate(table, TEMPLATE_OUT_OF);
            }
            if (TemperConfig.get(Settings.PINNACLE) && TemperConfig.get(Settings.END_CITY_TEMPLATES) && id.equals(END_CITY)) {
                addTemplate(table, END_CITY_TEMPLATE_OUT_OF);
            }
        });
    }

    private static void addTemplate(LootTable.Builder table, int outOf) {
        table.withPool(LootPool.lootPool()
                .add(LootItem.lootTableItem(PinnacleTemplate.ITEM))
                .add(EmptyLootItem.emptyItem().setWeight(outOf - 1)));
    }

    private static void addBook(LootTable.Builder table, BookRoll roll, HolderLookup.Provider registries) {
        HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> enchantments = new ArrayList<>();
        roll.enchantments().forEach(key -> lookup.get(key).ifPresent(enchantments::add));
        if (enchantments.isEmpty()) {
            return;
        }
        LootPool.Builder pool = LootPool.lootPool()
                .add(LootItem.lootTableItem(Items.BOOK).setWeight(enchantments.size())
                        .apply(EnchantRandomlyFunction.randomEnchantment().withOneOf(HolderSet.direct(enchantments))));
        int misses = roll.outOf() - enchantments.size();
        if (misses > 0) {
            pool.add(EmptyLootItem.emptyItem().setWeight(misses));
        }
        table.withPool(pool);
    }
}
