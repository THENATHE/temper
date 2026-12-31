package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TableChoice;
import com.thenathe.temper.table.TableChoices;
import com.thenathe.temper.table.TemperTableMenu;
import com.thenathe.temper.trading.UnidentifiedBooks;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;

/** The enchanting table, the anvil, the smithing table and the librarian. */
public class WorkshopGameTests {
    private static final BlockPos TABLE = new BlockPos(2, 1, 3);

    static TemperTableMenu openTable(Bench bench, int shelves, boolean grindstone) {
        bench.helper.setBlock(TABLE, Blocks.ENCHANTING_TABLE);
        for (int i = 0; i < shelves; i++) {
            bench.helper.setBlock(TABLE.offset(-2 + i % 5, i / 5, 2), Blocks.BOOKSHELF);
        }
        bench.helper.setBlock(TABLE.offset(2, 0, -1), grindstone ? Blocks.GRINDSTONE : Blocks.AIR);
        var provider = TemperTableMenu.provider(bench.helper.absolutePos(TABLE), Component.literal("Enchant"));
        return bench.open((TemperTableMenu) provider.createMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.player));
    }

    static Status status(Bench bench, TemperTableMenu menu, ResourceKey<Enchantment> key) {
        return TableChoices.find(menu.choices(), bench.enchantment(key)).map(TableChoice::status).orElse(null);
    }

    @GameTest
    public void tableSellsOnlyWhatItOffers(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            TemperTableMenu menu = openTable(bench, 6, false);
            bench.equal(menu.surroundings().books(), 18, "books around the table");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_SWORD));
            bench.equal(status(bench, menu, Enchantments.SHARPNESS), Status.NEEDS_LEVELS, "Sharpness without levels");
            bench.player.setExperienceLevels(10);
            bench.equal(status(bench, menu, Enchantments.SHARPNESS), Status.NEEDS_PAYMENT, "Sharpness without lapis");
            menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
            bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.SHARPNESS), 0, "Sharpness bought without lapis");

            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, 5));
            menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
            bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.SHARPNESS), 1, "Sharpness after buying it");
            bench.equal(bench.player.experienceLevel, 9, "levels left");
            bench.equal(menu.getSlot(1).getItem().getCount(), 4, "lapis left");

            menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
            menu.choose(bench.player, bench.enchantment(Enchantments.EFFICIENCY));
            menu.choose(bench.player, bench.enchantment(Enchantments.MENDING));
            bench.equal(status(bench, menu, Enchantments.LOOTING), Status.LOCKED, "Looting without its book");
            bench.equal(status(bench, menu, Enchantments.EFFICIENCY), null, "Efficiency for a sword");
            bench.equal(bench.player.experienceLevel, 9, "levels left after asking for what isn't on offer");
            bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.SHARPNESS), 1, "Sharpness after asking twice");
        }
        helper.succeed();
    }

    @GameTest
    public void grindstoneMovesAnEnchantmentToABook(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            TemperTableMenu menu = openTable(bench, 5, true);
            ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 4, Enchantments.UNBREAKING, 2);
            sword.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.SHARPNESS, 9, Enchantments.UNBREAKING, 7)));
            menu.getSlot(0).set(sword);
            menu.getSlot(1).set(new ItemStack(Items.BOOK));
            menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
            ItemStack left = menu.getSlot(0).getItem();
            ItemStack book = menu.getSlot(1).getItem();
            bench.equal(bench.level(left, Enchantments.SHARPNESS), 0, "Sharpness left on the sword");
            bench.equal(Bench.points(left, Enchantments.SHARPNESS), 0, "progress of the enchantment that left");
            bench.equal(Bench.points(left, Enchantments.UNBREAKING), 7, "progress of the enchantment that stayed");
            bench.equal(bench.level(book, Enchantments.SHARPNESS), 1, "Sharpness on the book");
        }
        helper.succeed();
    }

    @GameTest
    public void widerEnchantmentsReachTheTable(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            TemperTableMenu menu = openTable(bench, 0, false);
            menu.getSlot(0).set(new ItemStack(Items.IRON_AXE));
            bench.equal(status(bench, menu, Enchantments.LOOTING), Status.READY, "Looting for an axe");
            bench.equal(status(bench, menu, Enchantments.SWEEPING_EDGE), null, "Sweeping Edge for an axe");
            menu.getSlot(0).set(new ItemStack(Items.TRIDENT));
            bench.equal(status(bench, menu, Enchantments.SHARPNESS), Status.READY, "Sharpness for a trident");
            bench.equal(status(bench, menu, Enchantments.SWEEPING_EDGE), null, "Sweeping Edge for a trident");
            Bench.with(Settings.SWORD_ENCHANTMENTS_ON_TRIDENTS, false,
                    () -> bench.equal(status(bench, menu, Enchantments.SHARPNESS), null, "Sharpness for a trident, switched off"));
            menu.getSlot(0).set(bench.item(Items.BOW, Enchantments.INFINITY, 1));
            if (TemperConfig.get(Settings.MENDING) == MendingMode.OFF) {
                bench.equal(status(bench, menu, Enchantments.MENDING), null, "Mending while it is off");
                helper.succeed();
                return;
            }
            bench.equal(status(bench, menu, Enchantments.MENDING), Status.READY, "Mending beside Infinity");
            Bench.with(values -> values.with(Settings.MENDING_WITH_INFINITY, false).with(Settings.SWAPPABLE_ENCHANTMENTS, false),
                    () -> bench.equal(status(bench, menu, Enchantments.MENDING), Status.CONFLICTING, "Mending beside Infinity, switched off"));
        }
        helper.succeed();
    }

    static AnvilMenu anvil(Bench bench, ItemStack left, ItemStack right) {
        AnvilMenu menu = bench.open(new AnvilMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(left);
        menu.getSlot(1).set(right);
        return menu;
    }

    @GameTest
    public void diamondsRepairNetheriteForFree(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.ANVIL);
        try (Bench bench = new Bench(helper)) {
            ItemStack chestplate = bench.item(Items.NETHERITE_CHESTPLATE, Enchantments.PROTECTION, 2);
            chestplate.setDamageValue(500);
            chestplate.set(DataComponents.REPAIR_COST, 63);
            AnvilMenu menu = anvil(bench, chestplate, new ItemStack(Items.DIAMOND, 10));
            bench.equal(menu.getCost(), 0, "cost of the repair");
            ItemStack repaired = bench.pickUp(menu, 2);
            bench.equal(repaired.getDamageValue(), 0, "damage after three diamonds");
            bench.equal(menu.getSlot(1).getItem().getCount(), 7, "diamonds left");
            bench.equal(repaired.getOrDefault(DataComponents.REPAIR_COST, 0), 63, "repair cost left on the item");

            chestplate = new ItemStack(Items.NETHERITE_CHESTPLATE);
            chestplate.setDamageValue(500);
            menu = anvil(bench, chestplate, new ItemStack(Items.NETHERITE_INGOT));
            bench.isTrue(menu.getSlot(2).getItem().isEmpty(), "netherite ingots shouldn't repair netherite");

            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            sword.setDamageValue(2000);
            menu = anvil(bench, sword, new ItemStack(Items.DIAMOND, 2));
            bench.equal(bench.pickUp(menu, 2).getDamageValue(), 0, "damage of a sword after one diamond");
            bench.equal(menu.getSlot(1).getItem().getCount(), 1, "diamonds left after the sword");
        }
        helper.succeed();
    }

    @GameTest
    public void anvilTakesNoBooksAndAddsProgress(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.ANVIL);
        try (Bench bench = new Bench(helper)) {
            bench.player.setExperienceLevels(50);
            AnvilMenu menu = anvil(bench, new ItemStack(Items.IRON_SWORD), bench.item(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3));
            bench.isTrue(menu.getSlot(2).getItem().isEmpty(), "a book shouldn't go on in the anvil");

            ItemStack first = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2);
            ItemStack second = first.copy();
            first.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.SHARPNESS, 3)));
            second.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.SHARPNESS, 4)));
            ItemStack combined = bench.pickUp(anvil(bench, first, second), 2);
            bench.equal(bench.level(combined, Enchantments.SHARPNESS), 2, "level of two equal swords combined");
            bench.equal(Bench.points(combined, Enchantments.SHARPNESS), 7, "progress of two swords combined");

            menu = anvil(bench, new ItemStack(Items.IRON_SWORD), ItemStack.EMPTY);
            menu.setItemName("Blade");
            bench.equal(menu.getCost(), 0, "cost of a new name");
            bench.equal(bench.pickUp(menu, 2).getHoverName().getString(), "Blade", "the new name");
        }
        helper.succeed();
    }

    static SmithingMenu smithing(Bench bench, ItemStack base) {
        SmithingMenu menu = bench.open(new SmithingMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(PinnacleTemplate.ITEM, 4));
        menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.ECHO_SHARD, 4));
        menu.getSlot(SmithingMenu.BASE_SLOT).set(base);
        return menu;
    }

    static ItemStack maxedChestplate(Bench bench) {
        return bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 4, Enchantments.THORNS, 3, Enchantments.UNBREAKING, 5);
    }

    @GameTest
    public void pinnacleUpgradeChargesOnce(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> Bench.with(Settings.PINNACLE_PER_ITEM, 1, () -> {
                ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 3,
                        Enchantments.SWEEPING_EDGE, 3, Enchantments.UNBREAKING, 5);
                SmithingMenu menu = smithing(bench, sword);
                bench.player.setExperienceLevels(29);
                bench.isTrue(Pinnacle.isPreview(menu.getSlot(3).getItem()), "the result slot should show the item");
                bench.isTrue(bench.pickUp(menu, 3).isEmpty(), "29 levels shouldn't be enough");
                bench.player.setExperienceLevels(80);
                ItemStack upgraded = bench.pickUp(menu, 3);
                bench.isTrue(Pinnacle.isPinnacle(upgraded) && !Pinnacle.isPreview(upgraded), "the sword should be upgraded");
                // With Tax Free Levels 30 levels cost what the first 30 levels take, wherever the player stands.
                boolean flattened = FabricLoader.getInstance().isModLoaded("taxfreelevels");
                bench.equal(bench.player.experienceLevel, flattened ? 77 : 50, "levels after one upgrade");
                bench.equal(menu.getSlot(0).getItem().getCount(), 3, "templates left");
                bench.equal(menu.getSlot(2).getItem().getCount(), 3, "echo shards left");
                int raised = bench.level(upgraded, Enchantments.SHARPNESS) + bench.level(upgraded, Enchantments.LOOTING)
                        + bench.level(upgraded, Enchantments.SWEEPING_EDGE);
                bench.equal(raised, 12, "levels in all, one more than the maximum");

                menu = smithing(bench, upgraded);
                bench.shiftClick(menu, 3);
                ItemStack again = bench.carried(Items.DIAMOND_SWORD);
                bench.isTrue(Pinnacle.isPinnacle(again) && !Pinnacle.isPreview(again), "a shift-click should upgrade too");
                bench.equal(bench.player.experienceLevel, flattened ? 73 : 15, "levels after a second, dearer upgrade");
                bench.isTrue(bench.level(again, Enchantments.SHARPNESS) != bench.level(upgraded, Enchantments.SHARPNESS)
                        || bench.level(again, Enchantments.LOOTING) != bench.level(upgraded, Enchantments.LOOTING), "the extra level should move");
            }));
        }
        helper.succeed();
    }

    @GameTest
    public void maxedChestplateTakesAnUpgrade(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> {
                bench.player.setExperienceLevels(30);
                ItemStack unfinished = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 4);
                bench.isTrue(smithing(bench, unfinished).getSlot(3).getItem().isEmpty(), "an unfinished chestplate shouldn't match");
                ItemStack upgraded = bench.pickUp(smithing(bench, maxedChestplate(bench)), 3);
                bench.equal(bench.level(upgraded, Enchantments.PROTECTION), 5, "Protection after the upgrade");
                bench.equal(bench.level(upgraded, Enchantments.THORNS), 3, "Thorns after the upgrade");
                bench.equal(bench.player.experienceLevel, 0, "levels left");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void everyArmorPieceCanBeFinished(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var registries = helper.getLevel().registryAccess();
            bench.isTrue(Pinnacle.isReady(bench.item(Items.TURTLE_HELMET, Enchantments.PROTECTION, 4, Enchantments.RESPIRATION, 3,
                    Enchantments.AQUA_AFFINITY, 1, Enchantments.UNBREAKING, 5), registries), "a finished turtle helmet");
            bench.isTrue(Pinnacle.isReady(bench.item(Items.NETHERITE_LEGGINGS, Enchantments.PROTECTION, 4, Enchantments.SWIFT_SNEAK, 3,
                    Enchantments.UNBREAKING, 5), registries), "finished leggings");
            bench.isTrue(Pinnacle.isReady(bench.item(Items.NETHERITE_BOOTS, Enchantments.PROTECTION, 4, Enchantments.FEATHER_FALLING, 4,
                    Enchantments.SOUL_SPEED, 3, Enchantments.DEPTH_STRIDER, 3, Enchantments.UNBREAKING, 5), registries), "finished boots");
            bench.isTrue(Pinnacle.isReady(bench.item(Items.DIAMOND_AXE, Enchantments.LOOTING, 3, Enchantments.UNBREAKING, 5), registries),
                    "a finished combat axe");
            bench.isTrue(!Pinnacle.isReady(bench.item(Items.DIAMOND_AXE, Enchantments.UNBREAKING, 5), registries), "an axe with only Unbreaking");
        }
        helper.succeed();
    }

    @GameTest
    public void librarianBookIsRevealedWhenBought(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 3));
            ItemStack unidentified = new ItemStack(Items.ENCHANTED_BOOK);
            unidentified.set(TemperComponents.UNIDENTIFIED, net.minecraft.util.Unit.INSTANCE);
            MerchantOffers offers = new MerchantOffers();
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 15), unidentified, 8, 1, 0.2F));
            villager.setOffers(offers);
            villager.setTradingPlayer(bench.player);
            MerchantMenu menu = bench.open(new MerchantMenu(Bench.nextMenuId(), bench.player.getInventory(), villager));
            menu.getSlot(0).set(new ItemStack(Items.EMERALD, 30));
            bench.isTrue(UnidentifiedBooks.isUnidentified(menu.getSlot(2).getItem()), "the offer shouldn't give the enchantment away");
            ItemStack bought = bench.pickUp(menu, 2);
            checkRevealed(bench, bought);
            bench.shiftClick(menu, 2);
            checkRevealed(bench, bench.carried(Items.ENCHANTED_BOOK));
            bench.equal(menu.getSlot(0).getItem().getCount(), 0, "emeralds left after two books");
        }
        helper.succeed();
    }

    private static void checkRevealed(Bench bench, ItemStack book) {
        bench.isTrue(book.is(Items.ENCHANTED_BOOK) && !UnidentifiedBooks.isUnidentified(book), "a bought book should be identified");
        bench.equal(book.get(DataComponents.STORED_ENCHANTMENTS).size(), 1, "enchantments on the bought book");
    }

    private static ItemStack dropped(Bench bench, Item item) {
        return bench.helper.getLevel().getEntitiesOfClass(ItemEntity.class, bench.player.getBoundingBox().inflate(8)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).findFirst().orElse(ItemStack.EMPTY);
    }

    /** Takes a result with a number key, the drop key and a bundle, which each move it in their own way. */
    static ItemStack takeAnotherWay(Bench bench, AbstractContainerMenu menu, int slot, int way) {
        Item item = menu.getSlot(slot).getItem().getItem();
        bench.player.getInventory().clearContent();
        switch (way) {
            case 0 -> menu.clicked(slot, 3, ContainerInput.SWAP, bench.player);
            case 1 -> menu.clicked(slot, 0, ContainerInput.THROW, bench.player);
            default -> {
                menu.setCarried(new ItemStack(Items.BUNDLE));
                menu.clicked(slot, 0, ContainerInput.PICKUP, bench.player);
                ItemStack bundle = menu.getCarried();
                menu.setCarried(ItemStack.EMPTY);
                return bundle.get(DataComponents.BUNDLE_CONTENTS).itemCopies().findFirst().orElse(ItemStack.EMPTY);
            }
        }
        return way == 0 ? bench.player.getInventory().getItem(3) : dropped(bench, item);
    }

    @GameTest
    public void everyWayOfTakingAnUpgradeCompletesIt(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> {
                for (int way = 0; way < 3; way++) {
                    SmithingMenu menu = smithing(bench, maxedChestplate(bench));
                    bench.player.setExperienceLevels(29);
                    bench.isTrue(takeAnotherWay(bench, menu, 3, way).isEmpty(), "29 levels shouldn't be enough, way " + way);
                    bench.player.setExperiencePoints(0);
                    bench.player.setExperienceLevels(30);
                    ItemStack upgraded = takeAnotherWay(bench, menu, 3, way);
                    bench.equal(bench.level(upgraded, Enchantments.PROTECTION), 5, "Protection after taking the upgrade, way " + way);
                    bench.isTrue(!Pinnacle.isPreview(upgraded), "nothing should be left of the preview, way " + way);
                    bench.equal(bench.player.experienceLevel, 0, "levels left, way " + way);
                    bench.equal(menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem().getCount(), 3, "templates left, way " + way);
                    bench.isTrue(menu.getSlot(SmithingMenu.BASE_SLOT).getItem().isEmpty(), "the chestplate should be used up, way " + way);
                }
            });
        }
        helper.succeed();
    }

    @GameTest
    public void everyWayOfTakingALibrariansBookRevealsIt(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (int way = 0; way < 3; way++) {
                Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 3));
                ItemStack unidentified = new ItemStack(Items.ENCHANTED_BOOK);
                unidentified.set(TemperComponents.UNIDENTIFIED, net.minecraft.util.Unit.INSTANCE);
                MerchantOffers offers = new MerchantOffers();
                offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 15), unidentified, 1, 1, 0.2F));
                villager.setOffers(offers);
                villager.setTradingPlayer(bench.player);
                MerchantMenu menu = bench.open(new MerchantMenu(Bench.nextMenuId(), bench.player.getInventory(), villager));
                menu.getSlot(0).set(new ItemStack(Items.EMERALD, 15));
                checkRevealed(bench, takeAnotherWay(bench, menu, 2, way));
                bench.isTrue(menu.getSlot(0).getItem().isEmpty(), "the emeralds should be spent, way " + way);
                villager.discard();
            }
        }
        helper.succeed();
    }
}
