package com.thenathe.temper.gametest;

import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.compat.AttachedElytra;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Streamline and Cushion, on elytra and on chestplates that Vanilla+ Features joined one to. */
public class ElytraEnchantmentGameTests {
    private static final CustomEnchantment STREAMLINE = CustomEnchantments.STREAMLINE;
    private static final CustomEnchantment CUSHION = CustomEnchantments.CUSHION;

    /** One tick of level flight southwards from the middle of the test, starting at this speed. */
    private static void glideOneTick(Bench bench, ItemStack wings, double speed) {
        bench.player.setItemSlot(EquipmentSlot.CHEST, wings);
        Vec3 start = Vec3.atBottomCenterOf(bench.helper.absolutePos(new BlockPos(2, 3, 2)));
        bench.player.snapTo(start.x, start.y, start.z, 0, 0);
        bench.player.setOnGround(false);
        bench.player.startFallFlying();
        bench.player.setDeltaMovement(0, 0, speed);
        bench.player.travel(Vec3.ZERO);
    }

    private static double speedAfterATick(Bench bench, ItemStack wings) {
        glideOneTick(bench, wings, 1);
        return bench.player.getDeltaMovement().z;
    }

    private static float hurtByWall(Bench bench, ItemStack wings) {
        for (int y = 2; y <= 6; y++) {
            bench.helper.setBlock(new BlockPos(2, y, 4), Blocks.STONE);
        }
        bench.player.setHealth(bench.player.getMaxHealth());
        bench.player.damageCooldownTime = 0;
        glideOneTick(bench, wings, 1.8);
        for (int y = 2; y <= 6; y++) {
            bench.helper.setBlock(new BlockPos(2, y, 4), Blocks.AIR);
        }
        return bench.player.getMaxHealth() - bench.player.getHealth();
    }

    private static void expectBoth(Bench bench, ItemStack wings, int level, String what) {
        double plainSpeed = speedAfterATick(bench, new ItemStack(Items.ELYTRA));
        double ratio = speedAfterATick(bench, wings.copy()) / plainSpeed;
        double expected = (1 - 0.01 * (1 - 0.08 * level)) / 0.99;
        bench.isTrue(Math.abs(ratio - expected) < 1.0E-5, what + ": speed kept is " + ratio + " of an elytra's, expected " + expected);

        float plainDamage = hurtByWall(bench, new ItemStack(Items.ELYTRA));
        bench.isTrue(plainDamage > 2, "the wall should hurt, but did " + plainDamage);
        float share = hurtByWall(bench, wings.copy()) / plainDamage;
        bench.isTrue(Math.abs(share - (1 - 0.2F * level)) < 0.02, what + ": hurt by " + share + " of what the wall does");
    }

