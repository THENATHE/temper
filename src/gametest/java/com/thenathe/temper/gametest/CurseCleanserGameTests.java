package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Curses lifted with an amethyst shard. With Vanilla+ Features in the run they also show that only one of the two does it. */
public class CurseCleanserGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    static GrindstoneMenu grindstone(Bench bench, ItemStack top, ItemStack bottom) {
        bench.player.getInventory().clearContent();
        GrindstoneMenu menu = bench.open(new GrindstoneMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(top);
        menu.getSlot(1).set(bottom);
        return menu;
    }

    private static ItemStack shards(int count) {
        return new ItemStack(Items.AMETHYST_SHARD, count);
    }

    static int count(Bench bench, Item item) {
        return bench.player.getInventory().countItem(item);
    }

    static void noExperience(Bench bench) {
        bench.isTrue(bench.helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                new AABB(bench.helper.absolutePos(WORKPLACE)).inflate(3)).isEmpty(), "there should be no experience");
    }

    /** Vanilla+ Features before 1.3.2 doesn't know what Temper took over from it and goes on doing it itself. */
    static boolean olderVanillaPlus() {
        return FabricLoader.getInstance().getModContainer("vanilla_plus_features").map(mod -> {
            try {
                return mod.getMetadata().getVersion().compareTo(Version.parse("1.3.2")) < 0;
            } catch (VersionParsingException impossible) {
                throw new AssertionError(impossible);
            }
        }).orElse(false);
    }

    /** A sword with something in everything that Temper and the game keep on it. */
    static ItemStack storiedSword(Bench bench) {
        ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 6, Enchantments.LOOTING, 2, Enchantments.UNBREAKING, 4);
        EnchantmentSwaps.rest(sword, Enchantments.SMITE, 6);
        EnchantmentSwaps.rest(sword, Enchantments.BANE_OF_ARTHROPODS, 3);
        sword.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.LOOTING, 41, Enchantments.BANE_OF_ARTHROPODS, 7)));
        sword.set(TemperComponents.PINNACLE_HISTORY, new PinnacleHistory(3));
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Old Friend"));
        sword.set(DataComponents.REPAIR_COST, 7);
        sword.setDamageValue(321);
        return sword;
    }

    static ItemStack cursed(Bench bench, ItemStack stack) {
        ItemStack result = stack.copy();
        result.enchant(bench.enchantment(Enchantments.VANISHING_CURSE), 1);
        result.enchant(bench.enchantment(Enchantments.BINDING_CURSE), 1);
        return result;
    }

    @GameTest
    public void onlyTheCursesGo(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
            ItemStack sword = storiedSword(bench);
            for (boolean shardOnTop : List.of(false, true)) {
                ItemStack cursed = cursed(bench, sword);
                bench.equal(bench.level(cursed, Enchantments.BINDING_CURSE), 1, "Curse of Binding to begin with");
                GrindstoneMenu menu = shardOnTop ? grindstone(bench, shards(3), cursed) : grindstone(bench, cursed, shards(3));
                ItemStack shown = menu.getSlot(2).getItem().copy();
                ItemStack taken = bench.pickUp(menu, 2);
                String order = shardOnTop ? ", shard on top" : ", shard below";
                bench.isTrue(ItemStack.matches(shown, sword), "result shown" + order + ": " + shown.getComponentsPatch());
                bench.isTrue(ItemStack.matches(taken, sword), "result taken" + order + ": " + taken.getComponentsPatch());
                bench.equal(menu.getSlot(shardOnTop ? 0 : 1).getItem().getCount(), 2, "shards left" + order);
                bench.isTrue(menu.getSlot(shardOnTop ? 1 : 0).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(), "the item should be gone" + order);
                bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards" + order);
            }
            noExperience(bench);
        }));
    }

    @GameTest
    public void everyWayOfTakingItPaysOnce(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2);

            GrindstoneMenu menu = grindstone(bench, cursed(bench, sword), shards(2));
            bench.shiftClick(menu, 2);
            bench.isTrue(ItemStack.matches(bench.carried(Items.IRON_SWORD), sword), "sword after a shift-click: " + bench.carried(Items.IRON_SWORD).getComponentsPatch());
            bench.equal(count(bench, Items.IRON_SWORD), 1, "swords after a shift-click");
            bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards after a shift-click");
            bench.equal(menu.getSlot(1).getItem().getCount(), 1, "shards left after a shift-click");

            menu = grindstone(bench, cursed(bench, sword), shards(2));
            menu.clicked(2, 4, ContainerInput.SWAP, bench.player);
            bench.isTrue(ItemStack.matches(bench.player.getInventory().getItem(4), sword), "sword after pressing a number key");
            bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards after pressing a number key");
            bench.equal(menu.getSlot(1).getItem().getCount(), 1, "shards left after pressing a number key");

            menu = grindstone(bench, cursed(bench, sword), shards(2));
            for (int slot = 0; slot < 36; slot++) {
                bench.player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            bench.shiftClick(menu, 2);
            bench.isTrue(!menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().getCount() == 2, "a full inventory should leave everything where it is");
            noExperience(bench);
        });
    }

    private static int dropped(Bench bench, Item item) {
        return bench.helper.getLevel().getEntitiesOfClass(ItemEntity.class, bench.player.getBoundingBox().inflate(6)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest
    public void theDropKeyPaysOnceForEach(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack compasses = bench.item(Items.COMPASS, Enchantments.VANISHING_CURSE, 1);
            compasses.setCount(5);
            GrindstoneMenu menu = grindstone(bench, compasses, shards(3));
            menu.clicked(2, 0, ContainerInput.THROW, bench.player);
            bench.equal(dropped(bench, Items.COMPASS), 1, "compasses dropped with the drop key");
            bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards after the drop key");
            menu.clicked(2, 1, ContainerInput.THROW, bench.player);
            bench.equal(dropped(bench, Items.COMPASS), 3, "compasses dropped once the shards are gone");
            bench.equal(count(bench, Items.ECHO_SHARD), 3, "echo shards after dropping all");
            bench.equal(menu.getSlot(0).getItem().getCount(), 2, "cursed compasses left");
            bench.isTrue(menu.getSlot(1).getItem().isEmpty(), "every shard should be used");
        });
    }

    @GameTest
    public void withoutRoomTheEchoShardDrops(GameTestHelper helper) {
        run(helper, bench -> {
            GrindstoneMenu menu = grindstone(bench, cursed(bench, new ItemStack(Items.IRON_SWORD)), shards(2));
            for (int slot = 0; slot < 36; slot++) {
                bench.player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            bench.isTrue(bench.pickUp(menu, 2).is(Items.IRON_SWORD), "the sword can still go on the cursor");
            bench.equal(dropped(bench, Items.ECHO_SHARD), 1, "echo shards on the ground");
            bench.equal(menu.getSlot(1).getItem().getCount(), 1, "shards left");

            bench.player.getInventory().clearContent();
            menu.removed(bench.player);
            bench.equal(count(bench, Items.AMETHYST_SHARD), 1, "shards given back when the grindstone closes");
            bench.equal(count(bench, Items.IRON_SWORD), 0, "swords given back, since the result was taken");
        });
    }

    @GameTest
    public void shardsGoInWithAShiftClick(GameTestHelper helper) {
        run(helper, bench -> {
            GrindstoneMenu menu = grindstone(bench, ItemStack.EMPTY, ItemStack.EMPTY);
            bench.player.getInventory().setItem(0, shards(5));
            bench.player.getInventory().setItem(1, cursed(bench, new ItemStack(Items.IRON_SWORD)));
            bench.shiftClick(menu, 30);
            bench.shiftClick(menu, 31);
            bench.isTrue(menu.getSlot(0).getItem().is(Items.AMETHYST_SHARD) && menu.getSlot(1).getItem().is(Items.IRON_SWORD), "both should go in");
            ItemStack sword = bench.pickUp(menu, 2);
            bench.isTrue(sword.is(Items.IRON_SWORD) && !sword.isEnchanted(), "the sword should come out plain");
        });
    }

    @GameTest
    public void stackedItemsAreCleansedOneByOne(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack compasses = bench.item(Items.COMPASS, Enchantments.VANISHING_CURSE, 1);
            compasses.setCount(3);
            GrindstoneMenu menu = grindstone(bench, compasses, shards(2));
            for (int left = 2; left >= 1; left--) {
                ItemStack compass = bench.pickUp(menu, 2);
                bench.isTrue(compass.getCount() == 1 && !compass.isEnchanted(), "one plain compass, was " + compass);
                bench.equal(menu.getSlot(0).getItem().getCount(), left, "compasses left");
            }
            bench.isTrue(menu.getSlot(1).getItem().isEmpty(), "both shards should be used");
            bench.equal(count(bench, Items.ECHO_SHARD), 2, "echo shards");
        });
    }

    @GameTest
    public void whatHasNoCurseIsRefused(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack book = bench.item(Items.ENCHANTED_BOOK, Enchantments.VANISHING_CURSE, 1);
            for (ItemStack stack : List.of(storiedSword(bench), new ItemStack(Items.DIAMOND_SWORD), book)) {
                bench.isTrue(grindstone(bench, stack.copy(), shards(1)).getSlot(2).getItem().isEmpty(), stack + " above a shard should give nothing");
                bench.isTrue(grindstone(bench, shards(1), stack.copy()).getSlot(2).getItem().isEmpty(), stack + " below a shard should give nothing");
            }
            bench.isTrue(grindstone(bench, shards(1), ItemStack.EMPTY).getSlot(2).getItem().isEmpty(), "a shard alone should give nothing");
            ItemStack stripped = grindstone(bench, cursed(bench, storiedSword(bench)), ItemStack.EMPTY).getSlot(2).getItem();
            bench.isTrue(bench.level(stripped, Enchantments.VANISHING_CURSE) == 1 && bench.level(stripped, Enchantments.SHARPNESS) == 0,
                    "without a shard a grindstone should work as ever");
        });
    }

    @GameTest
    public void theSettingTurnsItOff(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack cursed = cursed(bench, new ItemStack(Items.IRON_SWORD));
            Bench.with(Settings.CURSE_CLEANSER, false, () -> {
                GrindstoneMenu menu = grindstone(bench, cursed.copy(), shards(1));
                bench.equal(menu.getSlot(1).mayPlace(shards(1)), olderVanillaPlus(), "whether the grindstone takes a shard");
                bench.equal(!menu.getSlot(2).getItem().isEmpty(), olderVanillaPlus(), "whether there is a result");
            });
            // Turned off between seeing the result and taking it: still one shard for one item.
            GrindstoneMenu menu = grindstone(bench, cursed.copy(), shards(5));
            Bench.with(Settings.CURSE_CLEANSER, false, () -> bench.isTrue(!bench.pickUp(menu, 2).isEnchanted(), "the sword should be plain"));
            bench.equal(menu.getSlot(1).getItem().getCount(), 4, "shards left");
            bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards");
        });
    }

    @GameTest
    public void aCurseAtRestGoesToo(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2);
            ItemStack plain = sword.copy();
            EnchantmentSwaps.rest(sword, Enchantments.VANISHING_CURSE, 1);
            if (olderVanillaPlus()) {
                sword.enchant(bench.enchantment(Enchantments.BINDING_CURSE), 1);
            }
            ItemStack cleansed = bench.pickUp(grindstone(bench, sword, shards(1)), 2);
            bench.equal(bench.level(cleansed, Enchantments.BINDING_CURSE), 0, "Curse of Binding");
            if (!olderVanillaPlus()) {
                bench.isTrue(ItemStack.matches(cleansed, plain), "the sword should be as before the curse: " + cleansed.getComponentsPatch());
            }
        });
    }

    @GameTest
    public void aCleansedItemCanBeUpgraded(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 3, Enchantments.SWEEPING_EDGE, 3,
                    Enchantments.UNBREAKING, bench.enchantment(Enchantments.UNBREAKING).value().getMaxLevel(), Enchantments.VANISHING_CURSE, 1);
            bench.isTrue(!Pinnacle.isReady(sword, helper.getLevel().registryAccess()), "a cursed sword shouldn't be ready for an upgrade");
            ItemStack cleansed = bench.pickUp(grindstone(bench, sword, shards(1)), 2);
            bench.isTrue(Pinnacle.isReady(cleansed, helper.getLevel().registryAccess()), "the cleansed sword should be ready for an upgrade");
        });
    }

    /** A smithing table without a template. */
    static SmithingMenu smithing(Bench bench, ItemStack base, ItemStack addition) {
        bench.player.getInventory().clearContent();
        SmithingMenu menu = bench.open(new SmithingMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(SmithingMenu.BASE_SLOT).set(base);
        menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(addition);
        return menu;
    }

    private static void runAtSmithingTable(GameTestHelper helper, Consumer<Bench> test) {
        run(helper, bench -> {
            helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
            test.accept(bench);
        });
    }

    @GameTest
    public void aSmithingTableLiftsCursesToo(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
            ItemStack sword = storiedSword(bench);
            SmithingMenu menu = smithing(bench, cursed(bench, sword), shards(3));
            ItemStack shown = menu.getSlot(SmithingMenu.RESULT_SLOT).getItem().copy();
            ItemStack taken = bench.pickUp(menu, SmithingMenu.RESULT_SLOT);
            bench.isTrue(ItemStack.matches(shown, sword), "result shown: " + shown.getComponentsPatch());
            bench.isTrue(ItemStack.matches(taken, sword), "result taken: " + taken.getComponentsPatch());
            bench.equal(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount(), 2, "shards left");
            bench.isTrue(menu.getSlot(SmithingMenu.BASE_SLOT).getItem().isEmpty(), "the cursed sword should be used up");
            bench.isTrue(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(), "nothing more should be shown");
            bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards");
            noExperience(bench);
        }));
    }

    @GameTest
    public void everyWayOfTakingItFromASmithingTablePaysOnce(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> {
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2);
            for (int way = 0; way < 3; way++) {
                SmithingMenu menu = smithing(bench, cursed(bench, sword), shards(2));
                ItemStack taken = WorkshopGameTests.takeAnotherWay(bench, menu, SmithingMenu.RESULT_SLOT, way);
                bench.isTrue(ItemStack.matches(taken, sword), "sword taken, way " + way + ": " + taken.getComponentsPatch());
                bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards, way " + way);
                bench.equal(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount(), 1, "shards left, way " + way);
                bench.isTrue(menu.getSlot(SmithingMenu.BASE_SLOT).getItem().isEmpty(), "the cursed sword should be used up, way " + way);
            }

            SmithingMenu menu = smithing(bench, cursed(bench, sword), shards(2));
            for (int slot = 0; slot < 36; slot++) {
                bench.player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            bench.shiftClick(menu, SmithingMenu.RESULT_SLOT);
            bench.isTrue(!menu.getSlot(SmithingMenu.BASE_SLOT).getItem().isEmpty(), "a full inventory should leave the sword where it is");
            bench.equal(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount(), 2, "shards with a full inventory");
            bench.isTrue(bench.pickUp(menu, SmithingMenu.RESULT_SLOT).is(Items.IRON_SWORD), "the sword can still go on the cursor");
            bench.equal(dropped(bench, Items.ECHO_SHARD), 1, "echo shards on the ground");
        });
    }

    @GameTest
    public void aSmithingTableTakesStacksOneByOne(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> {
            ItemStack compasses = bench.item(Items.COMPASS, Enchantments.VANISHING_CURSE, 1);
            compasses.setCount(5);
            SmithingMenu menu = smithing(bench, ItemStack.EMPTY, ItemStack.EMPTY);
            bench.player.getInventory().setItem(0, compasses);
            bench.player.getInventory().setItem(1, shards(3));
            bench.shiftClick(menu, 31);
            bench.shiftClick(menu, 32);
            bench.equal(menu.getSlot(SmithingMenu.BASE_SLOT).getItem().getCount(), 5, "compasses in the smithing table");
            bench.equal(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount(), 3, "shards in the smithing table");

            ItemStack compass = bench.pickUp(menu, SmithingMenu.RESULT_SLOT);
            bench.isTrue(compass.getCount() == 1 && !compass.isEnchanted(), "one plain compass, was " + compass);
            bench.shiftClick(menu, SmithingMenu.RESULT_SLOT);
            bench.equal(count(bench, Items.COMPASS), 2, "compasses after a shift-click, which goes on until the shards are gone");
            bench.equal(count(bench, Items.ECHO_SHARD), 3, "echo shards");
            bench.equal(menu.getSlot(SmithingMenu.BASE_SLOT).getItem().getCount(), 2, "cursed compasses left");
            bench.isTrue(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().isEmpty(), "every shard should be used");
        });
    }

    @GameTest
    public void aSmithingTableRefusesWhatHasNoCurse(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> {
            ItemStack book = bench.item(Items.ENCHANTED_BOOK, Enchantments.VANISHING_CURSE, 1);
            for (ItemStack stack : List.of(storiedSword(bench), new ItemStack(Items.DIAMOND_CHESTPLATE), book)) {
                bench.isTrue(smithing(bench, stack.copy(), shards(1)).getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(), stack + " should give nothing");
            }
            ItemStack cursed = cursed(bench, new ItemStack(Items.IRON_SWORD));
            bench.isTrue(smithing(bench, cursed.copy(), new ItemStack(Items.ECHO_SHARD)).getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(),
                    "an echo shard should give nothing");

            // Something no recipe wants, so only the cleanser can make the table take it.
            ItemStack pumpkin = bench.item(Items.CARVED_PUMPKIN, Enchantments.BINDING_CURSE, 1);
            Bench.with(Settings.CURSE_CLEANSER, false, () -> {
                SmithingMenu menu = smithing(bench, pumpkin.copy(), shards(1));
                bench.equal(menu.getSlot(SmithingMenu.BASE_SLOT).mayPlace(pumpkin), olderVanillaPlus(), "whether it takes a cursed pumpkin when turned off");
                bench.equal(!menu.getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(), olderVanillaPlus(), "whether there is a result when turned off");
            });
            SmithingMenu menu = smithing(bench, pumpkin.copy(), shards(5));
            Bench.with(Settings.CURSE_CLEANSER, false, () -> bench.isTrue(!bench.pickUp(menu, SmithingMenu.RESULT_SLOT).isEnchanted(), "the pumpkin should be plain"));
            bench.equal(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount(), 4, "shards left");
            bench.equal(count(bench, Items.ECHO_SHARD), 1, "echo shards");
        });
    }

    /** A template in the table always means the game's own recipes, on a cursed item as well. */
    @GameTest
    public void otherSmithingStaysAsItWas(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> Bench.withUnbreakingLeftAlone(() -> {
            SmithingMenu menu = smithing(bench, cursed(bench, new ItemStack(Items.DIAMOND_CHESTPLATE)), new ItemStack(Items.NETHERITE_INGOT, 2));
            menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 2));
            ItemStack netherite = bench.pickUp(menu, SmithingMenu.RESULT_SLOT);
            bench.isTrue(netherite.is(Items.NETHERITE_CHESTPLATE), "a netherite upgrade should work, was " + netherite);
            bench.equal(bench.level(netherite, Enchantments.BINDING_CURSE), 1, "Curse of Binding after a netherite upgrade");
            bench.equal(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount(), 1, "ingots left");

            menu = smithing(bench, netherite, shards(2));
            menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, 2));
            ItemStack trimmed = bench.pickUp(menu, SmithingMenu.RESULT_SLOT);
            bench.isTrue(trimmed.has(DataComponents.TRIM), "an amethyst trim should go on");
            bench.equal(bench.level(trimmed, Enchantments.BINDING_CURSE), 1, "Curse of Binding after a trim");
            bench.equal(count(bench, Items.ECHO_SHARD), 0, "echo shards after a trim");

            ItemStack cleansed = bench.pickUp(smithing(bench, trimmed.copy(), shards(1)), SmithingMenu.RESULT_SLOT);
            bench.isTrue(!cleansed.isEnchanted() && Objects.equals(cleansed.get(DataComponents.TRIM), trimmed.get(DataComponents.TRIM)),
                    "the curses should go and the trim stay");

            ItemStack chestplate = WorkshopGameTests.maxedChestplate(bench);
            chestplate.enchant(bench.enchantment(Enchantments.VANISHING_CURSE), 1);
            bench.isTrue(WorkshopGameTests.smithing(bench, chestplate.copy()).getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(),
                    "a cursed chestplate shouldn't take an upgrade");
            ItemStack plain = bench.pickUp(smithing(bench, chestplate, shards(1)), SmithingMenu.RESULT_SLOT);
            bench.player.setExperiencePoints(0);
            bench.player.setExperienceLevels(30);
            ItemStack upgraded = bench.pickUp(WorkshopGameTests.smithing(bench, plain), SmithingMenu.RESULT_SLOT);
            bench.isTrue(Pinnacle.isPinnacle(upgraded) && !Pinnacle.isPreview(upgraded), "the cleansed chestplate should take an upgrade");
            bench.equal(bench.player.experienceLevel, 0, "levels left after the upgrade");
        }));
    }
}
