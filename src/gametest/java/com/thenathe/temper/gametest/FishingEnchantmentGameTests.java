package com.thenathe.temper.gametest;

import com.thenathe.temper.enchantment.CustomEnchantments;
import java.lang.reflect.Field;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Double Catch, Long Cast and Sear. */
public class FishingEnchantmentGameTests {
    private static final int CATCHES = 400;

    /** Pulls in one bite and gives what flies to the player. */
    private static List<ItemStack> reelIn(Bench bench, ItemStack rod) {
        FishingHook hook = new FishingHook(bench.player, bench.helper.getLevel(), 0, 0);
        bench.helper.getLevel().addFreshEntity(hook);
        try {
            Field nibble = FishingHook.class.getDeclaredField("nibble");
            nibble.setAccessible(true);
            nibble.setInt(hook, 20);
        } catch (ReflectiveOperationException problem) {
            throw new AssertionError(problem);
        }
        bench.equal(hook.retrieve(rod), 1, "wear of a catch");
        var around = bench.player.getBoundingBox().inflate(4);
        bench.helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, around).forEach(Entity::discard);
        List<ItemEntity> caught = bench.helper.getLevel().getEntitiesOfClass(ItemEntity.class, around);
        caught.forEach(Entity::discard);
        return caught.stream().map(ItemEntity::getItem).toList();
    }

    @GameTest
    public void doubleCatchSometimesBringsTwo(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack plain = bench.hold(new ItemStack(Items.FISHING_ROD));
            bench.equal(reelIn(bench, plain).size(), 1, "things on a plain hook");
            ItemStack rod = bench.hold(bench.item(Items.FISHING_ROD, CustomEnchantments.DOUBLE_CATCH.key(), 3));
            int twice = 0;
            for (int i = 0; i < CATCHES; i++) {
                int caught = reelIn(bench, rod).size();
                bench.isTrue(caught == 1 || caught == 2, "one or two things, not " + caught);
                twice += caught - 1;
            }
            // 30% of 400 is 120; five standard deviations are 46.
            bench.isTrue(twice > 74 && twice < 166, "about 120 of 400 should be double, but " + twice + " were");
            Bench.with(CustomEnchantments.DOUBLE_CATCH.setting(), false, () -> {
                for (int i = 0; i < 50; i++) {
                    bench.equal(reelIn(bench, rod).size(), 1, "things on the hook with Double Catch switched off");
                }
            });
        }
        helper.succeed();
    }

    private static long count(Bench bench, ItemStack rod, Item item) {
        long count = 0;
        for (int i = 0; i < 100; i++) {
            count += reelIn(bench, rod).stream().filter(stack -> stack.is(item)).count();
        }
        return count;
    }

    @GameTest
    public void searCooksTheCatch(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack rod = bench.hold(bench.item(Items.FISHING_ROD, CustomEnchantments.SEAR.key(), 1));
            bench.isTrue(count(bench, rod, Items.COOKED_COD) > 0, "cod should come cooked");
            bench.equal(count(bench, rod, Items.COD), 0L, "raw cod");
            Bench.with(CustomEnchantments.SEAR.setting(), false,
                    () -> bench.isTrue(count(bench, rod, Items.COD) > 0, "switched off, cod should come raw"));
        }
        helper.succeed();
    }

    private static double castSpeed(Bench bench, ItemStack rod) {
        bench.hold(rod);
        double total = 0;
        for (int i = 0; i < 20; i++) {
            rod.use(bench.helper.getLevel(), bench.player, InteractionHand.MAIN_HAND);
            total += bench.player.fishing.getDeltaMovement().length();
            bench.player.fishing.discard();
        }
        return total / 20;
    }

    private static boolean staysAt(Bench bench, ItemStack rod, double distance) {
        bench.hold(rod);
        FishingHook hook = new FishingHook(bench.player, bench.helper.getLevel(), 0, 0);
        hook.setPos(bench.player.getX(), bench.player.getY() + distance, bench.player.getZ());
        hook.tick();
        boolean stays = !hook.isRemoved();
        hook.discard();
        return stays;
    }

    @GameTest
    public void longCastFliesFurtherOnALongerLine(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack plain = new ItemStack(Items.FISHING_ROD);
            double before = castSpeed(bench, plain);
            for (int level = 1; level <= 3; level++) {
                double ratio = castSpeed(bench, bench.item(Items.FISHING_ROD, CustomEnchantments.LONG_CAST.key(), level)) / before;
                bench.isTrue(Math.abs(ratio - 1 - 0.15 * level) < 0.02, "level " + level + " casts " + ratio + " times as fast");
            }
            ItemStack rod = bench.item(Items.FISHING_ROD, CustomEnchantments.LONG_CAST.key(), 3);
            bench.isTrue(!staysAt(bench, plain, 40), "a plain line should end before 40 blocks");
            bench.isTrue(staysAt(bench, rod, 50) && !staysAt(bench, rod, 60), "with Long Cast III it should end between 50 and 60");
            Bench.with(CustomEnchantments.LONG_CAST.setting(), false, () -> bench.isTrue(!staysAt(bench, rod, 40), "switched off, it should be a plain line"));
        }
        helper.succeed();
    }
}
