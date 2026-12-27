package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRules.Problem;
import com.thenathe.temper.pinnacle.PinnacleRules.Verdict;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The enchantments that come with Temper, switched on and off. */
public class CustomEnchantmentGameTests {
    private static final BlockPos MIDDLE = new BlockPos(3, 2, 3);
    private static final int FIELD = 7;

    private static void field(GameTestHelper helper, Block ground, BlockState crop) {
        BlockPos.betweenClosed(0, 1, 0, FIELD - 1, 1, FIELD - 1).forEach(pos -> {
            helper.setBlock(pos, ground);
            helper.setBlock(pos.above(), crop);
        });
    }

    private static BlockState ripeWheat() {
        return ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE);
    }

    private static int count(GameTestHelper helper, BlockState state) {
        return (int) BlockPos.betweenClosedStream(0, 2, 0, FIELD - 1, 2, FIELD - 1).filter(pos -> helper.getBlockState(pos).equals(state)).count();
    }

    private static InteractionResult useOnMiddle(Bench bench) {
        BlockPos pos = bench.helper.absolutePos(MIDDLE);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        return bench.player.getMainHandItem().useOn(new UseOnContext(bench.player, InteractionHand.MAIN_HAND, hit));
    }

    /** Takes away what lies on the field and says how much of one item there was. */
    private static int collect(GameTestHelper helper, Item item) {
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(4));
        dropped.forEach(ItemEntity::discard);
        return dropped.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static ItemStack hoe(Bench bench, int level) {
        return bench.hold(bench.item(Items.DIAMOND_HOE, CustomEnchantments.REPLANTING.key(), level, Enchantments.EFFICIENCY, 1));
    }

    @GameTest
    public void replantingHarvestsASquare(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            BlockState planted = Blocks.WHEAT.defaultBlockState();
            for (int level = 1; level <= 3; level++) {
                int side = 2 * level + 1;
                field(helper, Blocks.FARMLAND, ripeWheat());
                ItemStack hoe = hoe(bench, level);
                bench.isTrue(useOnMiddle(bench).consumesAction(), "the click should count at level " + level);
                bench.equal(count(helper, planted), side * side, "replanted at level " + level);
                bench.equal(count(helper, ripeWheat()), FIELD * FIELD - side * side, "left alone at level " + level);
                bench.equal(hoe.getDamageValue(), side * side, "wear at level " + level);
                bench.equal(Bench.points(hoe, Enchantments.EFFICIENCY), side * side, "progress of Efficiency, from the wear");
                if (level < 3) {
                    bench.equal(Bench.points(hoe, CustomEnchantments.REPLANTING.key()), side * side, "progress of Replanting, from the crops");
                }
                bench.equal(collect(helper, Items.WHEAT), side * side, "wheat at level " + level);
            }
        }
        helper.succeed();
    }

    @GameTest
    public void replantingTakesOneSeedOfEachCrop(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            BlockState ripe = Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE);
            BlockState young = Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 1);
            field(helper, Blocks.SOUL_SAND, young);
            helper.setBlock(MIDDLE, ripe);
            hoe(bench, 1);
            useOnMiddle(bench);
            bench.equal(count(helper, young), FIELD * FIELD - 1, "young ones left alone");
            bench.equal(count(helper, Blocks.NETHER_WART.defaultBlockState()), 1, "replanted");
            int dropped = collect(helper, Items.NETHER_WART);
            bench.isTrue(dropped >= 1 && dropped <= 3, "a ripe wart gives 2 to 4, less the one replanted, but gave " + dropped);

            useOnMiddle(bench);
            bench.equal(collect(helper, Items.NETHER_WART), 0, "drops of one that isn't ripe");
        }
        helper.succeed();
    }

    @GameTest
    public void replantingDoesNothingWhenBrokenOrSwitchedOff(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            field(helper, Blocks.FARMLAND, ripeWheat());
            ItemStack hoe = hoe(bench, 1);
            Bench.with(CustomEnchantments.REPLANTING.setting(), false, () -> {
                bench.isTrue(!useOnMiddle(bench).consumesAction(), "switched off, the click shouldn't count");
                hoe.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
            });
            bench.equal(count(helper, ripeWheat()), FIELD * FIELD, "ripe wheat left while it is switched off");
            bench.equal(bench.level(hoe, CustomEnchantments.REPLANTING.key()), 1, "level the hoe keeps");
            bench.equal(Bench.points(hoe, CustomEnchantments.REPLANTING.key()), 0, "progress while it is switched off");

            hoe.setDamageValue(hoe.getMaxDamage());
            bench.isTrue(!useOnMiddle(bench).consumesAction(), "a broken hoe shouldn't harvest");
            bench.equal(count(helper, ripeWheat()), FIELD * FIELD, "ripe wheat left by a broken hoe");
        }
        helper.succeed();
    }

    private static ItemStack autoSmelting(Bench bench) {
        return bench.hold(bench.item(Items.DIAMOND_PICKAXE, CustomEnchantments.AUTO_SMELT.key(), 1));
    }

    /** Orbs that appear together now and then become one, which only its saved form counts. */
    private static int experienceIn(ExperienceOrb orb) {
        TagValueOutput saved = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
        orb.saveWithoutId(saved);
        return orb.getValue() * saved.buildResult().getIntOr("Count", 1);
    }

    @GameTest
    public void autoSmeltGivesWhatAFurnaceWould(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            autoSmelting(bench);
            helper.setBlock(MIDDLE, Blocks.IRON_ORE);
            bench.isTrue(bench.mine(MIDDLE).is(Items.IRON_INGOT), "iron ore should drop an ingot");
            helper.setBlock(MIDDLE, Blocks.DIAMOND_ORE);
            bench.isTrue(bench.mine(MIDDLE).is(Items.DIAMOND), "what no furnace takes should drop as it is");
            AABB around = new AABB(helper.absolutePos(MIDDLE)).inflate(6);
            helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, around).forEach(ExperienceOrb::discard);

            helper.setBlock(MIDDLE, Blocks.ANCIENT_DEBRIS);
            bench.isTrue(bench.mine(MIDDLE).is(Items.NETHERITE_SCRAP), "ancient debris should drop scrap");
            int experience = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, around).stream().mapToInt(CustomEnchantmentGameTests::experienceIn).sum();
            bench.equal(experience, 2, "experience for smelting ancient debris");

            Bench.with(CustomEnchantments.AUTO_SMELT.setting(), false, () -> {
                helper.setBlock(MIDDLE, Blocks.IRON_ORE);
                bench.isTrue(bench.mine(MIDDLE).is(Items.RAW_IRON), "switched off, iron ore should drop raw iron");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void autoSmeltSwapsWithFortuneAndSilkTouch(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Holder<Enchantment> autoSmelt = bench.enchantment(CustomEnchantments.AUTO_SMELT.key());
            for (var other : List.of(Enchantments.FORTUNE, Enchantments.SILK_TOUCH)) {
                bench.isTrue(!Enchantment.areCompatible(autoSmelt, bench.enchantment(other)), "Auto-Smelt shouldn't go with " + other.identifier());
            }
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
                ItemStack pickaxe = autoSmelting(bench);
                EnchantmentSwaps.rest(pickaxe, Enchantments.FORTUNE, 2);
                EnchantmentSwaps.rest(pickaxe, Enchantments.SILK_TOUCH, 1);
                EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.FORTUNE));
                bench.equal(bench.level(pickaxe, Enchantments.FORTUNE), 2, "Fortune once it is active");
                bench.equal(bench.resting(pickaxe, CustomEnchantments.AUTO_SMELT.key()), 1, "Auto-Smelt at rest");
                Bench.with(CustomEnchantments.AUTO_SMELT.setting(), false, () -> bench.isTrue(
                        !EnchantmentSwaps.activate(pickaxe, autoSmelt, helper.getLevel().registryAccess()), "one that is switched off shouldn't wake"));
                EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, autoSmelt);
                bench.equal(bench.level(pickaxe, CustomEnchantments.AUTO_SMELT.key()), 1, "Auto-Smelt active again");
            });
        }
        helper.succeed();
    }

    /** For every one of them, on the first item it goes on. */
    @GameTest
    public void whatIsSwitchedOffIsNotOffered(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        try (Bench bench = new Bench(helper)) {
            bench.player.setGameMode(GameType.CREATIVE);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            for (CustomEnchantment custom : List.of(CustomEnchantments.REPLANTING, CustomEnchantments.AUTO_SMELT, CustomEnchantments.FROST,
                    CustomEnchantments.CLEAVING, CustomEnchantments.REFLECT, CustomEnchantments.SPIKES, CustomEnchantments.BRACE,
                    CustomEnchantments.DOUBLE_CATCH, CustomEnchantments.LONG_CAST, CustomEnchantments.SEAR, CustomEnchantments.SWIFTNESS,
                    CustomEnchantments.CUSHION)) {
                Holder<Enchantment> enchantment = bench.enchantment(custom.key());
                ItemStack item = new ItemStack(enchantment.value().getSupportedItems().get(0));
                menu.getSlot(TemperTableMenu.ITEM_SLOT).set(item);
                bench.equal(WorkshopGameTests.status(bench, menu, custom.key()), Status.READY, custom.key().identifier() + " at the table");
                Bench.with(custom.setting(), false, () -> {
                    bench.equal(WorkshopGameTests.status(bench, menu, custom.key()), null, custom.key().identifier() + " at the table, switched off");
                    bench.isTrue(EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1)).get(EnchantmentHelper.getComponentType(
                            new ItemStack(Items.ENCHANTED_BOOK))).isEmpty(), "nothing should put it on a book");
                    int cost = enchantment.value().getMinCost(1);
                    bench.isTrue(EnchantmentHelper.getAvailableEnchantmentResults(cost, item, java.util.stream.Stream.of(enchantment)).isEmpty(),
                            "creatures' gear shouldn't get it");
                    var anyEnchantment = EnchantRandomlyFunction.randomEnchantment().build();
                    for (int i = 0; i < 1000; i++) {
                        ItemStack book = anyEnchantment.apply(new ItemStack(Items.BOOK), new LootContext.Builder(params).create(Optional.empty()));
                        bench.equal(bench.level(book, custom.key()), 0, custom.key().identifier() + " in loot, switched off");
                    }
                });
            }
        }
        helper.succeed();
    }

    private static Verdict<Holder<Enchantment>> judge(Bench bench, ItemStack stack) {
        return Pinnacle.judge(stack, bench.helper.getLevel().registryAccess()).orElseThrow();
    }

    @GameTest
    public void aPinnacleDoesNotNeedThemButCanPickThem(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var replanting = CustomEnchantments.REPLANTING.key();
            ItemStack hoe = bench.hold(bench.item(Items.DIAMOND_HOE, Enchantments.EFFICIENCY, 5, Enchantments.FORTUNE, 3, Enchantments.UNBREAKING, 5));
            bench.isTrue(judge(bench, hoe).isReady(), "a hoe without Replanting should be ready");

            EnchantmentHelper.updateEnchantments(hoe, levels -> levels.set(bench.enchantment(replanting), 1));
            bench.equal(judge(bench, hoe).problem(), Problem.BELOW_MAXIMUM, "with Replanting I");
            Bench.with(CustomEnchantments.REPLANTING.setting(), false,
                    () -> bench.isTrue(judge(bench, hoe).isReady(), "switched off, Replanting I shouldn't hold the hoe back"));

            EnchantmentHelper.updateEnchantments(hoe, levels -> levels.set(bench.enchantment(replanting), 3));
            bench.isTrue(judge(bench, hoe).isReady(), "with Replanting III");
            boolean picked = false;
            for (int i = 0; i < 100 && !picked; i++) {
                bench.player.setExperienceLevels(100);
                picked = bench.level(bench.pickUp(WorkshopGameTests.smithing(bench, hoe.copy()), 3), replanting) == 4;
            }
            bench.isTrue(picked, "an upgrade should pick Replanting now and then");
        }
        helper.succeed();
    }

    @GameTest
    public void autoSmeltStandsInForFortuneOnAFinishedTool(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item item : List.of(Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE)) {
                ItemStack tool = bench.item(item, Enchantments.EFFICIENCY, 5, CustomEnchantments.AUTO_SMELT.key(), 1, Enchantments.UNBREAKING, 5);
                bench.isTrue(judge(bench, tool).isReady(), item + " with Auto-Smelt should be ready");
                Bench.with(CustomEnchantments.AUTO_SMELT.setting(), false,
                        () -> bench.equal(judge(bench, tool).problem(), Problem.MISSING, item + " with Auto-Smelt switched off"));
            }
        }
        helper.succeed();
    }

    /** Otherwise placing and breaking the same stone would give experience for ever. */
    @GameTest
    public void autoSmeltGivesNoExperienceForTheSameBlock(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            autoSmelting(bench);
            AABB around = new AABB(helper.absolutePos(MIDDLE)).inflate(2);
            for (Block block : List.of(Blocks.STONE, Blocks.DEEPSLATE)) {
                for (int i = 0; i < 60; i++) {
                    helper.setBlock(MIDDLE, block);
                    bench.isTrue(bench.mine(MIDDLE).is(block.asItem()), block + " should come back as itself");
                }
                bench.equal(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, around).size(), 0, "experience from " + block);
            }
        }
        helper.succeed();
    }
}
