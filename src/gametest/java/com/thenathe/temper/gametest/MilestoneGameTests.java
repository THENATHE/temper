package com.thenathe.temper.gametest;

import com.thenathe.temper.Temper;
import com.thenathe.temper.advancement.HiddenAdvancements;
import com.thenathe.temper.advancement.Milestones;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.leveling.ProgressEvents;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.ClearSight;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** What an item's owner earns advancements for, and which of those are on show. */
public class MilestoneGameTests {
    private static boolean has(Bench bench, String advancement) {
        var holder = bench.helper.getLevel().getServer().getAdvancements().get(Temper.id(advancement));
        bench.isTrue(holder != null, "there should be an advancement " + advancement);
        return bench.player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static boolean isHidden(Bench bench, String advancement) {
        AdvancementNode node = bench.helper.getLevel().getServer().getAdvancements().tree().get(Temper.id(advancement));
        return HiddenAdvancements.isHidden(node, other -> bench.player.getAdvancements().getOrStartProgress(other.holder()).isDone());
    }

    @GameTest
    public void levelsAreEarned(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 1));
            bench.isTrue(!has(bench, "level_up"), "nothing should be earned yet");
            ProgressEvents.give(sword, enchantment -> 100_000, bench.player);
            bench.equal(bench.level(sword, Enchantments.SHARPNESS), 5, "Sharpness after a lot of use");
            bench.isTrue(has(bench, "level_up") && has(bench, "maximum"), "a level and the maximum should be earned");
        }
        helper.succeed();
    }

    @GameTest
    public void whatIsCarriedReadyCounts(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack sword = bench.hold(bench.item(Items.NETHERITE_SWORD, Enchantments.SHARPNESS, 1));
            Pinnacle.countCarried(bench.player);
            bench.isTrue(!has(bench, "ready"), "this sword isn't ready");
            Pinnacle.finish(sword, helper.getLevel().registryAccess());
            bench.isTrue(Milestones.isReady(bench.player, sword), "a finished sword should be ready");
            Pinnacle.countCarried(bench.player);
            bench.isTrue(has(bench, "ready"), "a ready sword should be noticed");
        }
        helper.succeed();
    }

    @GameTest
    public void swapsAndRepairsAreEarned(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
                ItemStack pickaxe = bench.hold(bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 1));
                EnchantmentSwaps.rest(pickaxe, Enchantments.SILK_TOUCH, 1);
                EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.SILK_TOUCH));
                bench.isTrue(has(bench, "swap"), "a swap should be earned");
            });
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.MENDING, 1);
            Milestones.repaired(bench.player, sword, false);
            bench.isTrue(!BrokenItems.isBroken(sword) && !has(bench, "repair_broken"), "it was never broken");
            Milestones.repaired(bench.player, sword, true);
            bench.isTrue(has(bench, "repair_broken"), "it works again");
        }
        helper.succeed();
    }

    @GameTest
    public void whatIsSwitchedOffIsHidden(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> bench.isTrue(isHidden(bench, "swap"), "swaps are off"));
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> bench.isTrue(!isHidden(bench, "swap"), "swaps are on"));
            Bench.with(Settings.PINNACLE, false, () -> {
                for (String advancement : List.of("ready", "pinnacle", "pinnacle_set", "behaviour_pinnacle")) {
                    bench.isTrue(isHidden(bench, advancement), advancement + " can't be reached");
                }
                bench.isTrue(!isHidden(bench, "maximum"), "the maximum can");
                bench.command("advancement grant @s only temper:pinnacle");
                bench.isTrue(!isHidden(bench, "pinnacle") && !isHidden(bench, "ready"), "what a player has stays, with what leads there");
                bench.isTrue(isHidden(bench, "pinnacle_set"), "what comes after it doesn't");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void onlyTheHelmetsNightVisionIsMarked(GameTestHelper helper) {
        helper.assertTrue(!ClearSight.isSentCopy(new MobEffectInstance(MobEffects.NIGHT_VISION, 300)), "a potion's should be listed");
        helper.assertTrue(!ClearSight.isSentCopy(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, true)), "a beacon's too");
        helper.assertTrue(!ClearSight.isSentCopy(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false, false)), "and one from a command");
        helper.assertTrue(ClearSight.isSentCopy(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false)), "the helmet's shouldn't");
        helper.succeed();
    }
}
