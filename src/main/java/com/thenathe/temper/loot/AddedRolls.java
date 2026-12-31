package com.thenathe.temper.loot;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.CustomEnchantments;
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
    /** How many visits to such a structure it takes to come by the enchantment it is home to, on average. */
    enum Danger {
        /** Within reach of a new player. */
        EARLY(4),
        /** Needs good gear and a way to get there. */
        GREAT(2);

        private final int visits;

        Danger(int visits) {
            this.visits = visits;
        }
    }

    /**
     * An extra roll for at most one book, in the chests of a structure that is home to these enchantments.
     *
     * @param chests how many chests with this table one such structure usually has, which share the odds
     */
    record Home(String table, Danger danger, int chests, List<ResourceKey<Enchantment>> enchantments) {
        /** Each enchantment comes up one time in this many. */
        int outOf() {
            return danger.visits * chests;
        }
    }

    /**
     * Every unique enchantment has an early home and one in great danger, chosen to suit it. Soul Speed, Swift Sneak and
     * Wind Burst aren't here because the game itself gives them one.
     */
    static final List<Home> HOMES = List.of(
            // Tanners take things off in one piece, and an ice box keeps them that way.
            home("chests/village/village_tannery", Danger.EARLY, 1, Enchantments.SILK_TOUCH),
            home("chests/village/village_snowy_house", Danger.EARLY, 1, Enchantments.FROST_WALKER),
            home("chests/ancient_city_ice_box", Danger.GREAT, 1, Enchantments.SILK_TOUCH, Enchantments.FROST_WALKER),
            // Archers who are never out of arrows, and the End.
            home("chests/pillager_outpost", Danger.EARLY, 1, Enchantments.INFINITY),
            home("chests/end_city_treasure", Danger.GREAT, 4, Enchantments.INFINITY),
            // What a storm sank, and halls of copper.
            home("chests/shipwreck_supply", Danger.EARLY, 1, Enchantments.CHANNELING),
            home("chests/trial_chambers/intersection", Danger.GREAT, 1, Enchantments.CHANNELING),
            // Undergrowth and tusks.
            home("chests/jungle_temple", Danger.EARLY, 2, Enchantments.THORNS),
            home("chests/bastion_hoglin_stable", Danger.GREAT, 1, Enchantments.THORNS),
            // A forge, and gold above lava.
            home("chests/village/village_weaponsmith", Danger.EARLY, 1, CustomEnchantments.AUTO_SMELT.key()),
            home("chests/bastion_treasure", Danger.GREAT, 1, CustomEnchantments.AUTO_SMELT.key()));

    private static final Identifier ANCIENT_CITY = Identifier.withDefaultNamespace("chests/ancient_city");
    private static final int TEMPLATE_OUT_OF = 10;
    private static final Identifier END_CITY = Identifier.withDefaultNamespace("chests/end_city_treasure");
    private static final int END_CITY_TEMPLATE_OUT_OF = 25;

    private AddedRolls() {
    }

    @SafeVarargs
    private static Home home(String table, Danger danger, int chests, ResourceKey<Enchantment>... enchantments) {
        return new Home(table, danger, chests, List.of(enchantments));
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            Identifier id = key.identifier();
            if (TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES) && id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
                HOMES.stream().filter(home -> home.table().equals(id.getPath())).forEach(home -> addBook(table, home, registries));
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

    private static void addBook(LootTable.Builder table, Home home, HolderLookup.Provider registries) {
        HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> enchantments = new ArrayList<>();
        home.enchantments().forEach(key -> lookup.get(key).ifPresent(enchantments::add));
        if (enchantments.isEmpty()) {
            return;
        }
        LootPool.Builder pool = LootPool.lootPool()
                .add(LootItem.lootTableItem(Items.BOOK).setWeight(enchantments.size())
                        .apply(EnchantRandomlyFunction.randomEnchantment().withOneOf(HolderSet.direct(enchantments))));
        int misses = home.outOf() - enchantments.size();
        if (misses > 0) {
            pool.add(EmptyLootItem.emptyItem().setWeight(misses));
        }
        table.withPool(pool);
    }
}
