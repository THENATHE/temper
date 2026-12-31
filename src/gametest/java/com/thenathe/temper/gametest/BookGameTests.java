package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.loot.EnchantmentBooks;
import com.thenathe.temper.loot.StructureShelves;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import com.thenathe.temper.trading.UnidentifiedBooks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Books in the shelves of structures and from traders, and the template in End cities. */
public class BookGameTests {
    private static final String MODDED = "temper_gametest:dusting";
    private static final BlockPos SHELF = new BlockPos(2, 1, 2);

    private static Holder<Enchantment> onlyEnchantment(GameTestHelper helper, ItemStack book) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(book);
        helper.assertValueEqual(enchantments.size(), 1, "enchantments on a book");
        Holder<Enchantment> enchantment = enchantments.keySet().iterator().next();
        helper.assertValueEqual(enchantments.getLevel(enchantment), 1, "level of " + enchantment.getRegisteredName());
        return enchantment;
    }

    private static Map<String, Integer> draw(GameTestHelper helper, int books) {
        Map<String, Integer> found = new TreeMap<>();
        RandomSource random = RandomSource.create(1);
        for (int i = 0; i < books; i++) {
            ItemStack book = EnchantmentBooks.random(helper.getLevel().registryAccess(), random, enchantment -> true).orElseThrow();
            Holder<Enchantment> enchantment = onlyEnchantment(helper, book);
            helper.assertTrue(!enchantment.is(EnchantmentTags.CURSE), "a curse was picked");
            helper.assertTrue(!enchantment.is(TemperTags.UNIQUE), enchantment.getRegisteredName() + " belongs to its own structure");
            found.merge(enchantment.getRegisteredName(), 1, Integer::sum);
        }
        return found;
    }

    @GameTest
    public void booksFollowRarityAndIncludeOtherMods(GameTestHelper helper) {
        Map<String, Integer> found = draw(helper, 5000);
        helper.assertTrue(found.containsKey(MODDED), "another mod's enchantment should come up, found " + found);
        helper.assertTrue(found.containsKey("minecraft:fortune") && found.containsKey("temper:frost"), "rare ones should come up, found " + found);
        helper.assertTrue(!found.containsKey("minecraft:smite"), "every table has Smite, so no book of it is needed");
        Bench.with(Settings.MENDING, MendingMode.OFF, () ->
                helper.assertTrue(!draw(helper, 2000).containsKey("minecraft:mending"), "a switched-off Mending was picked"));
        helper.succeed();
    }

    /** Fills shelves in the lowest three layers of the test's space, whichever chunks it lies in. */
    private static void fillShelves(GameTestHelper helper, double percent) {
        BoundingBox area = BoundingBox.fromCorners(helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(6, 3, 6)));
        area.intersectingChunks().forEach(chunk -> StructureShelves.fill(helper.getLevel(), helper.getLevel().getChunk(chunk.x(), chunk.z()),
                List.of(area), percent, RandomSource.create(chunk.pack())));
    }

    @GameTest
    public void aStructuresShelfGetsABook(GameTestHelper helper) {
        BlockPos outside = SHELF.above(4);
        helper.setBlock(SHELF, Blocks.BOOKSHELF);
        helper.setBlock(outside, Blocks.BOOKSHELF);
        fillShelves(helper, 0);
        helper.assertBlockPresent(Blocks.BOOKSHELF, SHELF);
        fillShelves(helper, 100);
        helper.assertBlockPresent(Blocks.BOOKSHELF, outside);

        BlockState state = helper.getBlockState(SHELF);
        helper.assertTrue(state.is(Blocks.CHISELED_BOOKSHELF), "the shelf should hold books now");
        helper.assertTrue(helper.getBlockState(SHELF.relative(state.getValue(ChiseledBookShelfBlock.FACING))).isAir(), "it should face an open side");
        var shelf = helper.getBlockEntity(SHELF, ChiseledBookShelfBlockEntity.class);
        int plain = 0;
        List<Integer> enchanted = new ArrayList<>();
        for (int slot = 0; slot < shelf.getContainerSize(); slot++) {
            ItemStack book = shelf.getItem(slot);
            helper.assertValueEqual(state.getValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot)), !book.isEmpty(), "slot " + slot + " shows");
            if (book.is(Items.BOOK)) {
                plain++;
            } else if (book.is(Items.ENCHANTED_BOOK)) {
                onlyEnchantment(helper, book);
                enchanted.add(slot);
            }
        }
        helper.assertValueEqual(plain, 2, "plain books");
        helper.assertValueEqual(enchanted.size(), 1, "enchanted books");
        helper.assertTrue(shelf.removeItem(enchanted.getFirst(), 1).is(Items.ENCHANTED_BOOK), "the book should come out");
        helper.assertTrue(!helper.getBlockState(SHELF).getValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(enchanted.getFirst())),
                "its slot should be empty afterwards");
        helper.succeed();
    }

    @GameTest
    public void shelvesNobodyCanReachStayAsTheyAre(GameTestHelper helper) {
        helper.setBlock(SHELF, Blocks.BOOKSHELF);
        List.of(SHELF.north(), SHELF.south(), SHELF.east(), SHELF.west()).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        helper.setBlock(SHELF.offset(2, 0, 2), Blocks.CHISELED_BOOKSHELF);
        fillShelves(helper, 100);
        helper.assertBlockPresent(Blocks.BOOKSHELF, SHELF);
        helper.assertTrue(helper.getBlockEntity(SHELF.offset(2, 0, 2), ChiseledBookShelfBlockEntity.class).isEmpty(),
                "a chiseled bookshelf keeps what its structure put in it");
        helper.succeed();
    }

    @GameTest
    public void structuresOfOtherModsCount(GameTestHelper helper) {
        var structures = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Map.of("minecraft:stronghold", true, "minecraft:mansion", true, "minecraft:village_plains", true, "minecraft:igloo", false,
                "temper_gametest:library", true, "temper_gametest:sealed_library", false).forEach((id, expected) ->
                helper.assertValueEqual(StructureShelves.hasBooks(helper.getLevel(), structures.getValue(Identifier.parse(id))), expected, "books in " + id));
        helper.succeed();
    }

    private static List<MerchantOffer> bookOffers(MerchantOffers offers) {
        return offers.stream().filter(offer -> offer.getResult().is(Items.ENCHANTED_BOOK)).toList();
    }

    private static List<MerchantOffer> bookOffers(GameTestHelper helper, ResourceKey<VillagerProfession> profession, int level) {
        Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 3));
        villager.setVillagerData(villager.getVillagerData()
                .withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(profession)).withLevel(level));
        List<MerchantOffer> books = bookOffers(villager.getOffers());
        villager.discard();
        return books;
    }

    private static void checkMaster(GameTestHelper helper, ResourceKey<VillagerProfession> profession, Set<String> expected) {
        for (int i = 0; i < 30; i++) {
            List<MerchantOffer> books = bookOffers(helper, profession, 5);
            helper.assertValueEqual(books.size(), 1, "books a master " + profession.identifier() + " sells");
            String enchantment = onlyEnchantment(helper, books.getFirst().getResult()).getRegisteredName();
            helper.assertTrue(expected.contains(enchantment), "a master " + profession.identifier() + " sold " + enchantment);
        }
    }

    @GameTest
    public void mastersSellABookForTheirTrade(GameTestHelper helper) {
        checkMaster(helper, VillagerProfession.FLETCHER, Set.of("minecraft:punch", "minecraft:flame", "minecraft:multishot"));
        checkMaster(helper, VillagerProfession.FISHERMAN, Set.of("minecraft:luck_of_the_sea", "minecraft:lure", "temper:double_catch", "temper:sear"));
        Bench.with(CustomEnchantments.DOUBLE_CATCH.setting(), false, () -> Bench.with(CustomEnchantments.SEAR.setting(), false,
                () -> checkMaster(helper, VillagerProfession.FISHERMAN, Set.of("minecraft:luck_of_the_sea", "minecraft:lure"))));
        helper.assertTrue(bookOffers(helper, VillagerProfession.FLETCHER, 4).isEmpty(), "only masters should sell one");
        helper.assertTrue(bookOffers(helper, VillagerProfession.TOOLSMITH, 5).isEmpty(), "toolsmiths have none");
        Bench.with(Settings.MASTER_VILLAGER_BOOKS, false, () ->
                helper.assertTrue(bookOffers(helper, VillagerProfession.FLETCHER, 5).isEmpty(), "the setting should stop it"));
        helper.succeed();
    }

    /** The test server has the game's Trade Rebalance on, where masters sell books and librarians of level 4 don't. */
    @GameTest
    public void librariansSellUnidentifiedBooksByTheirLevel(GameTestHelper helper) {
        Map.of(1, List.of(19, 1, 12), 2, List.of(17, 2, 30), 3, List.of(15, 3, 40), 5, List.of(12, 4, 45)).forEach((level, expected) -> {
            int seen = 0;
            for (int i = 0; i < 30; i++) {
                for (MerchantOffer offer : bookOffers(helper, VillagerProfession.LIBRARIAN, level)) {
                    helper.assertTrue(UnidentifiedBooks.isUnidentified(offer.getResult()), "the offer shouldn't say what it is");
                    helper.assertValueEqual(List.of(offer.getBaseCostA().getCount(), offer.getMaxUses(), offer.getXp()), expected,
                            "price, stock and experience at level " + level);
                    seen++;
                }
            }
            helper.assertTrue(seen > 0, "no librarian of level " + level + " had a book");
        });
        helper.succeed();
    }

    private static int tradersWithABook(GameTestHelper helper, int traders) {
        int found = 0;
        for (int i = 0; i < traders; i++) {
            WanderingTrader trader = helper.spawn(EntityTypes.WANDERING_TRADER, new BlockPos(3, 1, 3));
            for (MerchantOffer offer : bookOffers(trader.getOffers())) {
                helper.assertTrue(onlyEnchantment(helper, offer.getResult()).is(EnchantmentTags.TREASURE), "it should be a treasure enchantment");
                helper.assertTrue(offer.getCostA().is(Items.EMERALD) && offer.getCostA().getCount() >= 48, "it should be dear");
                found++;
            }
            trader.discard();
        }
        return found;
    }

    @GameTest
    public void wanderingTradersSometimesHaveATreasure(GameTestHelper helper) {
        int found = tradersWithABook(helper, 300);
        helper.assertTrue(found > 30 && found < 130, "about 75 of 300 traders should have a book, " + found + " did");
        Bench.with(Settings.WANDERING_TRADER_BOOKS, false, () ->
                helper.assertValueEqual(tradersWithABook(helper, 50), 0, "books with the setting off"));
        helper.succeed();
    }

    @GameTest
    public void endCitiesRarelyHoldATemplate(GameTestHelper helper) {
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.END_CITY_TREASURE);
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        int found = 0;
        for (int i = 0; i < 2000; i++) {
            found += (int) table.getRandomItems(params).stream().filter(stack -> stack.is(PinnacleTemplate.ITEM)).count();
        }
        helper.assertTrue(found > 40 && found < 130, "about 80 of 2000 chests should have a template, " + found + " did");
        helper.succeed();
    }
}
