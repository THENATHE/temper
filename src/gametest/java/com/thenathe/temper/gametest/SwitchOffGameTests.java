package com.thenathe.temper.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.FrostWalkerPinnacle;
import com.thenathe.temper.pinnacle.behaviour.LavaCrustBlock;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.EnchantmentSwaps.State;
import com.thenathe.temper.swapping.RestingEnchantments;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Enchantments that a player switched off: as good as not there, but still on the item. */
public class SwitchOffGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);
    private static final BlockPos MIDDLE = new BlockPos(3, 1, 3);

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static HolderLookup.Provider registries(Bench bench) {
        return bench.helper.getLevel().registryAccess();
    }

    private static boolean switchOff(Bench bench, ItemStack stack, ResourceKey<Enchantment> key) {
        return EnchantmentSwaps.switchOff(stack, bench.enchantment(key), registries(bench));
    }

    private static boolean switchOn(Bench bench, ItemStack stack, ResourceKey<Enchantment> key) {
        return EnchantmentSwaps.activate(stack, bench.enchantment(key), registries(bench));
    }

    private static State state(Bench bench, ItemStack stack, ResourceKey<Enchantment> key) {
        return EnchantmentSwaps.entries(stack, registries(bench)).stream()
                .filter(entry -> entry.enchantment().is(key)).map(EnchantmentSwaps.Entry::state).findFirst().orElse(null);
    }

    private static boolean canChange(Bench bench, ItemStack stack, ResourceKey<Enchantment> key) {
        return EnchantmentSwaps.entries(stack, registries(bench)).stream().anyMatch(entry -> entry.enchantment().is(key) && entry.canChange());
    }

    private static ItemStack load(Bench bench, String saved) {
        try {
            var ops = registries(bench).createSerializationContext(NbtOps.INSTANCE);
            return ItemStack.CODEC.parse(ops, TagParser.parseCompoundFully(saved)).getOrThrow();
        } catch (CommandSyntaxException problem) {
            throw new AssertionError(problem);
        }
    }

    @GameTest
    public void efficiencyComesBackAsItWas(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack pickaxe = bench.hold(bench.item(Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 3, Enchantments.UNBREAKING, 1));
            pickaxe.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.EFFICIENCY, 4)));
            ItemStack before = pickaxe.copy();
            var efficiency = bench.enchantment(Enchantments.EFFICIENCY);
            EnchantmentSwaps.requestOff(bench.player, 0, EnchantmentSwaps.HELD, efficiency);
            bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 0, "Efficiency while it is off");
            bench.equal(bench.resting(pickaxe, Enchantments.EFFICIENCY), 3, "level it keeps");
            bench.player.doTick();
            bench.equal(bench.player.getAttributeValue(Attributes.MINING_EFFICIENCY), 0.0, "mining speed from it");
            helper.setBlock(WORKPLACE, Blocks.STONE);
            bench.mine(WORKPLACE);
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 4, "its progress after a block");
            bench.equal(Bench.points(pickaxe, Enchantments.UNBREAKING), 1, "progress of what is on");

            EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, efficiency);
            bench.player.doTick();
            bench.isTrue(bench.player.getAttributeValue(Attributes.MINING_EFFICIENCY) > 0, "it should speed mining up again");
            bench.equal(pickaxe.getEnchantments(), before.getEnchantments(), "enchantments once it is on again");
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 4, "progress once it is on again");
            bench.isTrue(!pickaxe.has(TemperComponents.RESTING_ENCHANTMENTS), "nothing should be left behind");
        });
    }

    @GameTest
    public void knockbackAndThornsDoNothing(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.KNOCKBACK, 2));
            LivingEntity target = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MIDDLE);
            var damage = helper.getLevel().damageSources().playerAttack(bench.player);
            float strong = EnchantmentHelper.modifyKnockback(helper.getLevel(), sword, target, damage, 0);
            bench.isTrue(strong > 0, "Knockback should work while it is on");
            bench.isTrue(switchOff(bench, sword, Enchantments.KNOCKBACK), "it should go off");
            bench.equal(EnchantmentHelper.modifyKnockback(helper.getLevel(), sword, target, damage, 0), 0.0F, "knockback while it is off");

            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.THORNS, 2);
            bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate);
            InventoryMenu menu = bench.player.inventoryMenu;
            int slot = InventoryMenu.ARMOR_SLOT_START + 1;
            EnchantmentSwaps.requestOff(bench.player, menu.containerId, slot, bench.enchantment(Enchantments.THORNS));
            ItemStack worn = bench.player.getItemBySlot(EquipmentSlot.CHEST);
            bench.equal(state(bench, worn, Enchantments.THORNS), State.OFF, "Thorns on worn armour");
            float health = target.getHealth();
            for (int hit = 0; hit < 40; hit++) {
                EnchantmentHelper.doPostAttackEffects(helper.getLevel(), bench.player, helper.getLevel().damageSources().mobAttack(target));
            }
            bench.equal(target.getHealth(), health, "health of the attacker");
            bench.equal(Bench.points(worn, Enchantments.THORNS), 0, "progress of Thorns");
        });
    }

    private static void fill(GameTestHelper helper, boolean lava) {
        // Lava placed beside water that is still there would turn into obsidian.
        BlockPos.betweenClosed(0, 0, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 1, 7)) {
            boolean pool = pos.getY() == 1 && !pos.equals(MIDDLE) && pos.getX() > 0 && pos.getX() < 7 && pos.getZ() > 0 && pos.getZ() < 7;
            helper.setBlock(pos, !pool ? Blocks.STONE : lava ? Blocks.LAVA : Blocks.WATER);
        }
    }

    private static boolean freezes(GameTestHelper helper, LivingEntity wearer) {
        fill(helper, false);
        wearer.setOnGround(true);
        EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), wearer);
        return helper.getBlockState(MIDDLE.east()).is(Blocks.FROSTED_ICE);
    }

    private static boolean crusts(GameTestHelper helper, LivingEntity wearer) {
        fill(helper, true);
        wearer.setOnGround(true);
        FrostWalkerPinnacle.onStep(helper.getLevel(), wearer);
        return helper.getBlockState(MIDDLE.east()).is(LavaCrustBlock.BLOCK);
    }

    private static void checkFrostWalker(Bench bench, LivingEntity wearer, EquipmentSlot slot, Item item) {
        GameTestHelper helper = bench.helper;
        for (int level = 1; level <= 3; level++) {
            ItemStack worn = bench.item(item, Enchantments.FROST_WALKER, level);
            wearer.setItemSlot(slot, worn);
            String name = "Frost Walker " + level + " on " + item;
            bench.isTrue(freezes(helper, wearer), name + " should freeze water");
            bench.equal(crusts(helper, wearer), level == 3, name + " making a crust on lava");
            int points = Bench.points(worn, Enchantments.FROST_WALKER);

            bench.isTrue(switchOff(bench, worn, Enchantments.FROST_WALKER), name + " should go off");
            bench.isTrue(!freezes(helper, wearer), name + " shouldn't freeze water while it is off");
            bench.isTrue(!crusts(helper, wearer), name + " shouldn't make a crust while it is off");
            bench.equal(Bench.points(worn, Enchantments.FROST_WALKER), points, name + " progress while it is off");

            bench.isTrue(switchOn(bench, worn, Enchantments.FROST_WALKER), name + " should go on again");
            bench.isTrue(freezes(helper, wearer), name + " should freeze water again");
            bench.equal(crusts(helper, wearer), level == 3, name + " making a crust on lava again");
        }
        fill(helper, false);
    }

    @GameTest
    public void frostWalkerStaysOffWaterAndLava(GameTestHelper helper) {
        fill(helper, false);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, MIDDLE.above());
        Mob horse = helper.spawnWithNoFreeWill(EntityTypes.HORSE, MIDDLE.above());
        run(helper, bench -> {
            checkFrostWalker(bench, husk, EquipmentSlot.FEET, Items.DIAMOND_BOOTS);
            checkFrostWalker(bench, horse, EquipmentSlot.BODY, Items.DIAMOND_HORSE_ARMOR);
        });
    }

    /** Nautilus armour can only have it from before 0.5.0, or from a command that asks nobody. */
    @GameTest
    public void frostWalkerDoesNothingOnANautilus(GameTestHelper helper) {
        fill(helper, false);
        Mob nautilus = helper.spawnWithNoFreeWill(EntityTypes.NAUTILUS, MIDDLE.above());
        run(helper, bench -> {
            for (int level = 1; level <= 3; level++) {
                String name = "Frost Walker " + level;
                nautilus.setItemSlot(EquipmentSlot.BODY, bench.item(Items.DIAMOND_HORSE_ARMOR, Enchantments.FROST_WALKER, level));
                bench.isTrue(freezes(helper, nautilus), name + " on horse armour should freeze water, whoever wears it");
                bench.equal(crusts(helper, nautilus), level == 3, name + " on horse armour making a crust on lava");

                ItemStack armor = bench.item(Items.DIAMOND_NAUTILUS_ARMOR, Enchantments.FROST_WALKER, level);
                nautilus.setItemSlot(EquipmentSlot.BODY, armor);
                bench.isTrue(!freezes(helper, nautilus), name + " on nautilus armour shouldn't freeze water");
                bench.isTrue(!crusts(helper, nautilus), name + " on nautilus armour shouldn't make a crust on lava");
                bench.equal(bench.level(armor, Enchantments.FROST_WALKER), level, "level the armour keeps");
            }
            fill(helper, false);
        });
    }

    @GameTest
    public void cursesAndClosedWorldsRefuse(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.VANISHING_CURSE, 1, Enchantments.KNOCKBACK, 1));
            ItemStack before = sword.copy();
            EnchantmentSwaps.requestOff(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.VANISHING_CURSE));
            EnchantmentSwaps.requestOff(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.LOOTING));
            Bench.with(Settings.DISABLE_ENCHANTMENTS, false, () ->
                    EnchantmentSwaps.requestOff(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.KNOCKBACK)));
            bench.isTrue(ItemStack.matches(sword, before), "the sword should be as it was");

            bench.isTrue(switchOff(bench, sword, Enchantments.KNOCKBACK), "Knockback should go off");
            Bench.with(values -> values.with(Settings.DISABLE_ENCHANTMENTS, false).with(Settings.SWAPPABLE_ENCHANTMENTS, false), () -> {
                bench.isTrue(!switchOn(bench, sword, Enchantments.KNOCKBACK), "with both settings off nothing should change");
                Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () ->
                        bench.isTrue(switchOn(bench, sword, Enchantments.KNOCKBACK), "with swapping on it should come back"));
            });
        });
    }

    @GameTest
    public void whatIsAlwaysOnCanOnlyBeSwapped(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
            ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 3, Enchantments.UNBREAKING, 2, Enchantments.MENDING, 1,
                    Enchantments.KNOCKBACK, 1));
            EnchantmentSwaps.rest(sword, Enchantments.SMITE, 2);
            ItemStack before = sword.copy();
            for (var key : Set.of(Enchantments.SHARPNESS, Enchantments.UNBREAKING, Enchantments.MENDING)) {
                EnchantmentSwaps.requestOff(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(key));
                bench.isTrue(!canChange(bench, sword, key), key + " shouldn't be on offer");
            }
            int slot = InventoryMenu.USE_ROW_SLOT_START + bench.player.getInventory().getSelectedSlot();
            EnchantmentSwaps.requestOff(bench.player, bench.player.inventoryMenu.containerId, slot, bench.enchantment(Enchantments.MENDING));
            bench.isTrue(ItemStack.matches(bench.player.getMainHandItem(), before), "the sword should be as it was");
            bench.isTrue(canChange(bench, sword, Enchantments.KNOCKBACK), "Knockback should still be on offer");

            EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.SMITE));
            bench.equal(state(bench, sword, Enchantments.SMITE), State.ON, "Smite");
            bench.equal(state(bench, sword, Enchantments.SHARPNESS), State.RESTING, "Sharpness, which Smite took over from");
        }));
    }

    @GameTest
    public void whatWasSwitchedOffBeforeItWasAlwaysOnComesBack(GameTestHelper helper) {
        run(helper, bench -> {
            String saved = """
                    {id: "minecraft:diamond_sword", count: 1, components: {
                    "minecraft:enchantments": {"minecraft:looting": 2},
                    "temper:resting_enchantments": {levels: {"minecraft:mending": 1, "minecraft:sharpness": 4},
                    switched_off: ["minecraft:mending", "minecraft:sharpness"]}}}""";
            ItemStack sword = bench.hold(load(bench, saved));
            bench.player.doTick();
            for (var key : Set.of(Enchantments.MENDING, Enchantments.SHARPNESS)) {
                bench.equal(state(bench, sword, key), State.OFF, key + " as it was saved");
                bench.isTrue(canChange(bench, sword, key), key + " should be on offer");
            }
            EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.MENDING));
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () ->
                    EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(Enchantments.SHARPNESS)));
            bench.equal(bench.level(sword, Enchantments.MENDING), 1, "Mending once it is on again");
            bench.equal(bench.level(sword, Enchantments.SHARPNESS), 4, "Sharpness once it is on again");
            bench.isTrue(!sword.has(TemperComponents.RESTING_ENCHANTMENTS), "nothing should be left behind");
            bench.isTrue(!switchOff(bench, sword, Enchantments.MENDING), "and then it should stay on");
        });
    }

    @GameTest
    public void theChooserPutsRivalsTogether(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack trident = bench.item(Items.TRIDENT, Enchantments.LOYALTY, 3, Enchantments.CHANNELING, 1, Enchantments.UNBREAKING, 3,
                    Enchantments.IMPALING, 5);
            EnchantmentSwaps.rest(trident, Enchantments.RIPTIDE, 2);
            var order = List.of(Enchantments.CHANNELING, Enchantments.RIPTIDE, Enchantments.LOYALTY, Enchantments.IMPALING, Enchantments.UNBREAKING);
            bench.equal(chooserOrder(bench, trident), order, "order in the chooser");
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> bench.isTrue(switchOn(bench, trident, Enchantments.RIPTIDE), "Riptide should go on"));
            bench.equal(chooserOrder(bench, trident), order, "order after a swap");
        });
    }

    private static List<ResourceKey<Enchantment>> chooserOrder(Bench bench, ItemStack stack) {
        return EnchantmentSwaps.rivalsTogether(EnchantmentSwaps.entries(stack, registries(bench))).stream()
                .map(entry -> entry.enchantment().unwrapKey().orElseThrow()).toList();
    }

    @GameTest
    public void twoThatExcludeEachOtherNeverBothWork(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
            ItemStack pickaxe = bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 2);
            EnchantmentSwaps.rest(pickaxe, Enchantments.SILK_TOUCH, 1);
            bench.isTrue(switchOff(bench, pickaxe, Enchantments.FORTUNE), "Fortune should go off");
            bench.isTrue(!pickaxe.isEnchanted(), "Silk Touch shouldn't wake by itself");
            bench.equal(state(bench, pickaxe, Enchantments.SILK_TOUCH), State.RESTING, "Silk Touch");

            bench.isTrue(switchOn(bench, pickaxe, Enchantments.SILK_TOUCH), "Silk Touch should go on");
            bench.equal(state(bench, pickaxe, Enchantments.FORTUNE), State.RESTING, "Fortune, whose place was taken");
            bench.isTrue(switchOn(bench, pickaxe, Enchantments.FORTUNE), "Fortune should go on");
            bench.equal(state(bench, pickaxe, Enchantments.SILK_TOUCH), State.RESTING, "Silk Touch at last");

            // A command that ignores what is on the item puts its rival on.
            bench.isTrue(switchOff(bench, pickaxe, Enchantments.FORTUNE), "Fortune should go off again");
            pickaxe.enchant(bench.enchantment(Enchantments.SILK_TOUCH), 1);
            bench.equal(bench.level(pickaxe, Enchantments.SILK_TOUCH), 1, "Silk Touch from a command");
            bench.equal(state(bench, pickaxe, Enchantments.FORTUNE), State.RESTING, "Fortune beside it");
        }));
    }

    @GameTest
    public void workplacesSeeWhatIsSwitchedOff(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> {
            bench.player.setGameMode(GameType.CREATIVE);
            ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 3, Enchantments.LOOTING, 1);
            bench.switchOffAsBefore(sword, Enchantments.SHARPNESS);
            TemperTableMenu table = WorkshopGameTests.openTable(bench, 20, true);
            table.getSlot(TemperTableMenu.ITEM_SLOT).set(sword.copy());
            bench.equal(WorkshopGameTests.status(bench, table, Enchantments.SMITE), Status.CONFLICTING, "Smite beside Sharpness that is off");
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> bench.isTrue(
                    WorkshopGameTests.status(bench, table, Enchantments.SMITE) != Status.CONFLICTING, "with swapping on it could go on at rest"));
            table.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.BOOK));
            bench.equal(WorkshopGameTests.status(bench, table, Enchantments.SHARPNESS), null, "Sharpness for a book, which only takes what is active");
            table.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.DIAMOND_SWORD));
            table.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
            bench.isTrue(!table.getSlot(TemperTableMenu.ITEM_SLOT).getItem().has(TemperComponents.RESTING_ENCHANTMENTS), "it should have left the first sword");
            bench.equal(bench.level(table.getSlot(TemperTableMenu.INGREDIENT_SLOT).getItem(), Enchantments.SHARPNESS), 3, "Sharpness on the other sword");

            bench.player.setGameMode(GameType.SURVIVAL);
            bench.player.setExperienceLevels(100);
            helper.setBlock(WORKPLACE, Blocks.ANVIL);
            AnvilMenu anvil = WorkshopGameTests.anvil(bench, sword.copy(), bench.item(Items.DIAMOND_SWORD, Enchantments.SMITE, 2, Enchantments.UNBREAKING, 1));
            ItemStack combined = bench.pickUp(anvil, 2);
            bench.equal(bench.level(combined, Enchantments.UNBREAKING), 1, "Unbreaking of the second sword");
            bench.equal(bench.level(combined, Enchantments.SMITE), 0, "Smite of the second sword");
            bench.equal(state(bench, combined, Enchantments.SHARPNESS), State.OFF, "Sharpness of the first sword");

            bench.player.setExperienceLevels(100);
            helper.setBlock(WORKPLACE, Blocks.ANVIL);
            combined = bench.pickUp(WorkshopGameTests.anvil(bench, sword.copy(), bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 4)), 2);
            bench.equal(bench.resting(combined, Enchantments.SHARPNESS), 4, "Sharpness of both");
            bench.equal(state(bench, combined, Enchantments.SHARPNESS), State.OFF, "Sharpness of both, still off");
        }));
    }

    @GameTest
    public void anUpgradeIsNoEasierWithSomethingOff(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 3,
                    Enchantments.SWEEPING_EDGE, 3, Enchantments.UNBREAKING, 5);
            bench.isTrue(Pinnacle.isReady(sword, registries(bench)), "the sword should be finished");
            bench.switchOffAsBefore(sword, Enchantments.LOOTING);
            bench.switchOffAsBefore(sword, Enchantments.SHARPNESS);
            bench.isTrue(Pinnacle.isReady(sword, registries(bench)), "it should still be, with two of them off");
            for (int attempt = 0; attempt < 20; attempt++) {
                ItemStack upgraded = sword.copy();
                Pinnacle.raise(upgraded, Optional.empty(), registries(bench), helper.getLevel().getRandom());
                bench.equal(bench.resting(upgraded, Enchantments.LOOTING), 3, "Looting, which an upgrade can't pick while it is off");
                bench.equal(bench.resting(upgraded, Enchantments.SHARPNESS), 5, "Sharpness, likewise");
            }

            ItemStack unfinished = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 2,
                    Enchantments.SWEEPING_EDGE, 3, Enchantments.UNBREAKING, 5);
            bench.switchOffAsBefore(unfinished, Enchantments.LOOTING);
            bench.isTrue(!Pinnacle.isReady(unfinished, registries(bench)), "Looting II should still be in the way while it is off");
        });
    }

    /** Resting enchantments as version 0.4.1 saved them, and what this one adds to them. */
    @GameTest
    public void restingEnchantmentsFromBeforeLoadUnchanged(GameTestHelper helper) {
        run(helper, bench -> {
            String saved = """
                    {id: "minecraft:diamond_pickaxe", count: 1, components: {
                    "minecraft:enchantments": {"minecraft:fortune": 2, "minecraft:efficiency": 3},
                    "temper:resting_enchantments": {levels: {"minecraft:silk_touch": 1}}}}""";
            var ops = registries(bench).createSerializationContext(NbtOps.INSTANCE);
            ItemStack pickaxe = load(bench, saved);
            bench.equal(RestingEnchantments.on(pickaxe), new RestingEnchantments(Map.of(Enchantments.SILK_TOUCH, 1), Set.of()), "what rests");
            bench.equal(ItemStack.CODEC.encodeStart(ops, pickaxe).getOrThrow().toString().contains("switched_off"), false, "saving something new for it");
            switchOff(bench, pickaxe, Enchantments.EFFICIENCY);
            ItemStack again = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, pickaxe).getOrThrow()).getOrThrow();
            bench.isTrue(ItemStack.matches(pickaxe, again), "it should be saved as it is");
            bench.equal(state(bench, again, Enchantments.EFFICIENCY), State.OFF, "Efficiency after saving");
        });
    }
}
