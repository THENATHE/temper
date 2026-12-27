package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRules.Problem;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.Vec3;

/** What Temper adds to an item never holds up its pinnacle upgrade, but once it is there at its maximum an upgrade can pick it. */
public class PinnacleChoiceGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);

    private static ResourceKey<Enchantment> key(CustomEnchantment enchantment) {
        return enchantment.key();
    }

    private static void set(Bench bench, ItemStack stack, ResourceKey<Enchantment> key, int level) {
        EnchantmentHelper.updateEnchantments(stack, levels -> levels.set(bench.enchantment(key), level));
    }

    /** Upgrades in a smithing table for as long as there is something to raise. */
    private static ItemStack upgradeAll(Bench bench, ItemStack stack) {
        var registries = bench.helper.getLevel().registryAccess();
        for (int upgrade = 0; upgrade < 20 && Pinnacle.isReady(stack, registries); upgrade++) {
            bench.player.setExperienceLevels(1000);
            stack = bench.pickUp(WorkshopGameTests.smithing(bench, stack), SmithingMenu.RESULT_SLOT);
            bench.isTrue(!stack.isEmpty(), "the smithing table should take an item that is ready");
        }
        return stack;
    }

    /** @param choices enchantments the item can have besides what it needs, each tried on its own */
    @SafeVarargs
    private static void check(GameTestHelper helper, List<Item> items, ResourceKey<Enchantment>... choices) {
        helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PINNACLE_PER_ITEM, 0, () -> {
                for (Item item : items) {
                    for (ResourceKey<Enchantment> choice : choices) {
                        checkChoice(bench, item, choice);
                    }
                }
            });
        }
        helper.succeed();
    }

    private static void checkChoice(Bench bench, Item item, ResourceKey<Enchantment> choice) {
        var registries = bench.helper.getLevel().registryAccess();
        String what = choice.identifier() + " on " + item;
        ItemStack finished = new ItemStack(item);
        Pinnacle.finish(finished, registries);
        bench.equal(bench.level(finished, choice), 0, "level of what isn't needed, " + what);
        // Some items need nothing but Unbreaking, which stays as it is, or nothing at all.
        Problem problem = Pinnacle.judge(finished, registries).orElseThrow().problem();
        bench.isTrue(problem == Problem.NONE || problem == Problem.NOTHING_TO_RAISE, "nothing missing without " + what + ": " + problem);

        int maximum = bench.enchantment(choice).value().getMaxLevel();
        ItemStack chosen = new ItemStack(item);
        set(bench, chosen, choice, maximum);
        Pinnacle.finish(chosen, registries);
        ItemStack below = chosen.copy();
        set(bench, below, choice, maximum - 1);
        bench.isTrue(maximum == 1 || !Pinnacle.isReady(below, registries), "not ready with too low a level of " + what);
        bench.equal(bench.level(upgradeAll(bench, chosen), choice), maximum + 1, "level after every upgrade, " + what);
    }

    @GameTest
    public void swords(GameTestHelper helper) {
        check(helper, List.of(Items.DIAMOND_SWORD), key(CustomEnchantments.FROST), Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT);
    }

    @GameTest
    public void axesAndTridents(GameTestHelper helper) {
        check(helper, List.of(Items.DIAMOND_AXE, Items.TRIDENT), key(CustomEnchantments.FROST), Enchantments.LOOTING, Enchantments.KNOCKBACK);
    }

    @GameTest
    public void axesWithCleaving(GameTestHelper helper) {
        check(helper, List.of(Items.IRON_AXE), key(CustomEnchantments.CLEAVING));
    }

    @GameTest
    public void macesAndSpears(GameTestHelper helper) {
        check(helper, List.of(Items.MACE, Items.IRON_SPEAR), key(CustomEnchantments.FROST), Enchantments.KNOCKBACK);
    }

    @GameTest
    public void macesWithLooting(GameTestHelper helper) {
        check(helper, List.of(Items.MACE), Enchantments.LOOTING);
    }

    @GameTest
    public void bows(GameTestHelper helper) {
        check(helper, List.of(Items.BOW), Enchantments.PIERCING, Enchantments.MULTISHOT, Enchantments.QUICK_CHARGE, Enchantments.PUNCH);
    }

    @GameTest
    public void crossbows(GameTestHelper helper) {
        check(helper, List.of(Items.CROSSBOW), Enchantments.POWER, Enchantments.PUNCH, Enchantments.FLAME, Enchantments.INFINITY);
    }

    @GameTest
    public void hoes(GameTestHelper helper) {
        check(helper, List.of(Items.DIAMOND_HOE), key(CustomEnchantments.REPLANTING));
    }

    @GameTest
    public void shields(GameTestHelper helper) {
        check(helper, List.of(Items.SHIELD), key(CustomEnchantments.REFLECT), key(CustomEnchantments.SPIKES), key(CustomEnchantments.BRACE));
    }

    @GameTest
    public void fishingRods(GameTestHelper helper) {
        check(helper, List.of(Items.FISHING_ROD), key(CustomEnchantments.DOUBLE_CATCH), key(CustomEnchantments.LONG_CAST));
    }

    @GameTest
    public void elytra(GameTestHelper helper) {
        check(helper, List.of(Items.ELYTRA), key(CustomEnchantments.CUSHION), key(CustomEnchantments.SWIFTNESS));
    }

    @GameTest
    public void armor(GameTestHelper helper) {
        check(helper, List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS), Enchantments.THORNS);
    }

    @GameTest
    public void bootsNeedSoulSpeedOnlyIfTheSettingSaysSo(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var registries = helper.getLevel().registryAccess();
            var soulSpeed = bench.enchantment(Enchantments.SOUL_SPEED);
            ItemStack without = bench.item(Items.DIAMOND_BOOTS, Enchantments.PROTECTION, 4, Enchantments.FEATHER_FALLING, 4,
                    Enchantments.DEPTH_STRIDER, 3, Enchantments.UNBREAKING, 5);
            ItemStack low = without.copy();
            set(bench, low, Enchantments.SOUL_SPEED, 2);
            ItemStack full = without.copy();
            set(bench, full, Enchantments.SOUL_SPEED, 3);

            var verdict = Pinnacle.judge(without, registries).orElseThrow();
            bench.equal(verdict.about(), List.of(soulSpeed), "what boots without it lack");
            bench.isTrue(!Pinnacle.isReady(low, registries), "boots with Soul Speed II shouldn't be ready");
            bench.isTrue(Pinnacle.isReady(full, registries), "boots with Soul Speed III should be ready");
            ItemStack finished = without.copy();
            Pinnacle.finish(finished, registries);
            bench.equal(bench.level(finished, Enchantments.SOUL_SPEED), 3, "Soul Speed after finishing the boots");

            Bench.with(Settings.PINNACLE_REQUIRES_SOUL_SPEED, false, () -> {
                bench.isTrue(Pinnacle.isReady(without, registries), "switched off, boots without it should be ready");
                bench.isTrue(!Pinnacle.isReady(low, registries), "switched off, Soul Speed II should still be in the way");
                bench.isTrue(Pinnacle.isReady(full, registries), "switched off, Soul Speed III should be fine");
                Pinnacle.finish(without, registries);
                bench.equal(bench.level(without, Enchantments.SOUL_SPEED), 0, "Soul Speed after finishing boots that don't need it");

                boolean picked = false;
                for (int i = 0; i < 200 && !picked; i++) {
                    ItemStack raised = full.copy();
                    Pinnacle.raise(raised, Optional.empty(), registries, helper.getLevel().getRandom());
                    picked = bench.level(raised, Enchantments.SOUL_SPEED) == 4;
                }
                bench.isTrue(picked, "an upgrade should still pick Soul Speed now and then");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void animalArmor(GameTestHelper helper) {
        check(helper, List.of(Items.DIAMOND_HORSE_ARMOR, Items.WOLF_ARMOR, Items.NETHERITE_NAUTILUS_ARMOR), Enchantments.FROST_WALKER,
                Enchantments.SOUL_SPEED, Enchantments.DEPTH_STRIDER, Enchantments.THORNS, key(CustomEnchantments.SWIFTNESS));
    }

    @GameTest
    public void harnesses(GameTestHelper helper) {
        check(helper, List.of(Items.HARNESS.white()), key(CustomEnchantments.SWIFTNESS));
    }

    @GameTest
    public void wingEnchantmentsWaitWhileTheElytraIsOff(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> {
                var registries = helper.getLevel().registryAccess();
                ItemStack chestplate = WorkshopGameTests.maxedChestplate(bench);
                set(bench, chestplate, CustomEnchantments.CUSHION.key(), 1);
                set(bench, chestplate, CustomEnchantments.SWIFTNESS.key(), 2);
                bench.isTrue(Pinnacle.isReady(chestplate, registries), "without an elytra Cushion I and Swiftness II shouldn't be in the way");
                ItemStack before = chestplate.copy();
                ItemStack raised = before.copy();
                Pinnacle.raise(raised, Optional.empty(), registries, helper.getLevel().getRandom());
                bench.equal(bench.level(raised, Enchantments.PROTECTION), 5, "Protection, the only one to raise");
                bench.equal(bench.level(raised, CustomEnchantments.SWIFTNESS.key()), 2, "Swiftness, which stays on the chestplate");

                set(bench, before, CustomEnchantments.SWIFTNESS.key(), 4);
                bench.isTrue(Pinnacle.isPinnacle(before), "one that was raised still has the item's place for an upgrade");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void behavioursWorkOnAnimalsOrAreLeftToPlayers(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 1, 3), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, x - 1));
        }
        try (Bench bench = new Bench(helper)) {
            Mob horse = helper.spawnWithNoFreeWill(EntityTypes.HORSE, new BlockPos(3, 1, 3));
            for (var works : List.of(Enchantments.FIRE_PROTECTION, Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION,
                    Enchantments.FROST_WALKER, Enchantments.DEPTH_STRIDER)) {
                ItemStack armor = new ItemStack(Items.IRON_HORSE_ARMOR);
                set(bench, armor, works, bench.enchantment(works).value().getMaxLevel() + 1);
                horse.setItemSlot(EquipmentSlot.BODY, armor);
                bench.isTrue(BehaviourPinnacles.equipped(horse, works) == armor, works.identifier() + " should work on a horse");
            }
            horse.setDeltaMovement(Vec3.ZERO);
            horse.baseTick();
            bench.isTrue(horse.isInWater() && horse.getDeltaMovement().horizontalDistance() < 1.0E-4, "a current shouldn't push the horse");
            horse.setItemSlot(EquipmentSlot.BODY, bench.item(Items.IRON_HORSE_ARMOR, Enchantments.DEPTH_STRIDER, 3));
            horse.baseTick();
            bench.isTrue(horse.getDeltaMovement().horizontalDistance() > 1.0E-4, "with Depth Strider III it should");

            for (var left : List.of(Enchantments.THORNS, Enchantments.SOUL_SPEED, Enchantments.FEATHER_FALLING)) {
                bench.isTrue(!BehaviourPinnacles.replacesLevel(bench.enchantment(left), new ItemStack(Items.IRON_HORSE_ARMOR)),
                        left.identifier() + " should only be stronger on horse armour");
            }
            Bench.with(Settings.WOLF_ARMOR_NEVER_WEARS, false, () -> bench.isTrue(
                    BehaviourPinnacles.replacesLevel(bench.enchantment(Enchantments.THORNS), new ItemStack(Items.WOLF_ARMOR)), "wolf armour that wears"));
            bench.isTrue(!BehaviourPinnacles.replacesLevel(bench.enchantment(Enchantments.QUICK_CHARGE), new ItemStack(Items.BOW)),
                    "a bow can't reload itself");
        }
        helper.succeed();
    }

    private static boolean isRainbow(ItemStack stack) {
        long colors = stack.getStyledHoverName().getSiblings().stream().map(part -> part.getStyle().getColor()).distinct().count();
        return colors > 1;
    }

    /** Upgrading for as long as another enchantment can still go up is what the name promises to have been done. */
    @GameTest
    public void aCompleteItemHasARainbowName(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            for (Item item : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.TRIDENT, Items.DIAMOND_BOOTS, Items.BOW, Items.DIAMOND_HORSE_ARMOR)) {
                ItemStack finished = new ItemStack(item);
                Pinnacle.finish(finished, helper.getLevel().registryAccess());
                bench.isTrue(!isRainbow(finished), item + " without an upgrade");
                Bench.with(Settings.PINNACLE_PER_ITEM, 0, () -> {
                    ItemStack complete = upgradeAll(bench, finished.copy());
                    bench.isTrue(isRainbow(complete), item + " with every upgrade");
                    bench.equal(complete.getStyledHoverName().getString(), complete.getHoverName().getString(), "the text of the name");
                    bench.isTrue(complete.getHoverName().getStyle().isEmpty() && complete.getHoverName().getSiblings().isEmpty(), "the name others see");
                    bench.isTrue(complete.getDisplayName().getStyle().getHoverEvent() != null, "what a name in chat shows");
                    Bench.with(Settings.PINNACLE_NAMES_RAINBOW, false, () -> bench.isTrue(!isRainbow(complete), "rainbow names switched off"));
                    set(bench, complete, Enchantments.VANISHING_CURSE, 1);
                    bench.isTrue(!isRainbow(complete), "a cursed " + item);
                });
            }
        }
        helper.succeed();
    }
}
