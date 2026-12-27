package com.thenathe.temper.gametest;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.durability.MendingPerks;
import com.thenathe.temper.pinnacle.Pinnacle;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.phys.Vec3;

/** Mending in the modes where it has levels, and its perks on items that don't wear any more. */
public class MendingGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);
    private static final int DESPAWN_AGE = 6000;

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static void pickUpOrb(Bench bench, int value) {
        var player = bench.player;
        player.takeXpDelay = 0;
        new ExperienceOrb(bench.helper.getLevel(), player.getX(), player.getY(), player.getZ(), value).playerTouch(player);
    }

    @GameTest
    public void eachLevelRepairsWithItsOwnShare(GameTestHelper helper) {
        run(helper, bench -> {
            for (MendingMode mode : List.of(MendingMode.PINNACLE, MendingMode.GROWS)) {
                int[] restored = mode == MendingMode.PINNACLE ? new int[] {0, 200, 200} : new int[] {0, 20, 200};
                Bench.with(Settings.MENDING, mode, () -> {
                    for (int level = 1; level <= 3; level++) {
                        ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.MENDING, level));
                        sword.setDamageValue(1000);
                        pickUpOrb(bench, 100);
                        bench.equal(1000 - sword.getDamageValue(), restored[level - 1], "restored by 100 experience at level " + level + " in mode " + mode);

                        sword.setDamageValue(sword.getMaxDamage() - 1);
                        sword.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
                        bench.isTrue(!sword.isEmpty() && BrokenItems.isBroken(sword), "it should stay when broken at level " + level + " in mode " + mode);
                        pickUpOrb(bench, 100);
                        bench.equal(sword.getMaxDamage() - sword.getDamageValue(), restored[level - 1],
                                "restored on a broken one at level " + level + " in mode " + mode);
                    }
                });
            }
        });
    }

    @GameTest
    public void anvilRepairsMakeItGrow(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.ANVIL);
        run(helper, bench -> {
            boolean grows = TemperConfig.get(Settings.MENDING) == MendingMode.GROWS;
            if (TemperConfig.get(Settings.MENDING) == MendingMode.OFF) {
                return;
            }
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.MENDING, 1);
            bench.hold(sword).hurtAndBreak(200, bench.player, EquipmentSlot.MAINHAND);
            bench.equal(Bench.points(sword, Enchantments.MENDING), 0, "progress from wear");
            sword = bench.pickUp(WorkshopGameTests.anvil(bench, sword, new ItemStack(Items.IRON_INGOT, 8)), 2);
            bench.equal(sword.getDamageValue(), 0, "damage after the repair");
            bench.equal(Bench.points(sword, Enchantments.MENDING), grows ? 200 : 0, "progress from restoring 200");

            sword.setDamageValue(160);
            sword = bench.pickUp(WorkshopGameTests.anvil(bench, sword, new ItemStack(Items.IRON_INGOT, 8)), 2);
            bench.equal(bench.level(sword, Enchantments.MENDING), 1, "level after restoring 360 of 375");
            sword.setDamageValue(40);
            sword = bench.pickUp(WorkshopGameTests.anvil(bench, sword, new ItemStack(Items.IRON_INGOT, 8)), 2);
            bench.equal(bench.level(sword, Enchantments.MENDING), grows ? 2 : 1, "level after restoring 400 of 375");
            sword.setDamageValue(sword.getMaxDamage() - 1);
            sword = bench.pickUp(WorkshopGameTests.anvil(bench, sword, new ItemStack(Items.IRON_INGOT, 8)), 2);
            bench.equal(bench.level(sword, Enchantments.MENDING), grows ? 2 : 1, "it should grow no further by itself");
        });
    }

    @GameTest
    public void anUpgradeCanRaiseItInTheModesWithLevels(GameTestHelper helper) {
        run(helper, bench -> {
            MendingMode mode = TemperConfig.get(Settings.MENDING);
            if (mode == MendingMode.OFF) {
                return;
            }
            var registries = helper.getLevel().registryAccess();
            int top = mode == MendingMode.GROWS ? 2 : 1;
            int raised = 0;
            for (int i = 0; i < 60; i++) {
                ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 5,
                        Enchantments.MENDING, top);
                bench.isTrue(Pinnacle.isReady(chestplate, registries), "a finished chestplate with Mending");
                helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
                bench.player.setExperienceLevels(100);
                ItemStack upgraded = bench.pickUp(WorkshopGameTests.smithing(bench, chestplate), 3);
                raised += bench.level(upgraded, Enchantments.MENDING) - top;
            }
            bench.equal(raised > 0, mode.hasLevels(), "some of 60 upgrades raise Mending");
            bench.isTrue(raised < 60, "but not all of them");
            bench.isTrue(Pinnacle.isReady(WorkshopGameTests.maxedChestplate(bench), registries), "a chestplate without Mending is finished too");
        });
    }

    private static ItemStack lasting(Bench bench, Item item, Object... more) {
        ItemStack stack = bench.item(item, more);
        stack.enchant(bench.enchantment(Enchantments.MENDING), 1);
        EnchantmentHelper.updateEnchantments(stack, levels ->
                levels.set(bench.enchantment(Enchantments.UNBREAKING), bench.enchantment(Enchantments.UNBREAKING).value().getMaxLevel()));
        return stack;
    }

    private static void withPerks(GameTestHelper helper, Consumer<Bench> test) {
        run(helper, bench -> {
            if (TemperConfig.get(Settings.MENDING) != MendingMode.OFF) {
                Bench.with(Settings.MENDING_PERKS, true, () -> test.accept(bench));
            }
        });
    }

    @GameTest
    public void perksNeedMendingAndUnbreakingAtItsMaximum(GameTestHelper helper) {
        withPerks(helper, bench -> {
            ItemStack sword = lasting(bench, Items.DIAMOND_SWORD);
            bench.isTrue(MendingPerks.isEligible(sword), "Mending and Unbreaking V");
            bench.isTrue(!MendingPerks.isEligible(bench.item(Items.DIAMOND_SWORD, Enchantments.MENDING, 1, Enchantments.UNBREAKING, 4)), "Unbreaking IV");
            bench.isTrue(!MendingPerks.isEligible(bench.item(Items.DIAMOND_SWORD, Enchantments.UNBREAKING, 5)), "no Mending");
            bench.isTrue(MendingPerks.isEligible(bench.item(Items.DIAMOND_SWORD, Enchantments.MENDING, 1, Enchantments.UNBREAKING, 6)), "Unbreaking VI");
            Bench.with(Settings.MENDING, MendingMode.OFF, () -> bench.isTrue(!MendingPerks.isEligible(sword), "Mending off"));
            Bench.with(Settings.MENDING_PERKS, false, () -> bench.isTrue(!MendingPerks.isEligible(sword), "perks off"));
        });
    }

    private static int experienceFrom(Bench bench, int value) {
        int before = bench.player.totalExperience;
        pickUpOrb(bench, value);
        return bench.player.totalExperience - before;
    }

    @GameTest
    public void orbsAreWorthMoreForEachItem(GameTestHelper helper) {
        withPerks(helper, bench -> {
            bench.equal(experienceFrom(bench, 100), 100, "an orb of 100 with nothing");
            bench.hold(lasting(bench, Items.DIAMOND_SWORD));
            bench.equal(experienceFrom(bench, 100), 110, "an orb of 100 with one item");
            bench.player.setItemSlot(EquipmentSlot.CHEST, lasting(bench, Items.DIAMOND_CHESTPLATE));
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, lasting(bench, Items.SHIELD));
            bench.player.getInventory().setItem(20, lasting(bench, Items.DIAMOND_PICKAXE));
            bench.equal(experienceFrom(bench, 100), 130, "an orb of 100 with three items held and worn");
            Bench.with(Settings.MENDING_PERK_EXPERIENCE_PERCENT, 50, () -> bench.equal(experienceFrom(bench, 100), 250, "with 50 percent each"));
            Bench.with(Settings.MENDING_PERK_EXPERIENCE_PERCENT, 0, () -> bench.equal(experienceFrom(bench, 100), 100, "with this perk off"));
            Bench.with(Settings.MENDING_PERKS, false, () -> bench.equal(experienceFrom(bench, 100), 100, "with all perks off"));
        });
    }

    private static LootContext kill(Bench bench, LivingEntity victim) {
        var level = bench.helper.getLevel();
        return new LootContext.Builder(new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, victim)
                .withParameter(LootContextParams.ORIGIN, victim.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(bench.player))
                .withParameter(LootContextParams.ATTACKING_ENTITY, bench.player).create(LootContextParamSets.ENTITY)).create(Optional.empty());
    }

    private static LootContext block(Bench bench, ItemStack tool) {
        return new LootContext.Builder(new LootParams.Builder(bench.helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.DIAMOND_ORE.defaultBlockState())
                .withParameter(LootContextParams.TOOL, tool).create(LootContextParamSets.BLOCK)).create(Optional.empty());
    }

    /** The level that loot counts, read from a function that adds one item for each. */
    private static int levelCounted(LootItemFunction perLevel, LootContext context) {
        return perLevel.apply(new ItemStack(Items.STICK), context).getCount() - 1;
    }

    private static void checkChance(Bench bench, Setting<Integer> percent, LootItemFunction perLevel, Supplier<LootContext> loot, int level) {
        int raised = 0;
        for (int i = 0; i < 2000; i++) {
            LootContext context = loot.get();
            int counted = levelCounted(perLevel, context);
            bench.isTrue(counted == level || counted == level + 1, "the level should count as " + level + " or one more, not " + counted);
            bench.equal(levelCounted(perLevel, context), counted, "the level for something else from the same loot");
            raised += counted - level;
        }
        Temper.LOGGER.info("{}: one level more in {} of 2000", percent.key(), raised);
        bench.isTrue(raised > 400 && raised < 600, "about 500 of 2000 should count one level more, not " + raised);
        Bench.with(percent, 100, () -> bench.equal(levelCounted(perLevel, loot.get()), level + 1, "the level with a chance of 100"));
        Bench.with(percent, 0, () -> {
            for (int i = 0; i < 50; i++) {
                bench.equal(levelCounted(perLevel, loot.get()), level, "the level with this perk off");
            }
        });
        Bench.with(values -> values.with(percent, 100).with(Settings.MENDING_PERKS, false),
                () -> bench.equal(levelCounted(perLevel, loot.get()), level, "the level with all perks off"));
    }

    @GameTest
    public void lootingAndFortuneSometimesCountOneLevelMore(GameTestHelper helper) {
        withPerks(helper, bench -> {
            var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            LootItemFunction perLooting = EnchantedCountIncreaseFunction.lootingMultiplier(enchantments, ContextFloatProviders.between(1, 1)).build();
            LootItemFunction perFortune = ApplyBonusCount.addBonusBinomialDistributionCount(bench.enchantment(Enchantments.FORTUNE), 1.0F, 0).build();
            Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
            zombie.setNoAi(true);

            bench.hold(lasting(bench, Items.DIAMOND_SWORD, Enchantments.LOOTING, 3));
            checkChance(bench, Settings.MENDING_PERK_LOOTING_PERCENT, perLooting, () -> kill(bench, zombie), 3);
            ItemStack pickaxe = lasting(bench, Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 2);
            checkChance(bench, Settings.MENDING_PERK_FORTUNE_PERCENT, perFortune, () -> block(bench, pickaxe), 2);

            Bench.with(values -> values.with(Settings.MENDING_PERK_LOOTING_PERCENT, 100).with(Settings.MENDING_PERK_FORTUNE_PERCENT, 100), () -> {
                bench.equal(levelCounted(perFortune, block(bench, lasting(bench, Items.DIAMOND_PICKAXE))), 0, "Fortune on a pickaxe without it");
                bench.equal(levelCounted(perFortune, block(bench, bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 3))), 3, "Fortune without Mending");
                bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.LOOTING, 3));
                bench.player.setItemSlot(EquipmentSlot.CHEST, lasting(bench, Items.DIAMOND_CHESTPLATE));
                bench.equal(levelCounted(perLooting, kill(bench, zombie)), 3, "Looting on a sword without Mending");
            });
            zombie.discard();
        });
    }

    private static ItemEntity drop(Bench bench, ItemStack stack) {
        Vec3 position = Vec3.atBottomCenterOf(bench.helper.absolutePos(new BlockPos(4, 1, 4)));
        ItemEntity item = new ItemEntity(bench.helper.getLevel(), position.x, position.y, position.z, stack, 0, 0, 0);
        bench.helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static void age(ItemEntity item, int ticks) {
        for (int tick = 0; tick < ticks && item.isAlive(); tick++) {
            item.tick();
        }
    }

    @GameTest
    public void suchAnItemNeverDespawns(GameTestHelper helper) {
        withPerks(helper, bench -> {
            ItemEntity item = drop(bench, lasting(bench, Items.DIAMOND_SWORD));
            ItemEntity ordinary = drop(bench, bench.item(Items.DIAMOND_SWORD, Enchantments.MENDING, 1));
            age(item, DESPAWN_AGE * 2);
            age(ordinary, DESPAWN_AGE);
            bench.isTrue(item.isAlive() && item.getAge() == 0, "it should still be there and no older, but is " + item.getAge());
            bench.isTrue(!ordinary.isAlive(), "an ordinary item should be gone");
            Bench.with(Settings.MENDING_PERK_NO_DESPAWN, false, () -> {
                age(item, DESPAWN_AGE - 1);
                bench.isTrue(item.isAlive(), "with the perk off it should get the usual time");
                age(item, 1);
                bench.isTrue(!item.isAlive(), "and then go");
            });
            ItemEntity shown = drop(bench, lasting(bench, Items.DIAMOND_SWORD));
            shown.makeFakeItem();
            age(shown, 2);
            bench.isTrue(!shown.isAlive(), "the item that /give shows should go");
        });
    }

    @GameTest
    public void suchAnItemSurvivesLavaAndNothingElse(GameTestHelper helper) {
        withPerks(helper, bench -> {
            BlockPos lava = new BlockPos(4, 1, 4);
            for (BlockPos wall : List.of(lava.north(), lava.south(), lava.east(), lava.west(), lava.below())) {
                helper.setBlock(wall, Blocks.STONE);
            }
            helper.setBlock(lava, Blocks.LAVA);
            ItemEntity item = drop(bench, lasting(bench, Items.DIAMOND_SWORD));
            ItemEntity ordinary = drop(bench, bench.item(Items.DIAMOND_SWORD, Enchantments.UNBREAKING, 5));
            age(item, 200);
            age(ordinary, 200);
            bench.isTrue(item.isAlive(), "it should survive lava");
            bench.isTrue(!ordinary.isAlive(), "an ordinary item should burn");
            Bench.with(Settings.MENDING_PERK_LAVA_PROOF, false, () -> age(item, 200));
            bench.isTrue(!item.isAlive(), "with the perk off it should burn too");
            helper.setBlock(lava, Blocks.AIR);

            var level = helper.getLevel();
            for (var source : List.of(level.damageSources().cactus(), level.damageSources().explosion(null, null))) {
                ItemEntity victim = drop(bench, lasting(bench, Items.DIAMOND_SWORD));
                victim.hurtServer(level, source, 20);
                bench.isTrue(!victim.isAlive(), source + " should destroy it");
            }
            ItemEntity falling = drop(bench, lasting(bench, Items.DIAMOND_SWORD));
            falling.setPos(falling.getX(), level.getMinY() - 100, falling.getZ());
            falling.tick();
            bench.isTrue(!falling.isAlive(), "the void should take it");
        });
    }

    @GameTest
    public void aBrokenToolOnlyStopsItsOwnAction(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack shears = bench.hold(bench.item(Items.SHEARS, Enchantments.MENDING, 1));
            shears.setDamageValue(shears.getMaxDamage());
            var sheep = helper.spawn(EntityTypes.SHEEP, new BlockPos(3, 1, 3));
            sheep.setNoAi(true);
            bench.player.interactOn(sheep, InteractionHand.MAIN_HAND, sheep.position());
            bench.isTrue(!sheep.isSheared(), "broken shears shouldn't shear");

            var villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 2));
            villager.setNoAi(true);
            var offers = new MerchantOffers();
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1),
                    new ItemStack(Items.BREAD), 8, 1, 0.2F));
            villager.setOffers(offers);
            bench.player.interactOn(villager, InteractionHand.MAIN_HAND, villager.position());
            bench.equal(villager.getTradingPlayer(), bench.player, "who the villager trades with");
            villager.setTradingPlayer(null);

            BlockPos wire = helper.absolutePos(new BlockPos(1, 1, 1));
            for (boolean broken : new boolean[] {true, false}) {
                shears.setDamageValue(broken ? shears.getMaxDamage() : 0);
                var state = Blocks.TRIPWIRE.defaultBlockState();
                helper.getLevel().setBlock(wire, state, 18);
                state.getBlock().playerWillDestroy(helper.getLevel(), wire, state, bench.player);
                bench.equal(helper.getLevel().getBlockState(wire).getValue(TripWireBlock.DISARMED), !broken,
                        "tripwire is disarmed, with broken shears: " + broken);
            }
            helper.getLevel().setBlock(wire, Blocks.AIR.defaultBlockState(), 18);

            SulfurCube cube = helper.spawn(EntityTypes.SULFUR_CUBE, new BlockPos(3, 1, 3));
            cube.setNoAi(true);
            cube.setAge(0);
            cube.equipItem(new ItemStack(Items.TNT));
            cube.tick();
            bench.isTrue(cube.canExplode(), "a sulfur cube with TNT inside should be able to explode");
            ItemStack flint = bench.hold(bench.item(Items.FLINT_AND_STEEL, Enchantments.MENDING, 1));
            for (boolean broken : new boolean[] {true, false}) {
                flint.setDamageValue(broken ? flint.getMaxDamage() : 0);
                bench.player.interactOn(cube, InteractionHand.MAIN_HAND, cube.position());
                bench.equal(cube.isPrimed(), !broken, "the sulfur cube is lit, with broken flint and steel: " + broken);
            }
        });
    }
}
