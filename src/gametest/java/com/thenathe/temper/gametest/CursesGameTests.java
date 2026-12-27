package com.thenathe.temper.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.thenathe.temper.ItemNames;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.durability.NeverWears;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRules.Problem;
import com.thenathe.temper.repair.FieldRepairKit;
import com.thenathe.temper.repair.MendingFromMaterial;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoice;
import com.thenathe.temper.table.TableChoices;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What each curse takes and gives, and how curses are found, bought and lifted. */
public class CursesGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);
    private static final List<CustomEnchantment> OWN = List.of(CustomEnchantments.BRITTLE, CustomEnchantments.WEIGHT, CustomEnchantments.HUNGER,
            CustomEnchantments.RECKLESSNESS, CustomEnchantments.REFUSAL, CustomEnchantments.VAMPIRIC);

    private static final ResourceKey<Enchantment> BRITTLE = CustomEnchantments.BRITTLE.key();
    private static final ResourceKey<Enchantment> REFUSAL = CustomEnchantments.REFUSAL.key();

    /** The wear after a thousand uses of a pickaxe made for the occasion. */
    private static int wear(Bench bench, Object... enchantments) {
        ItemStack pickaxe = bench.hold(bench.item(Items.NETHERITE_PICKAXE, enchantments));
        for (int i = 0; i < 1000; i++) {
            pickaxe.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
        }
        return pickaxe.getDamageValue();
    }

    private static void about(Bench bench, double actual, double expected, double leeway, String what) {
        bench.isTrue(Math.abs(actual - expected) <= leeway, what + ": expected about " + expected + ", was " + actual);
    }

    @GameTest
    public void cursesChangeWear(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(wear(bench, BRITTLE, 1), 2000, "wear with Brittle");
            bench.equal(wear(bench, BRITTLE, 1, Enchantments.UNBREAKING, 5) >= 1000, true, "Brittle should always take its share");
            about(bench, wear(bench, Enchantments.BINDING_CURSE, 1), 500, 80, "wear with Binding");
            about(bench, wear(bench, REFUSAL, 1), 500, 80, "wear with Refusal");
            about(bench, wear(bench, REFUSAL, 1, Enchantments.BINDING_CURSE, 1), 250, 70, "wear with both");
            Bench.with(Settings.CURSED_BARGAINS, false, () -> {
                bench.equal(wear(bench, BRITTLE, 1), 1000, "wear with Brittle, switched off");
                bench.equal(wear(bench, Enchantments.BINDING_CURSE, 1), 1000, "wear with Binding, switched off");
            });
            Bench.with(CustomEnchantments.REFUSAL.setting(), false, () -> bench.equal(wear(bench, REFUSAL, 1), 1000, "wear with Refusal, switched off"));
        }
        helper.succeed();
    }

    private static int progress(Bench bench, Object... curses) {
        ItemStack pickaxe = bench.hold(bench.item(Items.NETHERITE_PICKAXE, curses));
        EnchantmentHelper.updateEnchantments(pickaxe, levels -> levels.set(bench.enchantment(Enchantments.EFFICIENCY), 4));
        for (int i = 0; i < 400; i++) {
            pickaxe.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
        }
        bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 4, "level while progress is measured");
        return Bench.points(pickaxe, Enchantments.EFFICIENCY);
    }

    @GameTest
    public void someCursesTeachFaster(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(progress(bench), 400, "progress without a curse");
            bench.equal(progress(bench, BRITTLE, 1), 800, "progress with Brittle");
            about(bench, progress(bench, Enchantments.VANISHING_CURSE, 1), 500, 40, "progress with Vanishing");
            bench.equal(progress(bench, REFUSAL, 1), 400, "half the wear shouldn't slow progress");
            Bench.with(Settings.CURSED_BARGAINS, false, () -> bench.equal(progress(bench, BRITTLE, 1, Enchantments.VANISHING_CURSE, 1), 400, "progress, switched off"));
        }
        helper.succeed();
    }

    private static ItemStack worn(Bench bench, Item item, Object... enchantments) {
        ItemStack stack = bench.item(item, enchantments);
        stack.setDamageValue(200);
        return stack;
    }

    private static boolean mends(Bench bench, ItemStack stack) {
        bench.hold(stack);
        return EnchantmentHelper.getRandomItemWith(EnchantmentEffectComponents.REPAIR_WITH_XP, bench.player, ItemStack::isDamaged).isPresent();
    }

    @GameTest
    public void refusalRefusesEveryRepairUntilLifted(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.ANVIL);
        try (Bench bench = new Bench(helper)) {
            bench.player.setExperienceLevels(100);
            ItemStack sword = worn(bench, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 3, REFUSAL, 1);
            ItemStack plain = worn(bench, Items.DIAMOND_SWORD);
            ItemStack diamond = new ItemStack(Items.DIAMOND);
            for (boolean freeRepairs : List.of(true, false)) {
                Bench.with(Settings.MATERIAL_REPAIR, freeRepairs, () -> {
                    bench.isTrue(WorkshopGameTests.anvil(bench, sword.copy(), diamond.copy()).getSlot(2).getItem().isEmpty(), "an anvil with a diamond");
                    bench.isTrue(!WorkshopGameTests.anvil(bench, plain.copy(), diamond.copy()).getSlot(2).getItem().isEmpty(), "a sword without the curse");
                });
            }
            bench.isTrue(WorkshopGameTests.anvil(bench, sword.copy(), plain.copy()).getSlot(2).getItem().isEmpty(), "an anvil with a second sword");
            helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
            bench.isTrue(CurseCleanserGameTests.grindstone(bench, sword.copy(), plain.copy()).getSlot(2).getItem().isEmpty(), "a grindstone");
            bench.isTrue(CurseCleanserGameTests.grindstone(bench, plain.copy(), sword.copy()).getSlot(2).getItem().isEmpty(), "a grindstone, the other way round");
            CraftingInput crafting = CraftingInput.of(2, 1, List.of(sword.copy(), plain.copy()));
            bench.isTrue(!RepairItemRecipe.INSTANCE.matches(crafting, helper.getLevel()), "crafting two into one");
            Bench.with(Settings.MENDING, MendingMode.VANILLA, () -> {
                bench.isTrue(!mends(bench, worn(bench, Items.DIAMOND_SWORD, Enchantments.MENDING, 1, REFUSAL, 1)), "experience shouldn't go into it");
                bench.isTrue(mends(bench, worn(bench, Items.DIAMOND_SWORD, Enchantments.MENDING, 1)), "experience should go into one without the curse");
            });

            ItemStack broken = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 3, Enchantments.MENDING, 1, REFUSAL, 1);
            broken.setDamageValue(broken.getMaxDamage());
            bench.isTrue(Curses.refusesRepair(broken), "a broken one refuses too");
            for (ItemStack cursed : List.of(sword, broken)) {
                ItemStack cleansed = bench.pickUp(CurseCleanserGameTests.grindstone(bench, cursed.copy(), new ItemStack(Items.AMETHYST_SHARD)), 2);
                bench.equal(cleansed.getDamageValue(), cursed.getDamageValue(), "damage after lifting it");
                bench.equal(bench.level(cleansed, Enchantments.SHARPNESS), 3, "Sharpness after lifting it");
                bench.equal(CurseCleanserGameTests.count(bench, Items.ECHO_SHARD), 1, "echo shards");
                helper.setBlock(WORKPLACE, Blocks.ANVIL);
                bench.equal(bench.pickUp(WorkshopGameTests.anvil(bench, cleansed, diamond.copy()), 2).getDamageValue(), 0, "damage after a repair");
                helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
            }
        }
        helper.succeed();
    }

    private static void wear(Bench bench, Item helmet, Item chestplate, Item leggings, Item boots, CustomEnchantment curse) {
        bench.player.setItemSlot(EquipmentSlot.HEAD, bench.item(helmet, curse.key(), 1));
        bench.player.setItemSlot(EquipmentSlot.CHEST, bench.item(chestplate, curse.key(), 1));
        bench.player.setItemSlot(EquipmentSlot.LEGS, bench.item(leggings, curse.key(), 1));
        bench.player.setItemSlot(EquipmentSlot.FEET, bench.item(boots, curse.key(), 1));
        bench.player.doTick();
    }

    private static void undress(Bench bench) {
        bench.player.getInventory().clearContent();
        bench.player.doTick();
    }

    @GameTest
    public void armorCursesChangeTheWearer(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            undress(bench);
            double speed = bench.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            wear(bench, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS, CustomEnchantments.WEIGHT);
            about(bench, bench.player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.8, 0.0001, "speed in four pieces with Weight");
            about(bench, bench.player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.6, 0.0001, "knockback resistance in four pieces with Weight");
            bench.player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            bench.player.doTick();
            about(bench, bench.player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.45, 0.0001, "knockback resistance in three");
            Bench.with(CustomEnchantments.WEIGHT.setting(), false, () -> {
                bench.player.doTick();
                about(bench, bench.player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, 0.0001, "speed once Weight is switched off");
            });

            wear(bench, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS, CustomEnchantments.VAMPIRIC);
            bench.equal(bench.player.getMaxHealth(), 16.0F, "health in four Vampiric pieces");
            bench.isTrue(bench.player.getHealth() <= 16, "health should follow");
            bench.player.getItemBySlot(EquipmentSlot.HEAD).setDamageValue(1000);
            for (EquipmentSlot slot : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                bench.player.setItemSlot(slot, ItemStack.EMPTY);
            }
            bench.player.doTick();
            bench.equal(bench.player.getMaxHealth(), 20.0F, "health in a broken Vampiric helmet");

            undress(bench);
            double mining = bench.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
            ItemStack pickaxe = bench.hold(bench.item(Items.IRON_PICKAXE, CustomEnchantments.HUNGER.key(), 1));
            bench.player.doTick();
            about(bench, bench.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), mining * 1.25, 0.0001, "mining speed with Hunger");
            bench.player.setHealth(bench.player.getMaxHealth());
            bench.player.getFoodData().setFoodLevel(20);
            bench.player.getFoodData().setSaturation(5);
            for (int i = 0; i < 90; i++) {
                pickaxe.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
                bench.player.getFoodData().tick(bench.player);
            }
            bench.equal(bench.player.getFoodData().getSaturationLevel(), 3.0F, "saturation after 90 uses");
            undress(bench);
            about(bench, bench.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), mining, 0.0001, "mining speed with empty hands");
        }
        helper.succeed();
    }

    private static LivingEntity target(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 3));
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        cow.setHealth(200);
        return cow;
    }

    private static float lost(LivingEntity entity, Runnable blow) {
        entity.damageCooldownTime = 0;
        float before = entity.getHealth();
        blow.run();
        return before - entity.getHealth();
    }

    @GameTest
    public void recklessnessCutsBothWays(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            undress(bench);
            LivingEntity cow = target(helper);
            var level = helper.getLevel();
            var byPlayer = level.damageSources().playerAttack(bench.player);
            var byCow = level.damageSources().mobAttack(cow);
            bench.hold(new ItemStack(Items.IRON_SWORD));
            bench.equal(lost(cow, () -> cow.hurtServer(level, byPlayer, 8)), 8.0F, "damage dealt without the curse");
            bench.equal(lost(bench.player, () -> bench.player.hurtServer(level, byCow, 4)), 4.0F, "damage taken without the curse");

            ItemStack sword = bench.hold(bench.item(Items.IRON_SWORD, CustomEnchantments.RECKLESSNESS.key(), 1));
            bench.equal(lost(cow, () -> cow.hurtServer(level, byPlayer, 8)), 10.0F, "damage dealt with Recklessness");
            bench.equal(lost(bench.player, () -> bench.player.hurtServer(level, byCow, 4)), 5.0F, "damage taken with Recklessness");
            bench.equal(lost(cow, () -> cow.hurtServer(level, level.damageSources().thorns(bench.player), 8)), 8.0F, "Thorns has nothing to do with the sword");
            Bench.with(CustomEnchantments.RECKLESSNESS.setting(), false,
                    () -> bench.equal(lost(cow, () -> cow.hurtServer(level, byPlayer, 8)), 8.0F, "damage dealt, switched off"));

            ItemStack bow = bench.item(Items.BOW, CustomEnchantments.RECKLESSNESS.key(), 1);
            Arrow arrow = new Arrow(level, bench.player, new ItemStack(Items.ARROW), bow);
            bench.equal(lost(cow, () -> cow.hurtServer(level, level.damageSources().arrow(arrow, bench.player), 4)), 5.0F, "damage of an arrow from a reckless bow");
            cow.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void vampiricFeedsOnMeleeBlows(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            undress(bench);
            LivingEntity cow = target(helper);
            var level = helper.getLevel();
            wear(bench, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS, CustomEnchantments.VAMPIRIC);
            bench.player.setHealth(5);
            lost(cow, () -> cow.hurtServer(level, level.damageSources().playerAttack(bench.player), 8));
            bench.equal(bench.player.getHealth(), 7.0F, "health after a blow of 8");
            Arrow arrow = new Arrow(level, bench.player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            lost(cow, () -> cow.hurtServer(level, level.damageSources().arrow(arrow, bench.player), 8));
            lost(cow, () -> cow.hurtServer(level, level.damageSources().thorns(bench.player), 8));
            bench.equal(bench.player.getHealth(), 7.0F, "health after an arrow and Thorns");
            cow.setHealth(4);
            lost(cow, () -> cow.hurtServer(level, level.damageSources().playerAttack(bench.player), 100));
            bench.equal(bench.player.getHealth(), 8.0F, "health after killing something with 4 left");
        }
        helper.succeed();
    }

    private static int lying(Bench bench, Item item) {
        List<ItemEntity> found = bench.helper.getLevel().getEntitiesOfClass(ItemEntity.class, bench.player.getBoundingBox().inflate(6));
        int count = found.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        found.forEach(ItemEntity::discard);
        return count;
    }

    @GameTest
    public void boundArmorStaysOnThroughDeath(GameTestHelper helper) {
        // With Vanilla+ Features the rest goes into a grave, which VanillaPlusGameTests looks at.
        boolean graves = FabricLoader.getInstance().isModLoaded("vanilla_plus_features");
        try (Bench bench = new Bench(helper)) {
            ItemStack chestplate = worn(bench, Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 2, Enchantments.BINDING_CURSE, 1);
            bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate.copy());
            bench.player.setItemSlot(EquipmentSlot.HEAD, bench.item(Items.DIAMOND_HELMET, Enchantments.BINDING_CURSE, 1, Enchantments.VANISHING_CURSE, 1));
            bench.player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            bench.player.getInventory().setItem(5, bench.item(Items.IRON_CHESTPLATE, Enchantments.BINDING_CURSE, 1));
            bench.player.kill(helper.getLevel());
            bench.respawn();
            bench.isTrue(ItemStack.matches(bench.player.getItemBySlot(EquipmentSlot.CHEST), chestplate), "the bound chestplate should still be on as it was");
            bench.isTrue(bench.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "what vanishes should be gone");
            bench.equal(CurseCleanserGameTests.count(bench, Items.IRON_CHESTPLATE), 0, "bound pieces that weren't worn");
            if (!graves) {
                bench.equal(lying(bench, Items.DIAMOND_BOOTS), 1, "boots on the ground");
            }
            bench.equal(lying(bench, Items.DIAMOND_CHESTPLATE), 0, "second chestplates");

            Bench.with(Settings.CURSED_BARGAINS, false, () -> {
                bench.player.kill(helper.getLevel());
                bench.respawn();
                bench.isTrue(bench.player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "switched off, it should come off with the rest");
                if (!graves) {
                    bench.equal(lying(bench, Items.DIAMOND_CHESTPLATE), 1, "chestplates on the ground, switched off");
                }
            });
        }
        helper.succeed();
    }

    private static InteractionResult useOnGrindstone(Bench bench) {
        BlockPos pos = bench.helper.absolutePos(WORKPLACE);
        return UseBlockCallback.EVENT.invoker().interact(bench.player, bench.helper.getLevel(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest
    public void amethystFreesTheWearer(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
        try (Bench bench = new Bench(helper)) {
            bench.player.getInventory().clearContent();
            bench.player.setItemSlot(EquipmentSlot.HEAD, bench.item(Items.IRON_HELMET, Enchantments.BINDING_CURSE, 1, CustomEnchantments.WEIGHT.key(), 1));
            bench.player.setItemSlot(EquipmentSlot.LEGS, bench.item(Items.IRON_LEGGINGS, Enchantments.PROTECTION, 2, Enchantments.BINDING_CURSE, 1));
            bench.player.setItemSlot(EquipmentSlot.FEET, bench.item(Items.IRON_BOOTS, BRITTLE, 1));
            bench.hold(new ItemStack(Items.AMETHYST_SHARD, 3));
            Bench.with(Settings.CURSE_CLEANSER, false, () -> bench.equal(useOnGrindstone(bench), InteractionResult.PASS, "a click with the cleanser off"));

            bench.isTrue(useOnGrindstone(bench).consumesAction(), "the first click should count");
            bench.isTrue(!bench.player.getItemBySlot(EquipmentSlot.HEAD).isEnchanted(), "the helmet should be free of both curses");
            bench.equal(bench.level(bench.player.getItemBySlot(EquipmentSlot.LEGS), Enchantments.BINDING_CURSE), 1, "one shard frees one piece");
            bench.isTrue(useOnGrindstone(bench).consumesAction(), "the second click should count");
            ItemStack leggings = bench.player.getItemBySlot(EquipmentSlot.LEGS);
            bench.equal(bench.level(leggings, Enchantments.BINDING_CURSE), 0, "Binding on the leggings");
            bench.equal(bench.level(leggings, Enchantments.PROTECTION), 2, "Protection on the leggings");
            bench.equal(useOnGrindstone(bench), InteractionResult.PASS, "a click with nothing bound left");
            bench.equal(bench.level(bench.player.getItemBySlot(EquipmentSlot.FEET), BRITTLE), 1, "Brittle on boots that can be taken off");
            bench.equal(CurseCleanserGameTests.count(bench, Items.AMETHYST_SHARD), 1, "shards left");
            bench.equal(CurseCleanserGameTests.count(bench, Items.ECHO_SHARD), 2, "echo shards");
        }
        helper.succeed();
    }

    private static TableChoice row(Bench bench, TemperTableMenu menu, ResourceKey<Enchantment> key) {
        return TableChoices.find(menu.choices(), bench.enchantment(key)).orElseThrow();
    }

    private static Set<ResourceKey<Enchantment>> curses(ItemStack stack) {
        Set<ResourceKey<Enchantment>> curses = new HashSet<>();
        EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream().filter(enchantment -> enchantment.is(EnchantmentTags.CURSE))
                .forEach(curse -> curses.add(curse.unwrapKey().orElseThrow()));
        return curses;
    }

    @GameTest
    public void theTableSellsForACurse(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 10, false);
            bench.player.setExperienceLevels(10);
            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, 64));
            bench.isTrue(!menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON), "an empty table shouldn't bargain");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(new ItemStack(Items.BOOK));
            bench.isTrue(!menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON), "a book can't be bargained over");

            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_PICKAXE));
            int full = row(bench, menu, CustomEnchantments.AUTO_SMELT.key()).books();
            menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
            bench.isTrue(menu.isBargaining(), "the table should bargain now");
            bench.equal(row(bench, menu, CustomEnchantments.AUTO_SMELT.key()).books(), full / 2, "books for half the price");
            bench.equal(row(bench, menu, CustomEnchantments.AUTO_SMELT.key()).levels(), 3, "levels for half the price");
            bench.isTrue(menu.choices().stream().noneMatch(choice -> choice.enchantment().is(EnchantmentTags.CURSE)), "curses shouldn't be on the list");

            menu.choose(bench.player, bench.enchantment(Enchantments.EFFICIENCY));
            bench.isTrue(!menu.getSlot(0).getItem().isEnchanted(), "a player whose screen showed no curse shouldn't get one");
            menu.choose(bench.player, bench.enchantment(Enchantments.EFFICIENCY), true);
            ItemStack pickaxe = menu.getSlot(0).getItem();
            bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 1, "Efficiency after the bargain");
            bench.equal(curses(pickaxe).size(), 1, "curses after the bargain");
            bench.isTrue(!menu.isBargaining(), "one bargain at a time");
            bench.equal(bench.player.experienceLevel, 9, "levels left, as a bargain costs at least 1");

            menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
            menu.getSlot(0).setByPlayer(new ItemStack(Items.DIAMOND_SWORD));
            bench.isTrue(!menu.isBargaining(), "another item should start without a bargain");
            Bench.with(Settings.CURSED_BARGAINS, false,
                    () -> bench.isTrue(!menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON), "switched off, there should be no bargains"));

            Bench.with(Settings.CURSED_PRICE_PERCENT, 0, () -> {
                menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
                bench.equal(row(bench, menu, Enchantments.SHARPNESS).levels(), 0, "levels at 0%");
                menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS), true);
                bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.SHARPNESS), 1, "Sharpness after a free bargain");
                bench.equal(curses(menu.getSlot(0).getItem()).size(), 1, "curses after a free bargain");
                bench.equal(bench.player.experienceLevel, 9, "levels left after a free bargain");
            });

            Set<ResourceKey<Enchantment>> seen = new HashSet<>();
            for (int i = 0; i < 300; i++) {
                ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
                CurseBargain.seal(chestplate, helper.getLevel().registryAccess(), bench.player.getRandom());
                seen.addAll(curses(chestplate));
            }
            bench.equal(seen, Set.of(Enchantments.BINDING_CURSE, Enchantments.VANISHING_CURSE, BRITTLE, REFUSAL,
                    CustomEnchantments.WEIGHT.key(), CustomEnchantments.VAMPIRIC.key()), "curses for a chestplate");
        }
        helper.succeed();
    }

    @GameTest
    public void aBargainCostsAtLeastALevel(GameTestHelper helper) {
        for (int full = 1; full <= 10; full++) {
            helper.assertValueEqual(CurseBargain.price(full), Math.max(1, full / 2), "price of a bargain on something for " + full);
        }
        helper.assertValueEqual(CurseBargain.price(0), 0, "price of a bargain on something free");
        Bench.with(Settings.CURSED_PRICE_PERCENT, 1, () -> helper.assertValueEqual(CurseBargain.price(10), 1, "price at 1%"));
        Bench.with(Settings.CURSED_PRICE_PERCENT, 0, () -> helper.assertValueEqual(CurseBargain.price(10), 0, "price at 0%"));
        Bench.with(Settings.CURSED_PRICE_PERCENT, 100, () -> helper.assertValueEqual(CurseBargain.price(10), 10, "price at 100%"));
        helper.succeed();
    }

    /** As the game would read it from a world last played with Temper 0.4.1 or older. */
    private static ItemStack markedByAnOlderVersion(Bench bench, String item, String curse) {
        try {
            var tag = TagParser.parseCompoundFully("{id:\"" + item + "\",count:1,components:{\"minecraft:enchantments\":{\"" + curse
                    + "\":1,\"minecraft:unbreaking\":2},\"minecraft:repair_cost\":3,\"temper:bargained_curse\":{}}}");
            return ItemStack.CODEC.parse(bench.helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow();
        } catch (CommandSyntaxException impossible) {
            throw new AssertionError(impossible);
        }
    }

    @GameTest
    public void everyCurseLeavesAnEchoShard(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
        try (Bench bench = new Bench(helper)) {
            ItemStack bargained = new ItemStack(Items.IRON_SWORD);
            CurseBargain.seal(bargained, helper.getLevel().registryAccess(), bench.player.getRandom());
            bench.equal(curses(bargained).size(), 1, "curses from a bargain");
            bench.isTrue(!bargained.has(TemperComponents.BARGAINED_CURSE), "a bargain shouldn't leave its old mark any more");
            ItemStack cleansed = bench.pickUp(CurseCleanserGameTests.grindstone(bench, bargained, new ItemStack(Items.AMETHYST_SHARD)), 2);
            bench.isTrue(cleansed.is(Items.IRON_SWORD) && cleansed.getComponentsPatch().isEmpty(), "the sword should be as new: " + cleansed.getComponentsPatch());
            bench.equal(CurseCleanserGameTests.count(bench, Items.ECHO_SHARD), 1, "echo shards for a bargained curse");

            ItemStack marked = markedByAnOlderVersion(bench, "minecraft:iron_sword", "minecraft:vanishing_curse");
            bench.isTrue(marked.has(TemperComponents.BARGAINED_CURSE), "the old mark should still be read");
            bench.equal(bench.level(marked, Enchantments.VANISHING_CURSE), 1, "Curse of Vanishing on the old sword");
            cleansed = bench.pickUp(CurseCleanserGameTests.grindstone(bench, marked, new ItemStack(Items.AMETHYST_SHARD)), 2);
            ItemStack expected = bench.item(Items.IRON_SWORD, Enchantments.UNBREAKING, 2);
            expected.set(DataComponents.REPAIR_COST, 3);
            bench.isTrue(ItemStack.matches(cleansed, expected), "only the curse and the mark should go: " + cleansed.getComponentsPatch());
            bench.equal(CurseCleanserGameTests.count(bench, Items.ECHO_SHARD), 1, "echo shards for a curse with the old mark");

            bench.player.getInventory().clearContent();
            bench.player.setItemSlot(EquipmentSlot.HEAD, markedByAnOlderVersion(bench, "minecraft:iron_helmet", "minecraft:binding_curse"));
            bench.hold(new ItemStack(Items.AMETHYST_SHARD));
            bench.isTrue(useOnGrindstone(bench).consumesAction(), "a click with an old helmet on should count");
            ItemStack helmet = bench.player.getItemBySlot(EquipmentSlot.HEAD);
            bench.isTrue(curses(helmet).isEmpty() && bench.level(helmet, Enchantments.UNBREAKING) == 2, "only the curse should go: " + helmet.getComponentsPatch());
            bench.isTrue(!helmet.has(TemperComponents.BARGAINED_CURSE), "the mark should go with the curse");
            bench.equal(CurseCleanserGameTests.count(bench, Items.ECHO_SHARD), 1, "echo shards for a worn piece with the old mark");
            bench.equal(CurseCleanserGameTests.count(bench, Items.AMETHYST_SHARD), 0, "amethyst left");
        }
        helper.succeed();
    }

    @GameTest
    public void lootIsCursedNowAndThen(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        var lookup = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var ordinary = EnchantRandomlyFunction.randomApplicableEnchantment(lookup).build();
        var traded = EnchantRandomlyFunction.randomEnchantment().withOneOf(lookup.getOrThrow(EnchantmentTags.ON_TRADED_EQUIPMENT)).build();
        try (Bench bench = new Bench(helper)) {
            int rounds = 2000;
            int cursed = 0;
            Set<ResourceKey<Enchantment>> seen = new HashSet<>();
            for (int i = 0; i < rounds; i++) {
                ItemStack sword = ordinary.apply(new ItemStack(Items.IRON_SWORD), new LootContext.Builder(params).create(Optional.empty()));
                cursed += curses(sword).isEmpty() ? 0 : 1;
                seen.addAll(curses(sword));
            }
            bench.isTrue(cursed > 0 && cursed < rounds / 5, "curses on ordinary loot: " + cursed + " of " + rounds);
            bench.equal(seen, Set.of(Enchantments.VANISHING_CURSE, BRITTLE, REFUSAL, CustomEnchantments.RECKLESSNESS.key()), "curses found on swords");

            Bench.with(Settings.CURSED_LOOT_PERCENT, 100, () -> {
                for (int i = 0; i < 200; i++) {
                    ItemStack best = ordinary.apply(new ItemStack(Items.DIAMOND_CHESTPLATE), new LootContext.Builder(params).create(Optional.empty()));
                    bench.equal(curses(best).size(), 1, "curses on the best loot");
                    best.getEnchantments().entrySet().stream()
                            .filter(entry -> entry.getKey().value().getMaxLevel() > 1 && !entry.getKey().is(Enchantments.MENDING))
                            .forEach(entry -> bench.isTrue(entry.getIntValue() > 1 && entry.getIntValue() <= entry.getKey().value().getMaxLevel(),
                                    "level of " + entry.getKey().getRegisteredName() + ": " + entry.getIntValue()));
                    ItemStack sold = traded.apply(new ItemStack(Items.DIAMOND_CHESTPLATE), new LootContext.Builder(params).create(Optional.empty()));
                    bench.isTrue(curses(sold).isEmpty(), "traders shouldn't sell cursed gear");
                }
            });
            Bench.with(Settings.CURSED_BARGAINS, false, () -> {
                for (int i = 0; i < 500; i++) {
                    ItemStack best = ordinary.apply(new ItemStack(Items.DIAMOND_CHESTPLATE), new LootContext.Builder(params).create(Optional.empty()));
                    bench.isTrue(OWN.stream().noneMatch(curse -> bench.level(best, curse.key()) > 0), "switched off, Temper's curses shouldn't be found");
                }
            });
        }
        helper.succeed();
    }

    private static boolean isRed(ItemStack stack) {
        Component name = ItemNames.mark(stack, Component.literal("Item"));
        return TextColor.fromLegacyFormat(ChatFormatting.RED).equals(name.getStyle().getColor());
    }

    @GameTest
    public void cursedNamesAreRed(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 6, REFUSAL, 1);
            bench.isTrue(isRed(sword), "a cursed name, even with an upgrade");
            bench.isTrue(!sword.has(DataComponents.CUSTOM_NAME), "nothing should be stored");
            bench.isTrue(!isRed(bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 6)), "one without a curse");
            Bench.with(Settings.CURSED_NAMES_RED, false, () -> bench.isTrue(!isRed(sword), "red names switched off"));
            Bench.with(CustomEnchantments.REFUSAL.setting(), false, () -> bench.isTrue(!isRed(sword), "a curse that is switched off"));
            Bench.with(Settings.CURSED_BARGAINS, false,
                    () -> bench.isTrue(!isRed(bench.item(Items.IRON_SWORD, Enchantments.VANISHING_CURSE, 1)), "the game's own curse without bargains"));
        }
        helper.succeed();
    }

    @GameTest
    public void otherRulesHoldOnCursedItems(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
        try (Bench bench = new Bench(helper)) {
            var registries = helper.getLevel().registryAccess();
            for (CustomEnchantment curse : OWN) {
                Holder<Enchantment> enchantment = bench.enchantment(curse.key());
                ItemStack item = new ItemStack(enchantment.value().getSupportedItems().get(0));
                item.enchant(enchantment, 1);
                bench.equal(Pinnacle.judge(item, registries).orElseThrow().problem(), Problem.CURSED, "an upgrade with " + curse.key().identifier());
                ItemStack cleansed = bench.pickUp(CurseCleanserGameTests.grindstone(bench, item, new ItemStack(Items.AMETHYST_SHARD)), 2);
                bench.isTrue(!cleansed.isEmpty() && !cleansed.isEnchanted(), "the cleanser should lift " + curse.key().identifier());
            }
            bench.isTrue(!Enchantment.areCompatible(bench.enchantment(BRITTLE), bench.enchantment(REFUSAL)), "Brittle and Refusal undo each other");

            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
                ItemStack pickaxe = bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 2, REFUSAL, 1, Enchantments.MENDING, 1);
                EnchantmentSwaps.rest(pickaxe, Enchantments.SILK_TOUCH, 1);
                bench.isTrue(EnchantmentSwaps.activate(pickaxe, bench.enchantment(Enchantments.SILK_TOUCH), registries), "a cursed item should still swap");
                bench.equal(bench.level(pickaxe, REFUSAL), 1, "Refusal after swapping");
                bench.equal(bench.resting(pickaxe, Enchantments.FORTUNE), 2, "Fortune at rest");
                pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
                bench.hold(pickaxe);
                for (int i = 0; i < 50; i++) {
                    pickaxe.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
                }
                if (BrokenItems.staysWhenBroken(pickaxe)) {
                    bench.isTrue(BrokenItems.isBroken(pickaxe), "it should be broken, but still there");
                    ItemStack cleansed = bench.pickUp(CurseCleanserGameTests.grindstone(bench, pickaxe.copy(), new ItemStack(Items.AMETHYST_SHARD)), 2);
                    bench.equal(bench.resting(cleansed, Enchantments.FORTUNE), 2, "Fortune at rest after lifting the curse");
                }
            });
        }
        helper.succeed();
    }

    /** The repairs that need no workplace, and the one that comes with Unbreaking V. */
    @GameTest
    public void refusalRefusesRepairsOnTheWay(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (boolean cursed : List.of(true, false)) {
                String what = cursed ? " with Refusal" : " without it";
                Supplier<ItemStack> sword = () -> cursed ? worn(bench, Items.DIAMOND_SWORD, Enchantments.MENDING, 1, REFUSAL, 1)
                        : worn(bench, Items.DIAMOND_SWORD, Enchantments.MENDING, 1);
                bench.player.getInventory().clearContent();
                bench.player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 9));

                ItemStack byKit = sword.get();
                bench.player.setItemSlot(EquipmentSlot.OFFHAND, byKit);
                RepairGameTests.useKit(bench, bench.hold(new ItemStack(FieldRepairKit.ITEM)), InteractionHand.MAIN_HAND);
                bench.equal(byKit.getDamageValue() == 200, cursed, "a kit leaves a sword alone" + what);
                bench.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);

                ItemStack byMaterial = bench.hold(sword.get());
                byMaterial.setDamageValue(byMaterial.getMaxDamage());
                Bench.with(values -> values.with(Settings.MENDING_FROM_MATERIAL, true).with(Settings.MENDING, MendingMode.KEEPS),
                        () -> MendingFromMaterial.repairEquipment(bench.player));
                bench.equal(byMaterial.getDamageValue() > 0, cursed, "carried diamonds leave a sword alone" + what);

                ItemStack byClick = bench.hold(sword.get());
                bench.player.giveExperiencePoints(50);
                Bench.with(Settings.MENDING, MendingMode.VANILLA, () -> RepairGameTests.useSneaking(bench));
                bench.equal(byClick.getDamageValue() == 200, cursed, "experience leaves a sword alone" + what);

                ItemStack finished = sword.get();
                finished.enchant(bench.enchantment(Enchantments.UNBREAKING), 5);
                NeverWears.repairFully(finished);
                bench.equal(finished.getDamageValue() == 200, cursed, "Unbreaking V leaves a sword alone" + what);
            }
        }
        helper.succeed();
    }

    @GameTest
    public void brittleWearsWhateverUnbreakingSays(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack pickaxe = bench.hold(bench.item(Items.DIAMOND_PICKAXE, Enchantments.UNBREAKING, 5, BRITTLE, 1));
            for (int i = 0; i < 200; i++) {
                pickaxe.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
            }
            int damage = pickaxe.getDamageValue();
            bench.isTrue(damage > 0, "a brittle pickaxe should wear");
            NeverWears.repairFully(pickaxe);
            bench.equal(pickaxe.getDamageValue(), damage, "damage, which Unbreaking V leaves");
        }
        helper.succeed();
    }

    @GameTest
    public void brittleAndRefusalNeverWorkTogether(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (CustomEnchantment off : List.of(CustomEnchantments.BRITTLE, CustomEnchantments.REFUSAL)) {
                Bench.with(off.setting(), false, () -> bench.isTrue(!Enchantment.areCompatible(bench.enchantment(BRITTLE), bench.enchantment(REFUSAL)),
                        "they shouldn't share an item while " + off.key().identifier() + " is switched off"));
            }

            // Grindstones and crafting grids join the curses of two items without asking which go together.
            CraftingInput input = CraftingInput.of(2, 1, List.of(worn(bench, Items.DIAMOND_PICKAXE, BRITTLE, 1), worn(bench, Items.DIAMOND_PICKAXE, REFUSAL, 1)));
            ItemStack[] joined = new ItemStack[1];
            Bench.with(CustomEnchantments.REFUSAL.setting(), false, () -> joined[0] = RepairItemRecipe.INSTANCE.assemble(input));
            bench.equal(bench.level(joined[0], BRITTLE), 1, "Brittle on the joined pickaxe");
            bench.equal(bench.level(joined[0], REFUSAL), 1, "Refusal on the joined pickaxe");
            bench.isTrue(Curses.isBrittle(joined[0]), "Brittle should work on it");
            bench.isTrue(!Curses.refusesRepair(joined[0]), "Refusal shouldn't as well");
        }
        helper.succeed();
    }
}
