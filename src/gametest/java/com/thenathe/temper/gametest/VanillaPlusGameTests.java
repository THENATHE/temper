package com.thenathe.temper.gametest;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.durability.MendingPerks;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.repair.FieldRepairKit;
import com.thenathe.temper.repair.MendingFromMaterial;
import com.thenathe.temper.station.Salvage;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Elytra joined to chestplates by Vanilla+ Features. Only meaningful with that mod in the test run (see
 * {@code -PotherMods} in build.gradle); without it these tests say they were skipped.
 */
public class VanillaPlusGameTests {
    static void run(GameTestHelper helper, Consumer<Bench> test) {
        if (!FabricLoader.getInstance().isModLoaded("vanilla_plus_features")) {
            Temper.LOGGER.info("Vanilla+ Features isn't here: skipped");
        } else {
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.ANVIL);
            try (Bench bench = new Bench(helper)) {
                bench.player.setExperienceLevels(100);
                test.accept(bench);
            }
        }
        helper.succeed();
    }

    private static AnvilMenu anvil(Bench bench, ItemStack left, ItemStack right) {
        AnvilMenu menu = bench.open(new AnvilMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(left);
        menu.getSlot(1).set(right);
        return menu;
    }

    static ItemStack join(Bench bench, ItemStack chestplate, ItemStack elytra) {
        ItemStack joined = bench.pickUp(anvil(bench, chestplate.copy(), elytra.copy()), 2);
        bench.isTrue(joined.has(DataComponents.GLIDER), "the anvil should join the elytra to the chestplate");
        return joined;
    }

    /** The chestplate that comes off, with the elytra left in the player's inventory. */
    static ItemStack separate(Bench bench, ItemStack joined) {
        bench.player.getInventory().clearContent();
        GrindstoneMenu menu = bench.open(new GrindstoneMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(joined.copy());
        return bench.pickUp(menu, 2);
    }

    private static ItemStack usedElytra(Bench bench) {
        ItemStack elytra = bench.item(Items.ELYTRA, Enchantments.UNBREAKING, 2);
        elytra.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.UNBREAKING, 41)));
        elytra.setDamageValue(12);
        return elytra;
    }

    private static ItemStack usedChestplate(Bench bench) {
        ItemStack chestplate = bench.item(Items.NETHERITE_CHESTPLATE, Enchantments.PROTECTION, 5, Enchantments.UNBREAKING, 5,
                Enchantments.MENDING, 1, Enchantments.THORNS, 2);
        chestplate.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.THORNS, 33)));
        chestplate.set(TemperComponents.PINNACLE_HISTORY, new PinnacleHistory(3));
        chestplate.setDamageValue(77);
        return chestplate;
    }

    @GameTest
    public void joiningAndSeparatingKeepsEverything(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack chestplate = usedChestplate(bench);
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, chestplate, elytra);
            for (var component : List.of(DataComponents.ENCHANTMENTS, TemperComponents.PROGRESS,
                    TemperComponents.PINNACLE_HISTORY, DataComponents.DAMAGE)) {
                bench.equal(joined.get(component), chestplate.get(component), component + " on the joined item");
            }
            bench.isTrue(Pinnacle.isPinnacle(joined), "the joined item should still count as upgraded");
            ItemStack back = separate(bench, joined);
            bench.isTrue(ItemStack.matches(back, chestplate), "chestplate should come back as it was: " + back.getComponentsPatch());
            ItemStack wings = bench.carried(Items.ELYTRA);
            bench.isTrue(ItemStack.matches(wings, elytra), "elytra should come back as it was: " + wings.getComponentsPatch());
        });
    }

    @GameTest
    public void aJoinedElytraStaysWhenACurseIsLifted(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack chestplate = usedChestplate(bench);
            ItemStack elytra = usedElytra(bench);
            ItemStack uncursed = join(bench, chestplate, elytra);
            ItemStack cursed = chestplate.copy();
            cursed.enchant(bench.enchantment(Enchantments.BINDING_CURSE), 1);
            ItemStack joined = join(bench, cursed, elytra);
            for (boolean shardOnTop : List.of(false, true)) {
                ItemStack shard = new ItemStack(Items.AMETHYST_SHARD);
                GrindstoneMenu menu = shardOnTop ? CurseCleanserGameTests.grindstone(bench, shard, joined.copy())
                        : CurseCleanserGameTests.grindstone(bench, joined.copy(), shard);
                ItemStack cleansed = bench.pickUp(menu, 2);
                String order = shardOnTop ? ", shard on top" : ", shard below";
                bench.isTrue(ItemStack.matches(cleansed, uncursed), "the joined item" + order + ": " + cleansed.getComponentsPatch());
                bench.isTrue(bench.carried(Items.ELYTRA).isEmpty(), "the elytra should stay on" + order);
                ItemStack back = separate(bench, cleansed);
                bench.isTrue(ItemStack.matches(back, chestplate), "the chestplate on its own" + order + ": " + back.getComponentsPatch());
                bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra on its own" + order);
            }
        });
    }

    @GameTest
    public void aJoinedElytraSurvivesTheOtherRepairs(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.MENDING_FROM_MATERIAL, true).with(Settings.MENDING, MendingMode.KEEPS), () -> {
            ItemStack chestplate = usedChestplate(bench);
            chestplate.setDamageValue(300);
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, chestplate, elytra);
            bench.isTrue(Salvage.yields(joined).isEmpty(), "a joined chestplate shouldn't be salvaged");
            bench.isTrue(SalvageGameTests.stonecutter(bench, joined.copy()).getVisibleRecipes().isEmpty(), "a stonecutter should offer nothing for it");

            bench.player.getInventory().clearContent();
            bench.player.setItemSlot(EquipmentSlot.CHEST, joined);
            bench.player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 1));
            MendingFromMaterial.repairEquipment(bench.player);
            bench.equal(joined.getDamageValue(), 300 - Math.ceilDiv(joined.getMaxDamage(), 3), "damage after a diamond");
            bench.player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            joined.setDamageValue(300);
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, joined);
            ItemStack kit = bench.hold(new ItemStack(FieldRepairKit.ITEM));
            bench.player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 1));
            bench.player.gameMode.useItem(bench.player, helper.getLevel(), kit, InteractionHand.MAIN_HAND);
            bench.equal(joined.getDamageValue(), 300 - Math.ceilDiv(joined.getMaxDamage(), 3) / 2, "damage after the kit");
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);

            TemperTableMenu menu = TransferGameTests.table(bench, joined.copy(), new ItemStack(Items.IRON_CHESTPLATE));
            menu.choose(bench.player, bench.enchantment(Enchantments.THORNS));
            ItemStack given = menu.getSlot(0).getItem();
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.THORNS), 2, "Thorns off the joined chestplate");
            menu = TransferGameTests.table(bench, menu.getSlot(1).getItem().copy(), given.copy());
            menu.choose(bench.player, bench.enchantment(Enchantments.THORNS));
            ItemStack returned = menu.getSlot(1).getItem();
            bench.equal(bench.level(returned, Enchantments.THORNS), 2, "Thorns back on the joined chestplate");

            helper.setBlock(new BlockPos(2, 1, 3), Blocks.GRINDSTONE);
            ItemStack back = separate(bench, returned);
            bench.isTrue(back.is(Items.NETHERITE_CHESTPLATE) && Pinnacle.isPinnacle(back), "the chestplate should still be upgraded");
            bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra should come back as it was");
        }));
    }

    @GameTest
    public void nobodyPaysForWhatTheElytraInsideHas(GameTestHelper helper) {
        run(helper, bench -> {
            var swiftness = CustomEnchantments.SWIFTNESS.key();
            ItemStack joined = join(bench, new ItemStack(Items.DIAMOND_CHESTPLATE), bench.item(Items.ELYTRA, swiftness, 1));
            TemperTableMenu menu = TransferGameTests.table(bench, bench.item(Items.ELYTRA, swiftness, 2), joined);
            bench.equal(WorkshopGameTests.status(bench, menu, swiftness), Status.APPLIED, "Swiftness onto a chestplate whose elytra has it");
        });
    }

    @GameTest
    public void aJoinedElytraStaysThroughTheGildedUpgrade(GameTestHelper helper) {
        run(helper, bench -> {
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
            ItemStack chestplate = bench.item(Items.GOLDEN_CHESTPLATE, Enchantments.PROTECTION, 3, Enchantments.UNBREAKING, 2);
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, chestplate, elytra);
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
            ItemStack upgraded = bench.pickUp(GildedUpgradeGameTests.smithing(bench, joined), 3);
            bench.isTrue(upgraded.is(Items.NETHERITE_CHESTPLATE) && upgraded.has(DataComponents.GLIDER), "still joined: " + upgraded);
            bench.equal(bench.level(upgraded, Enchantments.PROTECTION), 3, "Protection on the joined netherite chestplate");
            ItemStack back = separate(bench, upgraded);
            bench.isTrue(back.is(Items.NETHERITE_CHESTPLATE) && !back.has(DataComponents.GLIDER), "a plain netherite chestplate comes off: " + back);
            bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra as it was");
        });
    }

    static void fly(Bench bench, ItemStack worn, int seconds) {
        bench.player.setItemSlot(EquipmentSlot.CHEST, worn);
        bench.player.setOnGround(false);
        bench.player.startFallFlying();
        for (int tick = 0; tick < seconds * 20; tick++) {
            bench.player.setOnGround(false);
            if (!bench.player.isFallFlying()) {
                bench.player.startFallFlying();
            }
            bench.player.doTick();
        }
    }

    @GameTest
    public void flyingWearsAndTeachesSlowly(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack joined = join(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 1), new ItemStack(Items.ELYTRA));
            fly(bench, joined, 300);
            int wear = joined.getDamageValue();
            int points = Bench.points(joined, Enchantments.PROTECTION);
            Temper.LOGGER.info("300 s of flight: {} wear, {} progress", wear, points);
            bench.isTrue(wear > 280 && wear <= 300, "five minutes of flight should wear about 300, wore " + wear);
            bench.isTrue(points > 8 && points < 60, "five minutes of flight should teach about 30, taught " + points);

            bench.player.stopFallFlying();
            bench.player.setOnGround(true);
            int before = Bench.points(joined, Enchantments.PROTECTION);
            bench.player.setItemSlot(EquipmentSlot.CHEST, joined);
            joined.hurtAndBreak(4, bench.player, EquipmentSlot.CHEST);
            bench.isTrue(Bench.points(joined, Enchantments.PROTECTION) >= before + 4, "hits should teach the joined item in full");
        });
    }

    @GameTest
    public void flyingNeverWearsAnUnbreakableChestplate(GameTestHelper helper) {
        run(helper, bench -> {
            boolean neverWears = TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS);
            for (Item chestplate : List.of(Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE, Items.LEATHER_CHESTPLATE)) {
                ItemStack joined = join(bench, bench.item(chestplate, Enchantments.PROTECTION, 1, Enchantments.UNBREAKING, 5), usedElytra(bench));
                fly(bench, joined, 600);
                Temper.LOGGER.info("600 s of flight with Unbreaking V: {} wear", joined.getDamageValue());
                bench.equal(joined.getDamageValue() == 0, neverWears, "ten minutes of flight leave " + joined + " unworn");
                bench.isTrue(Bench.points(joined, Enchantments.PROTECTION) > 0 || bench.level(joined, Enchantments.PROTECTION) > 1, "flying should still teach it");
                separate(bench, joined);
                bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), usedElytra(bench)), "the elytra inside should be as it was");
            }
        });
    }

    @GameTest
    public void swappingLeavesTheElytraAlone(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
            ItemStack chestplate = usedChestplate(bench);
            EnchantmentSwaps.rest(chestplate, Enchantments.FIRE_PROTECTION, 3);
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, chestplate, elytra);
            bench.equal(joined.get(TemperComponents.RESTING_ENCHANTMENTS), chestplate.get(TemperComponents.RESTING_ENCHANTMENTS), "what rests on the joined item");

            bench.hold(joined);
            EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.FIRE_PROTECTION));
            bench.equal(bench.level(joined, Enchantments.FIRE_PROTECTION), 3, "Fire Protection after the swap");
            bench.equal(bench.resting(joined, Enchantments.PROTECTION), 5, "Protection at rest, with its pinnacle level");
            bench.isTrue(joined.has(DataComponents.GLIDER), "it should keep its wings");
            fly(bench, joined, 5);
            bench.isTrue(bench.player.isFallFlying(), "and still fly");

            bench.hold(joined);
            EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.PROTECTION));
            ItemStack back = separate(bench, joined);
            bench.isTrue(ItemStack.isSameItem(back, chestplate) && !back.has(DataComponents.GLIDER), "the chestplate should come off");
            bench.equal(back.get(DataComponents.ENCHANTMENTS), chestplate.get(DataComponents.ENCHANTMENTS), "enchantments after swapping there and back");
            bench.equal(back.get(TemperComponents.RESTING_ENCHANTMENTS), chestplate.get(TemperComponents.RESTING_ENCHANTMENTS), "what rests after taking it apart");
            bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra should come back as it was");
        }));
    }

    private static BlockPos findGrave(Bench bench) {
        return BlockPos.betweenClosedStream(bench.player.getBoundingBox().inflate(4))
                .filter(pos -> bench.helper.getLevel().getBlockState(pos).is(Blocks.MOSSY_STONE_BRICK_WALL))
                .map(BlockPos::immutable).findFirst().orElseThrow(() -> new AssertionError("no grave near " + bench.player.blockPosition()));
    }

    private static List<ItemEntity> lyingAbout(Bench bench) {
        return bench.helper.getLevel().getEntitiesOfClass(ItemEntity.class, bench.player.getBoundingBox().inflate(6));
    }

    private static void openGrave(Bench bench, BlockPos grave) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(grave), Direction.UP, grave, false);
        bench.player.gameMode.useItemOn(bench.player, bench.helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
    }

    private static void dieWith(Bench bench, ItemStack sword, ItemStack chestplate) {
        bench.player.getInventory().clearContent();
        bench.player.getInventory().setItem(4, sword.copy());
        bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate.copy());
        bench.player.kill(bench.helper.getLevel());
        bench.isTrue(bench.player.isDeadOrDying(), "the player should have died");
        bench.isTrue(lyingAbout(bench).isEmpty(), "nothing should lie beside the grave");
    }

    @GameTest
    public void gravesGiveBackWhatMendingPerksApplyTo(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.MENDING_PERKS, true).with(Settings.SWAPPABLE_ENCHANTMENTS, true), () -> {
            if (TemperConfig.get(Settings.MENDING) == MendingMode.OFF) {
                return;
            }
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.AIR);
            ItemStack sword = bench.item(Items.NETHERITE_SWORD, Enchantments.SMITE, 6, Enchantments.MENDING, 1, Enchantments.UNBREAKING, 5,
                    Enchantments.LOOTING, 2);
            sword.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.LOOTING, 12, Enchantments.BANE_OF_ARTHROPODS, 5)));
            sword.set(TemperComponents.PINNACLE_HISTORY, new PinnacleHistory(2));
            EnchantmentSwaps.rest(sword, Enchantments.BANE_OF_ARTHROPODS, 3);
            ItemStack chestplate = usedChestplate(bench);
            bench.isTrue(MendingPerks.isEligible(sword) && MendingPerks.isEligible(chestplate), "both should have the perks");

            dieWith(bench, sword, chestplate);
            BlockPos grave = findGrave(bench);
            bench.respawn();
            bench.isTrue(bench.player.getInventory().isEmpty(), "the player should come back with nothing");
            openGrave(bench, grave);
            bench.isTrue(ItemStack.matches(bench.player.getInventory().getItem(4), sword), "the sword should be back as it was");
            bench.isTrue(ItemStack.matches(bench.player.getItemBySlot(EquipmentSlot.CHEST), chestplate), "the chestplate should be back on as it was");
            bench.equal(bench.player.getInventory().countItem(Items.NETHERITE_SWORD), 1, "swords");
            bench.isTrue(lyingAbout(bench).isEmpty(), "nothing should lie about after opening the grave");
            bench.isTrue(!helper.getLevel().getBlockState(grave).is(Blocks.MOSSY_STONE_BRICK_WALL), "the grave should be gone");

            dieWith(bench, sword, chestplate);
            grave = findGrave(bench);
            bench.respawn();
            bench.player.setShiftKeyDown(true);
            openGrave(bench, grave);
            bench.player.setShiftKeyDown(false);
            List<ItemEntity> spilled = lyingAbout(bench).stream().filter(item -> item.getItem().is(Items.NETHERITE_SWORD)).toList();
            bench.equal(spilled.size(), 1, "swords spilled from the grave");
            ItemEntity item = spilled.getFirst();
            bench.isTrue(ItemStack.matches(item.getItem(), sword), "the spilled sword should be as it was");
            bench.isTrue(MendingPerks.neverDespawns(item) && item.fireImmune(), "a spilled sword should last");
            lyingAbout(bench).forEach(ItemEntity::discard);
        }));
    }

    @GameTest
    public void gravesLeaveBoundArmorOn(GameTestHelper helper) {
        run(helper, bench -> {
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.AIR);
            ItemStack joined = join(bench, usedChestplate(bench), usedElytra(bench));
            joined.enchant(bench.enchantment(Enchantments.BINDING_CURSE), 1);
            ItemStack boots = bench.item(Items.DIAMOND_BOOTS, Enchantments.PROTECTION, 2);
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            bench.player.getInventory().clearContent();
            bench.player.setItemSlot(EquipmentSlot.FEET, boots.copy());
            bench.player.setItemSlot(EquipmentSlot.CHEST, joined.copy());
            bench.player.getInventory().setItem(4, sword.copy());
            bench.player.kill(helper.getLevel());
            BlockPos grave = findGrave(bench);
            bench.respawn();
            bench.isTrue(ItemStack.matches(bench.player.getItemBySlot(EquipmentSlot.CHEST), joined), "the bound chestplate should still be on, wings and all");
            bench.isTrue(bench.player.getItemBySlot(EquipmentSlot.FEET).isEmpty(), "the boots should be in the grave");
            openGrave(bench, grave);
            bench.isTrue(ItemStack.matches(bench.player.getItemBySlot(EquipmentSlot.FEET), boots), "the boots should be back on");
            bench.isTrue(ItemStack.matches(bench.player.getInventory().getItem(4), sword), "the sword should be back in its slot");
            bench.equal(bench.player.getInventory().countItem(Items.NETHERITE_CHESTPLATE), 1, "chestplates, on and carried");
            bench.isTrue(lyingAbout(bench).isEmpty(), "nothing should lie about");

            Bench.with(Settings.CURSED_BARGAINS, false, () -> {
                bench.player.kill(helper.getLevel());
                BlockPos second = findGrave(bench);
                bench.respawn();
                bench.isTrue(bench.player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "switched off, the chestplate should be in the grave too");
                openGrave(bench, second);
                bench.isTrue(ItemStack.matches(bench.player.getItemBySlot(EquipmentSlot.CHEST), joined), "and come back from it");
            });
        });
    }

    @GameTest
    public void flightStopsAtTheLastPoint(GameTestHelper helper) {
        run(helper, bench -> {
            for (MendingMode mode : MendingMode.values()) {
                Bench.with(Settings.MENDING, mode, () -> {
                    ItemStack joined = join(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.MENDING, 1), new ItemStack(Items.ELYTRA));
                    joined.setDamageValue(joined.getMaxDamage() - 4);
                    fly(bench, joined, 12);
                    bench.equal(joined.getMaxDamage() - joined.getDamageValue(), 1, "durability left after flying it out in mode " + mode);
                    bench.isTrue(!BrokenItems.looksBroken(joined), "with one point left it still protects, so it isn't broken");
                    joined.hurtAndBreak(3, bench.player, EquipmentSlot.CHEST);
                    bench.equal(joined.isEmpty(), !mode.keepsBroken(), "gone after a hit in mode " + mode);
                    if (mode.keepsBroken()) {
                        bench.isTrue(BrokenItems.isBroken(joined), "it should be broken");
                        fly(bench, joined, 3);
                        bench.isTrue(!bench.player.isFallFlying() || joined.getDamageValue() == joined.getMaxDamage(), "a broken one shouldn't wear");
                        ItemStack repaired = bench.pickUp(anvil(bench, joined.copy(), new ItemStack(Items.DIAMOND, 3)), 2);
                        bench.equal(repaired.getDamageValue(), 0, "damage after repairing it with three diamonds");
                        bench.isTrue(repaired.has(DataComponents.GLIDER), "the repaired item should keep its wings");
                        ItemStack back = separate(bench, joined);
                        bench.isTrue(BrokenItems.isBroken(back), "a broken one should come apart, still broken");
                        bench.isTrue(!bench.carried(Items.ELYTRA).isEmpty(), "and give its elytra back");
                    }
                });
            }
        });
    }

    @GameTest
    public void joinedChestplateTakesAnUpgrade(GameTestHelper helper) {
        run(helper, bench -> Bench.withUnbreakingLeftAlone(() -> {
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, WorkshopGameTests.maxedChestplate(bench), elytra);
            bench.isTrue(Pinnacle.isReady(joined, helper.getLevel().registryAccess()), "a joined chestplate should be ready");
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
            bench.player.setExperienceLevels(30);
            // Joining may have left the bar partly filled, which Tax Free Levels counts.
            bench.player.setExperiencePoints(0);
            ItemStack upgraded = bench.pickUp(WorkshopGameTests.smithing(bench, joined), 3);
            bench.equal(bench.level(upgraded, Enchantments.PROTECTION), 5, "Protection on the joined item");
            bench.equal(bench.player.experienceLevel, 0, "levels left");
            bench.isTrue(upgraded.has(DataComponents.GLIDER) && !Pinnacle.isPreview(upgraded), "it should keep its wings");
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.GRINDSTONE);
            ItemStack back = separate(bench, upgraded);
            bench.equal(bench.level(back, Enchantments.PROTECTION), 5, "Protection after taking it apart");
            bench.equal(back.get(TemperComponents.PINNACLE_HISTORY), new PinnacleHistory(1), "count of upgrades after taking it apart");
            bench.isTrue(!back.has(DataComponents.GLIDER) && ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra should come off whole");
        }));
    }

    @GameTest
    public void anvilRulesOfBothModsHold(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack joined = join(bench, usedChestplate(bench), usedElytra(bench));
            AnvilMenu menu = anvil(bench, joined.copy(), new ItemStack(Items.DIAMOND, 5));
            bench.equal(menu.getCost(), 0, "cost of repairing the joined item");
            ItemStack repaired = bench.pickUp(menu, 2);
            bench.equal(repaired.getDamageValue(), 0, "damage of the joined item after a diamond");
            bench.equal(menu.getSlot(1).getItem().getCount(), 4, "diamonds left");
            bench.equal(repaired.get(DataComponents.CUSTOM_DATA), joined.get(DataComponents.CUSTOM_DATA), "the stored elytra after a repair");

            menu = anvil(bench, joined.copy(), ItemStack.EMPTY);
            menu.setItemName("Skyplate");
            ItemStack named = bench.pickUp(menu, 2);
            bench.isTrue(named.getHoverName().getString().equals("Skyplate") && named.has(DataComponents.GLIDER), "a joined item can be renamed");

            menu = anvil(bench, new ItemStack(Items.NETHERITE_CHESTPLATE), joined.copy());
            bench.isTrue(menu.getSlot(2).getItem().isEmpty(), "a joined item on the right is still refused");

            ItemStack worked = new ItemStack(Items.DIAMOND_SWORD);
            worked.set(DataComponents.REPAIR_COST, 7);
            ItemStack fresh = bench.pickUp(anvil(bench, worked, new ItemStack(Items.NETHERITE_SCRAP)), 2);
            bench.equal(fresh.getOrDefault(DataComponents.REPAIR_COST, -1), 0, "repair cost after netherite scrap");

            ItemStack first = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 2);
            first.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.PROTECTION, 5)));
            ItemStack firstJoined = join(bench, first, new ItemStack(Items.ELYTRA));
            ItemStack combined = bench.pickUp(anvil(bench, firstJoined, first.copy()), 2);
            bench.equal(Bench.points(combined, Enchantments.PROTECTION), 10, "progress of a joined item combined with a chestplate");
            bench.isTrue(combined.has(DataComponents.GLIDER), "the combined item should keep its wings");
        });
    }

    @GameTest
    public void aJoinedElytraSurvivesEveryWorkplace(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack chestplate = CurseCleanserGameTests.cursed(bench, usedChestplate(bench));
            chestplate.set(DataComponents.REPAIR_COST, 7);
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, chestplate, elytra);
            joined.set(DataComponents.REPAIR_COST, 7);

            ItemStack scrapped = bench.pickUp(CurseCleanserGameTests.grindstone(bench, joined.copy(), ScrapResetGameTests.scrap(1)), 2);
            ItemStack scrappedBelow = bench.pickUp(CurseCleanserGameTests.grindstone(bench, ScrapResetGameTests.scrap(1), joined.copy()), 2);
            ItemStack scrappedInAnvil = bench.pickUp(anvil(bench, joined.copy(), ScrapResetGameTests.scrap(1)), 2);
            ItemStack expected = joined.copy();
            expected.set(DataComponents.REPAIR_COST, 0);
            for (ItemStack stack : List.of(scrapped, scrappedBelow, scrappedInAnvil)) {
                bench.isTrue(ItemStack.matches(stack, expected), "the joined item after scrap: " + stack.getComponentsPatch());
            }

            ItemStack cleansed = bench.pickUp(CurseCleanserGameTests.smithing(bench, scrapped, new ItemStack(Items.AMETHYST_SHARD)), SmithingMenu.RESULT_SLOT);
            ItemStack cleansedInGrindstone = bench.pickUp(
                    CurseCleanserGameTests.grindstone(bench, scrappedBelow, new ItemStack(Items.AMETHYST_SHARD)), 2);
            bench.isTrue(ItemStack.matches(cleansed, cleansedInGrindstone), "both workplaces should lift curses alike: " + cleansed.getComponentsPatch());
            bench.equal(bench.level(cleansed, Enchantments.BINDING_CURSE), 0, "Curse of Binding");

            AnvilMenu menu = anvil(bench, cleansed, new ItemStack(Items.DIAMOND, 2));
            bench.equal(menu.getCost(), 0, "price of the repair");
            ItemStack repaired = bench.pickUp(menu, 2);
            bench.equal(repaired.getDamageValue(), 0, "damage after the repair");
            bench.isTrue(repaired.has(DataComponents.GLIDER), "it should still have its wings");

            ItemStack back = separate(bench, repaired);
            ItemStack plain = usedChestplate(bench);
            plain.setDamageValue(0);
            bench.isTrue(!back.has(DataComponents.GLIDER) && Objects.equals(back.get(DataComponents.ENCHANTMENTS), plain.get(DataComponents.ENCHANTMENTS)),
                    "the chestplate on its own: " + back.getComponentsPatch());
            bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra should come back as it was");
        });
    }

    /** What both mods could do goes by Temper's settings. Before 1.3.2 Vanilla+ Features still does its own part. */
    @GameTest
    public void vanillaPlusStandsAside(GameTestHelper helper) {
        run(helper, bench -> {
            if (CurseCleanserGameTests.olderVanillaPlus()) {
                return;
            }
            ItemStack worked = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2);
            worked.set(DataComponents.REPAIR_COST, 7);
            Bench.with(Settings.SCRAP_ANVIL_COST, 6, () ->
                    bench.equal(anvil(bench, worked.copy(), ScrapResetGameTests.scrap(1)).getCost(), 6, "price of clearing the cost"));

            for (Item other : List.of(Items.BOOK, Items.IRON_AXE)) {
                bench.isTrue(CurseCleanserGameTests.grindstone(bench, worked.copy(), new ItemStack(other)).getSlot(2).getItem().isEmpty(),
                        "a grindstone shouldn't move enchantments onto " + other);
                bench.isTrue(CurseCleanserGameTests.grindstone(bench, new ItemStack(other), worked.copy()).getSlot(2).getItem().isEmpty(),
                        "a grindstone shouldn't move enchantments onto " + other + " above");
            }

            ItemStack combined = bench.pickUp(anvil(bench, worked.copy(), worked.copy()), 2);
            bench.equal(combined.get(DataComponents.REPAIR_COST), 15, "repair cost after combining two swords");

            ItemStack chestplate = new ItemStack(Items.NETHERITE_CHESTPLATE);
            chestplate.setDamageValue(500);
            chestplate.set(DataComponents.REPAIR_COST, 1);
            bench.equal(anvil(bench, chestplate.copy(), new ItemStack(Items.DIAMOND, 4)).getCost(), 0, "price of diamonds by Temper's rules");
            bench.isTrue(anvil(bench, chestplate.copy(), new ItemStack(Items.NETHERITE_INGOT)).getSlot(2).getItem().isEmpty(),
                    "ingots shouldn't repair netherite by Temper's rules");
            Bench.with(Settings.MATERIAL_REPAIR, false, () -> {
                bench.isTrue(anvil(bench, chestplate.copy(), new ItemStack(Items.DIAMOND, 4)).getSlot(2).getItem().isEmpty(),
                        "diamonds shouldn't repair netherite by the game's rules");
                AnvilMenu menu = anvil(bench, chestplate.copy(), new ItemStack(Items.NETHERITE_INGOT, 4));
                bench.equal(menu.getCost(), 5, "price of four ingots by the game's rules");
                bench.equal(bench.pickUp(menu, 2).get(DataComponents.REPAIR_COST), 3, "repair cost by the game's rules");
            });
        });
    }

    @GameTest
    public void upgradesThatDoSomethingNewWorkOnAJoinedElytra(GameTestHelper helper) {
        run(helper, bench -> {
            for (var enchantment : List.of(Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.FIRE_PROTECTION, Enchantments.THORNS)) {
                int maximum = bench.enchantment(enchantment).value().getMaxLevel();
                ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, enchantment, maximum + 1);
                ItemStack joined = join(bench, chestplate, usedElytra(bench));
                bench.player.setItemSlot(EquipmentSlot.CHEST, joined);
                bench.isTrue(BehaviourPinnacles.equipped(bench.player, enchantment) == joined, enchantment.identifier() + " should work on the joined item");
                fly(bench, joined, 2);
                bench.isTrue(BehaviourPinnacles.equipped(bench.player, enchantment) == joined, enchantment.identifier() + " should work in flight");
                joined.setDamageValue(joined.getMaxDamage());
                bench.isTrue(BehaviourPinnacles.equipped(bench.player, enchantment).isEmpty(), enchantment.identifier() + " shouldn't once it is broken");
            }
            bench.player.stopFallFlying();
            ItemStack joined = join(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.THORNS, 4), usedElytra(bench));
            bench.player.setItemSlot(EquipmentSlot.CHEST, joined);
            var husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(3, 1, 2));
            for (int i = 0; i < 60; i++) {
                EnchantmentHelper.doPostAttackEffects(helper.getLevel(), bench.player, helper.getLevel().damageSources().mobAttack(husk));
            }
            bench.equal(joined.getDamageValue(), 0, "wear from Thorns IV on the joined item");
        });
    }
}
