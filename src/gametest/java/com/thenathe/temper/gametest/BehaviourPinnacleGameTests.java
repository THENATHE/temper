package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Upgrades that give an enchantment a new behaviour instead of a stronger effect. */
public class BehaviourPinnacleGameTests {
    private static final int DRAWN = 72000 - 20;

    @SuppressWarnings("unchecked")
    private static final Setting<Boolean> INFINITY = (Setting<Boolean>) Settings.byKey("pinnacle.infinity");

    private static ItemStack bow(Bench bench, int infinity) {
        return bench.item(Items.BOW, Enchantments.POWER, 5, Enchantments.INFINITY, infinity, Enchantments.FLAME, 1,
                Enchantments.UNBREAKING, 5);
    }

    /** Shoots one of two arrows and says how many are left. */
    private static int arrowsLeft(Bench bench, ItemStack bow, Item arrow) {
        bench.player.getInventory().clearContent();
        bench.hold(bow);
        ItemStack arrows = new ItemStack(arrow, 2);
        bench.player.getInventory().setItem(9, arrows);
        bow.releaseUsing(bench.helper.getLevel(), bench.player, DRAWN);
        var shot = bench.helper.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(bench.player.blockPosition()).inflate(4));
        bench.equal(shot.size(), 1, "arrows in the air");
        shot.forEach(AbstractArrow::discard);
        return arrows.getCount();
    }

    @GameTest
    public void infinityTwoKeepsEveryArrow(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(arrowsLeft(bench, bow(bench, 1), Items.ARROW), 2, "arrows with Infinity I");
            bench.equal(arrowsLeft(bench, bow(bench, 1), Items.TIPPED_ARROW), 1, "tipped arrows with Infinity I");
            for (Item arrow : List.of(Items.ARROW, Items.TIPPED_ARROW, Items.SPECTRAL_ARROW)) {
                bench.equal(arrowsLeft(bench, bow(bench, 2), arrow), 2, arrow + " with Infinity II");
            }
            Bench.with(INFINITY, false,
                    () -> bench.equal(arrowsLeft(bench, bow(bench, 2), Items.TIPPED_ARROW), 1, "tipped arrows with Infinity II, switched off"));
        }
        helper.succeed();
    }

    private static boolean isEverPicked(Bench bench) {
        for (int i = 0; i < 60; i++) {
            bench.player.setExperienceLevels(100);
            ItemStack upgraded = bench.pickUp(WorkshopGameTests.smithing(bench, bow(bench, 1)), SmithingMenu.RESULT_SLOT);
            bench.isTrue(Pinnacle.isPinnacle(upgraded), "the bow should be upgraded");
            if (bench.level(upgraded, Enchantments.INFINITY) == 2) {
                return true;
            }
        }
        return false;
    }

    @GameTest
    public void aSingleLevelCanBePickedOnlyForItsBehaviour(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            bench.isTrue(isEverPicked(bench), "an upgrade should pick Infinity now and then");
            Bench.with(INFINITY, false, () -> {
                bench.isTrue(!isEverPicked(bench), "switched off, an upgrade should never pick Infinity");
                ItemStack kept = bench.hold(bow(bench, 2));
                bench.isTrue(!Pinnacle.isPinnacle(kept), "switched off, Infinity II shouldn't count as raised");
                bench.command("temper pinnacle @s minecraft:power");
                bench.equal(bench.level(kept, Enchantments.INFINITY), 2, "level the bow keeps");
            });
            ItemStack bow = bench.hold(bow(bench, 1));
            bench.command("temper pinnacle @s minecraft:infinity");
            bench.equal(bench.level(bow, Enchantments.INFINITY), 2, "Infinity after the command");
        }
        helper.succeed();
    }

    @GameTest
    public void theEffectStaysAtTheMaximum(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var infinity = bench.enchantment(Enchantments.INFINITY);
            ItemStack bow = bow(bench, 2);
            bench.isTrue(BehaviourPinnacles.has(bow, Enchantments.INFINITY), "Infinity II should have its behaviour");
            bench.equal(EnchantmentHelper.getItemEnchantmentLevel(infinity, bow), 1, "level the game goes by");
            bench.isTrue(!BehaviourPinnacles.has(bow(bench, 1), Enchantments.INFINITY), "Infinity I shouldn't");
            Bench.with(INFINITY, false, () -> {
                bench.isTrue(!BehaviourPinnacles.has(bow, Enchantments.INFINITY), "nor Infinity II while it is switched off");
                bench.equal(EnchantmentHelper.getItemEnchantmentLevel(infinity, bow), 2, "level the game goes by then");
            });
            bow.setDamageValue(bow.getMaxDamage());
            bench.isTrue(!BehaviourPinnacles.has(bow, Enchantments.INFINITY), "nor a broken bow");
        }
        helper.succeed();
    }

    /** Thorns and Fire Aspect are on that list from the start, and have behaviours worth picking. */
    @GameTest
    public void oneOnTheListOfExclusionsIsNotNeededButCanBePicked(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PINNACLE_EXCLUDED, List.of(Enchantments.INFINITY.identifier(), Enchantments.FLAME.identifier(),
                    Enchantments.PUNCH.identifier(), Enchantments.MENDING.identifier()), () -> {
                        ItemStack without = bench.item(Items.BOW, Enchantments.POWER, 5, Enchantments.UNBREAKING, 5);
                        bench.isTrue(Pinnacle.isReady(without, helper.getLevel().registryAccess()), "a bow without Infinity should be ready");
                        bench.isTrue(isEverPicked(bench), "an upgrade should still pick Infinity");
                    });
        }
        helper.succeed();
    }
}
