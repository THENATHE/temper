package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** Bows and crossbows with Infinity, shot by a player without a single arrow. */
public class InfinityArrowGameTests {
    private static final int SLOT = 9;

    /** Puts the weapon in an otherwise empty inventory and uses it as a player does, for as long as it takes. */
    private static List<Projectile> shoot(Bench bench, ItemStack weapon, ItemStack ammunition) {
        bench.player.getInventory().clearContent();
        bench.hold(weapon);
        bench.player.getInventory().setItem(SLOT, ammunition);
        return use(bench, weapon);
    }

    private static List<Projectile> use(Bench bench, ItemStack weapon) {
        var level = bench.helper.getLevel();
        weapon.use(level, bench.player, InteractionHand.MAIN_HAND);
        if (bench.player.isUsingItem()) {
            int remaining = weapon.getUseDuration(bench.player) - 40;
            weapon.onUseTick(level, bench.player, remaining);
            bench.player.stopUsingItem();
            weapon.releaseUsing(level, bench.player, remaining);
            if (CrossbowItem.isCharged(weapon)) {
                weapon.use(level, bench.player, InteractionHand.MAIN_HAND);
            }
        }
        List<Projectile> shot = level.getEntitiesOfClass(Projectile.class, new AABB(bench.player.blockPosition()).inflate(4),
                projectile -> projectile.getOwner() == bench.player);
        shot.forEach(Projectile::discard);
        return shot;
    }

    private static void plain(Bench bench, List<Projectile> shot, int expected, String what) {
        bench.equal(shot.size(), expected, "arrows from " + what);
        for (Projectile projectile : shot) {
            bench.isTrue(projectile instanceof Arrow arrow && arrow.pickup == AbstractArrow.Pickup.CREATIVE_ONLY,
                    "a plain arrow that nobody can pick up should come from " + what);
        }
    }

    @GameTest
    public void infinityShootsWithoutArrows(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (GameType mode : List.of(GameType.SURVIVAL, GameType.ADVENTURE)) {
                bench.player.setGameMode(mode);
                for (Item weapon : List.of(Items.BOW, Items.CROSSBOW)) {
                    ItemStack one = bench.item(weapon, Enchantments.INFINITY, 1);
                    plain(bench, shoot(bench, one, ItemStack.EMPTY), 1, weapon + " in " + mode);
                    bench.equal(one.getDamageValue(), 1, "wear of " + weapon);
                    plain(bench, use(bench, one), 1, weapon + ", again");
                    plain(bench, shoot(bench, bench.item(weapon, Enchantments.INFINITY, 1, Enchantments.MULTISHOT, 1), ItemStack.EMPTY), 3,
                            weapon + " with Multishot");
                    plain(bench, shoot(bench, bench.item(weapon, Enchantments.INFINITY, 2), ItemStack.EMPTY), 1, weapon + " with Infinity II");
                    bench.isTrue(bench.carried(Items.ARROW).isEmpty(), "no arrow should turn up in the inventory");
                }
            }
        }
        helper.succeed();
    }

    @GameTest
    public void onlyAWorkingInfinityDoes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item weapon : List.of(Items.BOW, Items.CROSSBOW)) {
                plain(bench, shoot(bench, new ItemStack(weapon), ItemStack.EMPTY), 0, weapon + " without Infinity");
                ItemStack resting = bench.item(weapon, Enchantments.POWER, 1);
                EnchantmentSwaps.rest(resting, Enchantments.INFINITY, 1);
                plain(bench, shoot(bench, resting, ItemStack.EMPTY), 0, weapon + " with Infinity at rest");
                Bench.with(Settings.INFINITY_NEEDS_NO_ARROW, false, () -> {
                    ItemStack infinity = bench.item(weapon, Enchantments.INFINITY, 1);
                    plain(bench, shoot(bench, infinity, ItemStack.EMPTY), 0, weapon + " with the setting off");
                    plain(bench, shoot(bench, infinity, new ItemStack(Items.ARROW)), 1, weapon + " with the setting off and an arrow");
                });
            }
        }
        helper.succeed();
    }

    @GameTest
    public void whatIsCarriedComesFirst(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item weapon : List.of(Items.BOW, Items.CROSSBOW)) {
                plain(bench, shoot(bench, bench.item(weapon, Enchantments.INFINITY, 1), new ItemStack(Items.ARROW, 2)), 1, weapon + " with arrows");
                bench.equal(bench.carried(Items.ARROW).getCount(), 2, "arrows left");

                ItemStack infinity = bench.item(weapon, Enchantments.INFINITY, 1);
                List<Projectile> shot = shoot(bench, infinity, new ItemStack(Items.SPECTRAL_ARROW));
                bench.isTrue(shot.size() == 1 && shot.getFirst() instanceof AbstractArrow arrow && !(arrow instanceof Arrow)
                        && arrow.pickup == AbstractArrow.Pickup.ALLOWED, "the spectral arrow should be shot from " + weapon);
                bench.isTrue(bench.carried(Items.SPECTRAL_ARROW).isEmpty(), "and be used up");
                plain(bench, use(bench, infinity), 1, weapon + " after its last spectral arrow");
            }
            bench.player.getInventory().clearContent();
            ItemStack crossbow = bench.hold(bench.item(Items.CROSSBOW, Enchantments.INFINITY, 1));
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.FIREWORK_ROCKET, 2));
            List<Projectile> shot = use(bench, crossbow);
            bench.isTrue(shot.size() == 1 && shot.getFirst() instanceof FireworkRocketEntity, "a rocket in the off hand should be shot");
            bench.equal(bench.player.getOffhandItem().getCount(), 1, "rockets left");
        }
        helper.succeed();
    }

    @GameTest
    public void suchShotsCountForProgress(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack without = bench.item(Items.BOW, Enchantments.INFINITY, 1, Enchantments.UNBREAKING, 1);
            shoot(bench, without, ItemStack.EMPTY);
            ItemStack with = bench.item(Items.BOW, Enchantments.INFINITY, 1, Enchantments.UNBREAKING, 1);
            shoot(bench, with, new ItemStack(Items.ARROW));
            bench.isTrue(Bench.points(without, Enchantments.UNBREAKING) > 0, "a shot without arrows should count");
            bench.equal(Bench.points(without, Enchantments.UNBREAKING), Bench.points(with, Enchantments.UNBREAKING), "progress for Unbreaking");
        }
        helper.succeed();
    }
}
