package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.deeds.MovementDeeds;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.ProgressSource;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Progress from what an enchantment is there for. */
public class DeedGameTests {
    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static void withSource(GameTestHelper helper, ProgressSource source, Consumer<Bench> test) {
        run(helper, bench -> Bench.with(Settings.PROGRESS_SOURCE, source, () -> test.accept(bench)));
    }

    private static void mine(Bench bench, Block block) {
        bench.helper.setBlock(new BlockPos(2, 2, 3), block);
        bench.mine(new BlockPos(2, 2, 3));
    }

    private static LivingEntity target(Bench bench, EntityType<? extends Mob> type) {
        Mob mob = bench.helper.spawn(type, new BlockPos(3, 1, 3));
        mob.setNoAi(true);
        return mob;
    }

    private static void strike(Bench bench, LivingEntity target, DamageSource source, float damage) {
        target.damageCooldownTime = 0;
        target.hurtServer(bench.helper.getLevel(), source, damage);
    }

    @GameTest
    public void toolsGoByWhatTheyMine(GameTestHelper helper) {
        withSource(helper, ProgressSource.DEEDS, bench -> {
            ItemStack pickaxe = bench.hold(bench.item(Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 1, Enchantments.FORTUNE, 1, Enchantments.UNBREAKING, 1));
            mine(bench, Blocks.STONE);
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 1, "Efficiency after stone");
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), 0, "Fortune after stone");
            bench.equal(Bench.points(pickaxe, Enchantments.UNBREAKING), 1, "Unbreaking after stone");
            mine(bench, Blocks.DIAMOND_ORE);
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 2, "Efficiency after ore");
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), 5, "Fortune after ore");
            mine(bench, Blocks.OAK_LOG);
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 2, "Efficiency after a log, which a pickaxe is no good at");
        });
    }

    @GameTest
    public void weaponsGoByWhatTheyKill(GameTestHelper helper) {
        withSource(helper, ProgressSource.DEEDS, bench -> {
            ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.SMITE, 1, Enchantments.LOOTING, 1, Enchantments.KNOCKBACK, 1));
            DamageSource blow = helper.getLevel().damageSources().playerAttack(bench.player);
            LivingEntity zombie = target(bench, EntityTypes.ZOMBIE);
            strike(bench, zombie, blow, 1);
            bench.equal(Bench.points(sword, Enchantments.KNOCKBACK), 1, "Knockback after a hit");
            bench.equal(Bench.points(sword, Enchantments.SMITE), 0, "Smite after a hit");
            strike(bench, zombie, blow, 1000);
            bench.equal(Bench.points(sword, Enchantments.SMITE), 5, "Smite after a zombie");
            strike(bench, target(bench, EntityTypes.COW), blow, 1000);
            bench.equal(Bench.points(sword, Enchantments.SMITE), 5, "Smite after a cow");
            bench.equal(Bench.points(sword, Enchantments.LOOTING), 8, "Looting after both");
        });
    }

    @GameTest
    public void arrowsTeachTheBow(GameTestHelper helper) {
        withSource(helper, ProgressSource.DEEDS, bench -> {
            ItemStack bow = bench.hold(bench.item(Items.BOW, Enchantments.POWER, 1, Enchantments.PUNCH, 1));
            Arrow arrow = new Arrow(helper.getLevel(), bench.player, new ItemStack(Items.ARROW), bow);
            strike(bench, target(bench, EntityTypes.COW), helper.getLevel().damageSources().arrow(arrow, bench.player), 1);
            bench.equal(Bench.points(bow, Enchantments.POWER), 2, "Power after an arrow hit");
            bow.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
            bench.equal(Bench.points(bow, Enchantments.POWER), 2, "Power after a shot into nothing");
        });
    }

    @GameTest
    public void armorGoesByTheHarm(GameTestHelper helper) {
        withSource(helper, ProgressSource.DEEDS, bench -> {
            ItemStack boots = bench.item(Items.DIAMOND_BOOTS, Enchantments.FEATHER_FALLING, 1, Enchantments.PROTECTION, 1, Enchantments.SOUL_SPEED, 1);
            bench.player.setItemSlot(EquipmentSlot.FEET, boots);
            strike(bench, bench.player, helper.getLevel().damageSources().fall(), 8);
            bench.equal(Bench.points(boots, Enchantments.FEATHER_FALLING), 6, "Feather Falling after a fall");
            bench.equal(Bench.points(boots, Enchantments.PROTECTION), 2, "Protection after a fall");
            bench.equal(Bench.points(boots, Enchantments.SOUL_SPEED), 0, "Soul Speed after a fall");

            helper.setBlock(new BlockPos(2, 0, 2), Blocks.SOUL_SOIL);
            helper.setBlock(new BlockPos(3, 0, 2), Blocks.SOUL_SOIL);
            MovementDeeds.look(bench.player);
            bench.player.setPos(bench.player.position().add(1, 0, 0));
            bench.player.setOnGround(true);
            MovementDeeds.look(bench.player);
            MovementDeeds.look(bench.player);
            bench.equal(Bench.points(boots, Enchantments.SOUL_SPEED), 1, "Soul Speed after a step and a rest");
        });
    }

    @GameTest
    public void bothAddsDeedsToWear(GameTestHelper helper) {
        withSource(helper, ProgressSource.BOTH, bench -> {
            ItemStack pickaxe = bench.hold(bench.item(Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 1, Enchantments.FORTUNE, 1));
            mine(bench, Blocks.DIAMOND_ORE);
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 2, "Efficiency: the block and the wear");
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), 6, "Fortune: the ore and the wear");
        });
    }

    @GameTest
    public void goldNeedsHalfThePoints(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.item(Items.GOLDEN_SWORD, Enchantments.SHARPNESS, 1);
            var sharpness = bench.enchantment(Enchantments.SHARPNESS);
            int fast = ItemProgress.pointsNeeded(sword, sharpness, 2);
            Bench.with(Settings.GOLD_LEVELS_FASTER, false, () -> bench.equal(fast, Math.ceilDiv(ItemProgress.pointsNeeded(sword, sharpness, 2), 2), "points for gold"));
        });
    }

    /** Shields don't need this setting to learn from what they block, and wear never counts twice. */
    @GameTest
    public void ownEnchantmentsLearnWhateverTheSource(GameTestHelper helper) {
        run(helper, bench -> {
            for (ProgressSource source : ProgressSource.values()) {
                Bench.with(Settings.PROGRESS_SOURCE, source, () -> {
                    LivingEntity husk = target(bench, EntityTypes.HUSK);
                    husk.snapTo(bench.player.getX(), bench.player.getY(), bench.player.getZ() + 1, 180, 0);
                    ItemStack shield = FightingEnchantmentGameTests.block(bench, CustomEnchantments.BRACE.key(), 1);
                    ((Mob) husk).doHurtTarget(helper.getLevel(), bench.player);
                    bench.equal(Bench.points(shield, CustomEnchantments.BRACE.key()), 1, "Brace after a block going by " + source);
                    bench.player.stopUsingItem();

                    ItemStack axe = bench.hold(bench.item(Items.IRON_AXE, CustomEnchantments.CLEAVING.key(), 1));
                    husk.setHealth(1);
                    strike(bench, husk, helper.getLevel().damageSources().playerAttack(bench.player), 100);
                    axe.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
                    int expected = switch (source) {
                        case WEAR -> 1;
                        case DEEDS -> 4;
                        case BOTH -> 5;
                    };
                    bench.equal(Bench.points(axe, CustomEnchantments.CLEAVING.key()), expected, "Cleaving after a kill going by " + source);
                });
            }
        });
    }

    @GameTest
    public void animalArmorGoesByTheHarmToo(GameTestHelper helper) {
        withSource(helper, ProgressSource.DEEDS, bench -> {
            Mob horse = helper.spawnWithNoFreeWill(EntityTypes.HORSE, new BlockPos(3, 1, 3));
            ItemStack armor = bench.item(Items.IRON_HORSE_ARMOR, Enchantments.PROTECTION, 1, Enchantments.FIRE_PROTECTION, 1);
            horse.setItemSlot(EquipmentSlot.BODY, armor);
            strike(bench, horse, helper.getLevel().damageSources().generic(), 4);
            bench.isTrue(Bench.points(armor, Enchantments.PROTECTION) > 0, "Protection should learn from a hit");
            bench.equal(Bench.points(armor, Enchantments.FIRE_PROTECTION), 0, "Fire Protection after a hit without fire");
        });
    }

    @GameTest
    public void spikesTeachNoThorns(GameTestHelper helper) {
        withSource(helper, ProgressSource.DEEDS, bench -> {
            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.THORNS, 1);
            bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate);
            LivingEntity husk = target(bench, EntityTypes.HUSK);
            husk.snapTo(bench.player.getX(), bench.player.getY(), bench.player.getZ() + 1, 180, 0);
            FightingEnchantmentGameTests.block(bench, CustomEnchantments.SPIKES.key(), 3);
            ((Mob) husk).doHurtTarget(helper.getLevel(), bench.player);
            bench.isTrue(husk.getHealth() < husk.getMaxHealth(), "Spikes should hurt the husk");
            bench.equal(Bench.points(chestplate, Enchantments.THORNS), 0, "Thorns after Spikes");
            strike(bench, husk, helper.getLevel().damageSources().thorns(bench.player), 1);
            bench.equal(Bench.points(chestplate, Enchantments.THORNS), 4, "Thorns after its own harm");
        });
    }
}
