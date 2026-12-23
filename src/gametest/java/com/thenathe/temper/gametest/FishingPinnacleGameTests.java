package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperTags;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Upgraded fishing rods: Lure under a roof, and what Luck of the Sea brings up. */
public class FishingPinnacleGameTests {
    private static final BlockPos WATER = new BlockPos(3, 1, 3);
    private static final int TICKS = 200;

    private static FishingHook cast(Bench bench, ItemStack rod) {
        bench.hold(rod);
        FishingHook hook = new FishingHook(bench.player, bench.helper.getLevel(), 0, 0);
        BlockPos pos = bench.helper.absolutePos(WATER);
        hook.snapTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0, 0);
        return hook;
    }

    /** How far a fish comes in {@link #TICKS} ticks under a roof, measured in ticks under the open sky. */
    private static int approach(Bench bench, ItemStack rod) {
        FishingHook hook = cast(bench, rod);
        try {
            Field untilLured = FishingHook.class.getDeclaredField("timeUntilLured");
            Method fish = FishingHook.class.getDeclaredMethod("catchingFish", BlockPos.class);
            untilLured.setAccessible(true);
            fish.setAccessible(true);
            untilLured.setInt(hook, 10000);
            for (int tick = 0; tick < TICKS; tick++) {
                fish.invoke(hook, hook.blockPosition());
            }
            return 10000 - untilLured.getInt(hook);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        } finally {
            hook.discard();
        }
    }

    @GameTest
    public void lureWorksUnderARoof(GameTestHelper helper) {
        helper.setBlock(WATER, Blocks.WATER);
        helper.setBlock(WATER.above(2), Blocks.STONE);
        // The light under the roof takes a moment to go, and that is what the game goes by.
        helper.runAfterDelay(20, () -> {
            try (Bench bench = new Bench(helper)) {
                ItemStack upgraded = bench.item(Items.FISHING_ROD, Enchantments.LURE, 4);
                bench.isTrue(approach(bench, bench.item(Items.FISHING_ROD, Enchantments.LURE, 3)) < TICKS * 3 / 4, "a roof should slow Lure III down");
                bench.isTrue(approach(bench, upgraded) >= TICKS, "but not Lure IV");
                Bench.with(WornPinnacleGameTests.switchOf(Enchantments.LURE), false,
                        () -> bench.isTrue(approach(bench, upgraded) < TICKS * 3 / 4, "unless it is switched off"));
                bench.equal(EnchantmentHelper.getFishingTimeReduction(helper.getLevel(), upgraded, bench.player), 15.0F, "seconds Lure IV saves");
            }
            helper.succeed();
        });
    }

    private static List<ItemStack> catches(Bench bench, ItemStack rod, ResourceKey<LootTable> from, int count) {
        FishingHook hook = cast(bench, rod);
        LootTable table = bench.helper.getLevel().getServer().reloadableRegistries().getLootTable(from);
        LootParams params = new LootParams.Builder(bench.helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, hook.position())
                .withParameter(LootContextParams.TOOL, rod)
                .withParameter(LootContextParams.THIS_ENTITY, hook)
                .withLuck(3)
                .create(LootContextParamSets.FISHING);
        List<ItemStack> caught = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            caught.addAll(table.getRandomItems(params));
        }
        hook.discard();
        return caught;
    }

    private static boolean isJunk(ItemStack stack) {
        return stack.is(Items.LILY_PAD) || stack.is(Items.LEATHER) || stack.is(Items.STICK) || stack.is(Items.BOWL) || stack.is(Items.TRIPWIRE_HOOK);
    }

    @GameTest
    public void luckOfTheSeaTurnsJunkIntoTreasure(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack upgraded = bench.item(Items.FISHING_ROD, Enchantments.LUCK_OF_THE_SEA, 4);
            ItemStack ordinary = bench.item(Items.FISHING_ROD, Enchantments.LUCK_OF_THE_SEA, 3);
            bench.isTrue(catches(bench, ordinary, BuiltInLootTables.FISHING, 600).stream().anyMatch(FishingPinnacleGameTests::isJunk), "Luck of the Sea III should catch junk");
            List<ItemStack> caught = catches(bench, upgraded, BuiltInLootTables.FISHING, 600);
            bench.isTrue(caught.stream().noneMatch(FishingPinnacleGameTests::isJunk), "IV shouldn't");
            bench.isTrue(caught.stream().anyMatch(stack -> stack.is(Items.COD)), "it should still catch fish");
            bench.isTrue(catches(bench, upgraded, BuiltInLootTables.FISHING_JUNK, 60).stream().anyMatch(stack -> stack.is(Items.NAUTILUS_SHELL)),
                    "junk should have become treasure");
            Bench.with(WornPinnacleGameTests.switchOf(Enchantments.LUCK_OF_THE_SEA), false, () -> bench.isTrue(
                    catches(bench, upgraded, BuiltInLootTables.FISHING_JUNK, 60).stream().anyMatch(FishingPinnacleGameTests::isJunk), "switched off, it should catch junk"));
            bench.equal(EnchantmentHelper.getFishingLuckBonus(helper.getLevel(), upgraded, bench.player), 3, "luck of IV");
        }
        helper.succeed();
    }

    @GameTest
    public void luckOfTheSeaBringsUpBetterEnchantments(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack upgraded = bench.item(Items.FISHING_ROD, Enchantments.LUCK_OF_THE_SEA, 4);
            int books = 0;
            for (ItemStack stack : catches(bench, upgraded, BuiltInLootTables.FISHING_TREASURE, 400)) {
                boolean isBook = stack.is(Items.ENCHANTED_BOOK);
                books += isBook ? 1 : 0;
                var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
                bench.isTrue(!isBook && !stack.is(Items.BOW) && !stack.has(DataComponents.DAMAGE) || !enchantments.isEmpty(), "it should be enchanted: " + stack);
                enchantments.entrySet().forEach(entry -> {
                    bench.isTrue(entry.getKey().is(TemperTags.RARE) || entry.getKey().is(EnchantmentTags.TREASURE), "should be rare or treasure: " + entry);
                    bench.isTrue(!entry.getKey().is(EnchantmentTags.CURSE), "should be no curse: " + entry);
                    bench.isTrue(!entry.getKey().is(TemperTags.UNIQUE), "should be nothing that only its own structure has: " + entry);
                    bench.isTrue(!isBook || entry.getIntValue() == 1, "books should stay at level I: " + entry);
                });
            }
            bench.isTrue(books > 0, "there should be books among it");
        }
        helper.succeed();
    }
}
