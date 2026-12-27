package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.Leveling;
import com.thenathe.temper.leveling.ProgressSource;
import com.thenathe.temper.leveling.UseProgress;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;

/** Progress from use, and what happens as an item wears out. */
public class LevelingGameTests {
    @GameTest
    public void miningBringsThePickaxeOn(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PROGRESS_SOURCE, ProgressSource.WEAR, () -> {
                ItemStack pickaxe = bench.item(Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 1, Enchantments.UNBREAKING, 4);
                bench.player.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
                BlockPos stone = new BlockPos(2, 2, 3);
                for (int i = 0; i < 5; i++) {
                    helper.setBlock(stone, Blocks.STONE);
                    bench.player.gameMode.destroyBlock(helper.absolutePos(stone));
                }
                bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 5, "progress of Efficiency after five blocks");
                bench.equal(Bench.points(pickaxe, Enchantments.UNBREAKING), 5, "progress of Unbreaking after five blocks");

                int needed = ItemProgress.pointsNeeded(pickaxe, bench.enchantment(Enchantments.EFFICIENCY), 2);
                for (int i = 5; i < needed; i++) {
                    pickaxe.setDamageValue(0);
                    pickaxe.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
                }
                bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 2, "level of Efficiency once it has enough");
                bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 0, "progress left over");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void armorGainsFromHitsAndKills(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PROGRESS_SOURCE, ProgressSource.WEAR, () -> {
                ItemStack chestplate = bench.item(Items.IRON_CHESTPLATE, Enchantments.PROTECTION, 1);
                ItemStack boots = bench.item(Items.IRON_BOOTS, Enchantments.FEATHER_FALLING, 1);
                bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate);
                bench.player.setItemSlot(EquipmentSlot.FEET, boots);
                Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
                zombie.setNoAi(true);
                bench.player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(zombie), 8.0F);
                int fromHit = Bench.points(chestplate, Enchantments.PROTECTION);
                bench.equal(chestplate.getDamageValue(), 2, "wear on the chestplate");
                bench.equal(fromHit, 2, "progress of the chestplate after a hit");
                bench.equal(Bench.points(boots, Enchantments.FEATHER_FALLING), 2, "progress of the boots after a hit");

                zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(bench.player), 1000.0F);
                bench.equal(Bench.points(chestplate, Enchantments.PROTECTION), fromHit + 1, "progress of the chestplate after a kill");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void levelsTakeHalfAsMuchAgain(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var efficiency = bench.enchantment(Enchantments.EFFICIENCY);
            ItemStack pickaxe = bench.item(Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 1);
            int before = Leveling.pointsNeeded(Leveling.itemFactor(pickaxe.getMaxDamage()), efficiency.value().getMaxCost(2));
            int usual = Math.ceilDiv(before * 3, 2);
            bench.equal(ItemProgress.pointsNeeded(pickaxe, efficiency, 2), usual, "points for Efficiency II");
            Bench.with(Settings.LEVELING_COST_PERCENT, 200, () -> bench.equal(ItemProgress.pointsNeeded(pickaxe, efficiency, 2), before * 3, "points at 200%"));
            Bench.with(Settings.LEVELING_COST_PERCENT, 50,
                    () -> bench.equal(ItemProgress.pointsNeeded(pickaxe, efficiency, 2), Math.ceilDiv(before * 3, 4), "points at 50%"));

            // As many as version 0.4.1 asked for, less the one that comes from the next use.
            pickaxe.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.EFFICIENCY, before - 1)));
            pickaxe.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
            bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 1, "level with what used to be enough");
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), before, "points it had earned, and one more");

            ItemStack cheaper = pickaxe.copy();
            Bench.with(Settings.LEVELING_COST_PERCENT, 50, () -> cheaper.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND));
            bench.equal(bench.level(cheaper, Enchantments.EFFICIENCY), 2, "level at 50%, for which it had enough");
            bench.equal(Bench.points(cheaper, Enchantments.EFFICIENCY), before + 1 - Math.ceilDiv(before * 3, 4), "points left over at 50%");

            for (int points = before; points < usual; points++) {
                bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 1, "level with " + points + " of " + usual);
                pickaxe.setDamageValue(0);
                pickaxe.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
            }
            bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 2, "level once it has them all");
        }
        helper.succeed();
    }

    private static ItemStack wornOut(Bench bench) {
        ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 1, Enchantments.MENDING, 1);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        bench.player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        sword.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
        return sword;
    }

    @GameTest
    public void mendingKeepsTheItemButItDoesNothing(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            if (!TemperConfig.get(Settings.MENDING).keepsBroken()) {
                helper.succeed();
                return;
            }
            ItemStack sword = wornOut(bench);
            bench.isTrue(!sword.isEmpty() && BrokenItems.isBroken(sword), "the sword should stay, broken");
            bench.isTrue(sword.getHoverName().getString().equals("Iron Sword"), "the real name should be untouched");
            bench.isTrue(sword.getStyledHoverName().getString().startsWith("Broken"), "the shown name should say it is broken");
            bench.player.doTick();
            bench.equal(bench.player.getAttributeValue(Attributes.ATTACK_DAMAGE), 1.0, "attack damage with a broken sword");
            int points = Bench.points(sword, Enchantments.SHARPNESS);
            sword.hurtAndBreak(5, bench.player, EquipmentSlot.MAINHAND);
            bench.equal(Bench.points(sword, Enchantments.SHARPNESS), points, "progress from hitting with a broken sword");
            bench.equal(sword.getDamageValue(), sword.getMaxDamage(), "damage of the broken sword");

            sword.setDamageValue(0);
            bench.player.doTick();
            bench.isTrue(bench.player.getAttributeValue(Attributes.ATTACK_DAMAGE) > 5, "a repaired sword should cut again");
        }
        helper.succeed();
    }

    @GameTest
    public void brokenItemsSurviveStorage(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 1, Enchantments.MENDING, 1);
            sword.setDamageValue(sword.getMaxDamage());

            ItemStack fromBox = ItemContainerContents.fromItems(List.of(sword.copy())).nonEmptyItemCopyStream().findFirst().orElse(ItemStack.EMPTY);
            bench.isTrue(ItemStack.matches(sword, fromBox), "a broken sword should come out of a shulker box");
            bench.isTrue(ItemStack.matches(sword, ItemStackTemplate.fromStack(sword).create()), "a broken sword should come out of a bundle");

            var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, sword).getOrThrow()).getOrThrow();
            bench.isTrue(ItemStack.matches(sword, loaded), "a broken sword should be saved and loaded");
        }
        helper.succeed();
    }

    @GameTest
    public void mendingAsInVanillaOrOffLetsTheItemBreak(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.MENDING, MendingMode.VANILLA, () -> bench.isTrue(wornOut(bench).isEmpty(), "vanilla: the sword should be gone"));
            Bench.with(Settings.MENDING, MendingMode.OFF, () -> {
                bench.isTrue(wornOut(bench).isEmpty(), "off: the sword should be gone");
                ItemStack bow = new ItemStack(Items.BOW);
                bow.enchant(bench.enchantment(Enchantments.MENDING), 1);
                bench.equal(bench.level(bow, Enchantments.MENDING), 0, "Mending put on while it is off");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void mendingAtTheFirstLevelOnlyDrawsExperienceInVanillaMode(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (MendingMode mode : MendingMode.values()) {
                Bench.with(Settings.MENDING, mode, () -> {
                    ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.MENDING, 1);
                    sword.setDamageValue(100);
                    bench.player.setItemSlot(EquipmentSlot.MAINHAND, sword);
                    ExperienceOrb orb = new ExperienceOrb(helper.getLevel(), bench.player.getX(), bench.player.getY(), bench.player.getZ(), 10);
                    bench.player.takeXpDelay = 0;
                    orb.playerTouch(bench.player);
                    bench.equal(sword.getDamageValue(), mode == MendingMode.VANILLA ? 80 : 100, "damage after 10 experience in mode " + mode);
                });
            }
        }
        helper.succeed();
    }

    @GameTest
    public void unbreakingFiveNeverWears(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack axe = bench.item(Items.DIAMOND_AXE, Enchantments.UNBREAKING, 5);
            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.UNBREAKING, 5);
            ItemStack lesser = bench.item(Items.DIAMOND_AXE, Enchantments.UNBREAKING, 3);
            for (int i = 0; i < 400; i++) {
                axe.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
                chestplate.hurtAndBreak(1, bench.player, EquipmentSlot.CHEST);
                lesser.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
            }
            boolean neverWears = TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS);
            bench.equal(axe.getDamageValue() == 0, neverWears, "an axe with Unbreaking V is unworn");
            bench.equal(chestplate.getDamageValue() == 0, neverWears, "armour with Unbreaking V is unworn");
            bench.isTrue(lesser.getDamageValue() > 130 && lesser.getDamageValue() < 270,
                    "Unbreaking III should take about half of 400, took " + lesser.getDamageValue());
        }
        helper.succeed();
    }

    @GameTest
    public void mobsLevelTheirGearToo(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            LivingEntity zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
            ItemStack helmet = bench.item(Items.IRON_HELMET, Enchantments.PROTECTION, 1);
            zombie.setItemSlot(EquipmentSlot.HEAD, helmet);
            helmet.hurtAndBreak(3, zombie, EquipmentSlot.HEAD);
            bench.equal(Bench.points(helmet, Enchantments.PROTECTION), 3, "progress of a zombie's helmet");
        }
        helper.succeed();
    }

    /** What a creature leaves of the sword it holds when the player kills it. */
    private static ItemStack fromCreature(Bench bench, ItemStack held, float dropChance) {
        var level = bench.helper.getLevel();
        Zombie zombie = bench.helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
        zombie.setNoAi(true);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
        zombie.setDropChance(EquipmentSlot.MAINHAND, dropChance);
        zombie.hurtServer(level, level.damageSources().playerAttack(bench.player), 1000.0F);
        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, zombie.getBoundingBox().inflate(2));
        zombie.discard();
        dropped.forEach(ItemEntity::discard);
        return dropped.stream().map(ItemEntity::getItem).filter(stack -> stack.is(held.getItem())).findFirst().orElse(ItemStack.EMPTY);
    }

    @GameTest
    public void creaturesGiveBrokenItemsBackWhateverMendingDoes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            float pickedUp = 2.0F;
            for (MendingMode mode : MendingMode.values()) {
                Bench.with(Settings.MENDING, mode, () -> {
                    ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.MENDING, 1);
                    sword.setDamageValue(sword.getMaxDamage());
                    bench.isTrue(ItemStack.matches(sword, fromCreature(bench, sword, pickedUp)), "a broken sword should drop in mode " + mode);
                });
            }
            ItemStack stripped = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 1);
            stripped.setDamageValue(stripped.getMaxDamage());
            bench.isTrue(ItemStack.matches(stripped, fromCreature(bench, stripped, pickedUp)), "a broken sword whose Mending was moved to a book should drop");
        }
        helper.succeed();
    }

    @GameTest
    public void creaturesOwnGearNeverDropsWornOut(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            int dropped = 0;
            for (int i = 0; i < 100; i++) {
                ItemStack sword = fromCreature(bench, new ItemStack(Items.GOLDEN_SWORD), 1.0F);
                bench.isTrue(!sword.isBroken(), "a sword without Mending dropped worn out");
                dropped += sword.getCount();
            }
            bench.isTrue(dropped > 0 && dropped < 100, "some of 100 swords should drop and some be lost, not " + dropped);
        }
        helper.succeed();
    }

    @GameTest
    public void brokenAxesDontScrapeCopperGolems(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            CopperGolem golem = helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 3));
            golem.setNoAi(true);
            golem.setWeatherState(WeatheringCopper.WeatherState.EXPOSED);
            ItemStack axe = bench.item(Items.IRON_AXE, Enchantments.MENDING, 1);
            axe.setDamageValue(axe.getMaxDamage());
            bench.player.setItemSlot(EquipmentSlot.MAINHAND, axe);
            bench.player.interactOn(golem, InteractionHand.MAIN_HAND, golem.position());
            bench.equal(golem.getWeatherState(), WeatheringCopper.WeatherState.EXPOSED, "the golem after a broken axe");
            axe.setDamageValue(0);
            bench.player.interactOn(golem, InteractionHand.MAIN_HAND, golem.position());
            bench.equal(golem.getWeatherState(), WeatheringCopper.WeatherState.UNAFFECTED, "the golem after a working axe");
        }
        helper.succeed();
    }
}