    @GameTest
    public void elytraGlideFurtherAndCrashSofter(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (int level = 1; level <= 3; level++) {
                expectBoth(bench, bench.item(Items.ELYTRA, STREAMLINE.key(), level, CUSHION.key(), level), level, "level " + level);
            }
            Bench.with(values -> values.with(STREAMLINE.setting(), false).with(CUSHION.setting(), false), () ->
                    expectBoth(bench, bench.item(Items.ELYTRA, STREAMLINE.key(), 3, CUSHION.key(), 3), 0, "switched off"));
        }
        helper.succeed();
    }

    @GameTest
    public void elytraLearnFromFlightAndCrashes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack elytra = bench.item(Items.ELYTRA, STREAMLINE.key(), 1, CUSHION.key(), 1);
            VanillaPlusGameTests.fly(bench, elytra, 30);
            int points = Bench.points(elytra, STREAMLINE.key());
            bench.isTrue(points >= 28 && points <= 31, "30 seconds of flight should earn about 30 points, earned " + points);
            int before = Bench.points(elytra, CUSHION.key());
            hurtByWall(bench, elytra);
            bench.isTrue(Bench.points(elytra, CUSHION.key()) > before + 2, "a crash should teach Cushion");
        }
        helper.succeed();
    }

    /** Any chestplate with wings will do for this, whoever made it. */
    @GameTest
    public void aWingedChestplateTakesThem(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
            ItemStack winged = chestplate.copy();
            winged.set(DataComponents.GLIDER, Unit.INSTANCE);
            for (CustomEnchantment custom : List.of(STREAMLINE, CUSHION)) {
                var enchantment = bench.enchantment(custom.key());
                bench.isTrue(!WiderEnchantments.accepts(chestplate, enchantment), "a chestplate without wings has no use for it");
                bench.isTrue(WiderEnchantments.accepts(winged, enchantment), "one with wings should take " + custom.key().identifier());
            }
            bench.isTrue(!WiderEnchantments.accepts(winged, bench.enchantment(Enchantments.SHARPNESS)), "but nothing that isn't for wings");
        }
        helper.succeed();
    }

    @GameTest
    public void joinedWingsWorkWhicheverHasThem(GameTestHelper helper) {
        VanillaPlusGameTests.run(helper, bench -> {
            // Not Protection, which would soften the wall as well.
            ItemStack plainChestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.FIRE_PROTECTION, 2);
            ItemStack elytra = bench.item(Items.ELYTRA, STREAMLINE.key(), 2, CUSHION.key(), 2);

            ItemStack fromElytra = VanillaPlusGameTests.join(bench, plainChestplate, elytra);
            expectBoth(bench, fromElytra, 2, "on the elytra inside");

            ItemStack onChestplate = VanillaPlusGameTests.join(bench, plainChestplate, new ItemStack(Items.ELYTRA));
            EnchantmentHelper.updateEnchantments(onChestplate, levels -> {
                levels.set(bench.enchantment(STREAMLINE.key()), 3);
                levels.set(bench.enchantment(CUSHION.key()), 3);
            });
            expectBoth(bench, onChestplate, 3, "on the joined chestplate");

            // Taken apart, each keeps what it had, and joining them again brings it back.
            ItemStack chestplate = VanillaPlusGameTests.separate(bench, onChestplate);
            bench.equal(bench.level(chestplate, STREAMLINE.key()), 3, "Streamline on the chestplate alone");
            ItemStack both = VanillaPlusGameTests.join(bench, chestplate, elytra);
            expectBoth(bench, both, 3, "on both, the higher level");

            VanillaPlusGameTests.separate(bench, fromElytra);
            bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "an elytra that wasn't used should come back as it was");
        });
    }

    @GameTest
    public void theElytraInsideKeepsLearning(GameTestHelper helper) {
        VanillaPlusGameTests.run(helper, bench -> {
            ItemStack elytra = bench.item(Items.ELYTRA, STREAMLINE.key(), 1, Enchantments.UNBREAKING, 1);
            ItemStack joined = VanillaPlusGameTests.join(bench, new ItemStack(Items.NETHERITE_CHESTPLATE), elytra);
            int needed = ItemProgress.pointsNeeded(elytra, bench.enchantment(STREAMLINE.key()), 2);
            VanillaPlusGameTests.fly(bench, joined, needed + 40);
            bench.equal(AttachedElytra.level(joined, STREAMLINE.key()), 2, "Streamline on the elytra inside after " + needed + " seconds");
            VanillaPlusGameTests.separate(bench, joined);
            ItemStack back = bench.carried(Items.ELYTRA);
            bench.equal(bench.level(back, STREAMLINE.key()), 2, "Streamline on the elytra that comes off");
            int points = Bench.points(back, STREAMLINE.key());
            bench.isTrue(points > 30 && points <= 41, "the rest of the points should be on it too, not " + points);
            bench.equal(Bench.points(back, Enchantments.UNBREAKING), 0, "progress of what doesn't work from inside");
            bench.equal(back.getDamageValue(), 0, "wear of the elytra inside");
        });
    }

    @GameTest
    public void joinedWingsCanBeEnchanted(GameTestHelper helper) {
        VanillaPlusGameTests.run(helper, bench -> {
            ItemStack bare = VanillaPlusGameTests.join(bench, new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.ELYTRA));
            ItemStack inside = VanillaPlusGameTests.join(bench, new ItemStack(Items.DIAMOND_CHESTPLATE), bench.item(Items.ELYTRA, STREAMLINE.key(), 1));
            bench.player.setGameMode(GameType.CREATIVE);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bare);
            bench.equal(WorkshopGameTests.status(bench, menu, STREAMLINE.key()), Status.READY, "Streamline for joined wings");
            bench.equal(WorkshopGameTests.status(bench, menu, CUSHION.key()), Status.READY, "Cushion for joined wings");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(inside);
            bench.equal(WorkshopGameTests.status(bench, menu, STREAMLINE.key()), Status.APPLIED, "Streamline if the elytra inside has it");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_CHESTPLATE));
            bench.equal(WorkshopGameTests.status(bench, menu, STREAMLINE.key()), null, "Streamline for a chestplate");
        });
    }
}
