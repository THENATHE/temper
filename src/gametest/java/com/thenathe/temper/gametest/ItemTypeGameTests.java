package com.thenathe.temper.gametest;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.leveling.AnimalArmorProgress;
import com.thenathe.temper.leveling.ProgressSource;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.repair.RepairTable;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Enchantments on items the game keeps them from, and what Feather Falling, Loyalty and Impaling do besides. */
public class ItemTypeGameTests {
    private static final BlockPos GROUND = new BlockPos(3, 1, 3);

    private static void land(GameTestHelper helper, Entity entity) {
        BlockPos ground = helper.absolutePos(GROUND);
        // A fall from this high always tramples.
        Blocks.FARMLAND.fallOn(helper.getLevel(), helper.getLevel().getBlockState(ground), ground, entity, 3.0);
    }

    @GameTest
    public void featherFallingSparesFarmland(GameTestHelper helper) {
        helper.setBlock(GROUND, Blocks.FARMLAND);
        try (Bench bench = new Bench(helper)) {
            bench.player.setItemSlot(EquipmentSlot.FEET, bench.item(Items.IRON_BOOTS, Enchantments.FEATHER_FALLING, 1));
            land(helper, bench.player);
            helper.assertBlockPresent(Blocks.FARMLAND, GROUND);
            Bench.with(Settings.FEATHER_FALLING_SPARES_FARMLAND, false, () -> land(helper, bench.player));
            helper.assertBlockPresent(Blocks.DIRT, GROUND);
            helper.setBlock(GROUND, Blocks.FARMLAND);
            bench.player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            land(helper, bench.player);
            helper.assertBlockPresent(Blocks.DIRT, GROUND);
        }
        helper.succeed();
    }

    @GameTest
    public void theTableOffersWhatEachKindOfItemTakes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setGameMode(GameType.CREATIVE);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            menu.getSlot(0).set(bench.item(Items.MACE, Enchantments.DENSITY, 1));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.LOOTING), Status.READY, "Looting for a mace");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.KNOCKBACK), Status.READY, "Knockback for a mace");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SWEEPING_EDGE), null, "Sweeping Edge for a mace");
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () ->
                    bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS), Status.CONFLICTING, "Sharpness beside Density"));
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () ->
                    bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS), Status.READY, "Sharpness to rest beside Density"));
            Bench.with(Settings.SWORD_ENCHANTMENTS_ON_MACES, false, () ->
                    bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS), null, "Sharpness for a mace, switched off"));

            menu.getSlot(0).set(new ItemStack(Items.IRON_SPEAR));
            for (var key : List.of(Enchantments.SHARPNESS, Enchantments.LOOTING, Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT)) {
                bench.equal(WorkshopGameTests.status(bench, menu, key), Status.READY, key.identifier() + " for a spear");
            }
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SWEEPING_EDGE), null, "Sweeping Edge for a spear");

            menu.getSlot(0).set(new ItemStack(Items.CROSSBOW));
            for (var key : List.of(Enchantments.POWER, Enchantments.PUNCH, Enchantments.FLAME, Enchantments.INFINITY)) {
                bench.equal(WorkshopGameTests.status(bench, menu, key), Status.READY, key.identifier() + " for a crossbow");
            }
            menu.getSlot(0).set(new ItemStack(Items.BOW));
            for (var key : List.of(Enchantments.PIERCING, Enchantments.MULTISHOT, Enchantments.QUICK_CHARGE)) {
                bench.equal(WorkshopGameTests.status(bench, menu, key), Status.READY, key.identifier() + " for a bow");
                Bench.with(Settings.SHARED_RANGED_ENCHANTMENTS, false, () ->
                        bench.equal(WorkshopGameTests.status(bench, menu, key), null, key.identifier() + " for a bow, switched off"));
            }

            for (Item armor : List.of(Items.DIAMOND_HORSE_ARMOR, Items.WOLF_ARMOR, Items.IRON_NAUTILUS_ARMOR)) {
                menu.getSlot(0).set(new ItemStack(armor));
                for (var key : List.of(Enchantments.PROTECTION, Enchantments.FIRE_PROTECTION, Enchantments.BLAST_PROTECTION,
                        Enchantments.PROJECTILE_PROTECTION, Enchantments.FEATHER_FALLING, Enchantments.SOUL_SPEED, Enchantments.DEPTH_STRIDER,
                        Enchantments.THORNS)) {
                    bench.equal(WorkshopGameTests.status(bench, menu, key), Status.READY, key.identifier() + " for " + armor);
                }
                bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.FROST_WALKER), armor == Items.IRON_NAUTILUS_ARMOR ? null : Status.READY,
                        "Frost Walker for " + armor);
                for (var key : List.of(Enchantments.RESPIRATION, Enchantments.UNBREAKING, Enchantments.MENDING)) {
                    bench.equal(WorkshopGameTests.status(bench, menu, key), null, key.identifier() + " for " + armor);
                }
            }
        }
        helper.succeed();
    }

    @GameTest
    public void nautilusArmorNeverGetsFrostWalker(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.ANVIL);
        try (Bench bench = new Bench(helper)) {
            bench.player.setExperienceLevels(100);
            Bench.with(Settings.ANVILS_REFUSE_BOOKS, false, () -> {
                ItemStack book = bench.item(Items.ENCHANTED_BOOK, Enchantments.FROST_WALKER, 1);
                for (Item armor : List.of(Items.DIAMOND_HORSE_ARMOR, Items.WOLF_ARMOR)) {
                    ItemStack result = WorkshopGameTests.anvil(bench, new ItemStack(armor), book.copy()).getSlot(2).getItem();
                    bench.equal(bench.level(result, Enchantments.FROST_WALKER), 1, "Frost Walker from a book in an anvil on " + armor);
                }
                for (Item armor : List.of(Items.COPPER_NAUTILUS_ARMOR, Items.IRON_NAUTILUS_ARMOR, Items.GOLDEN_NAUTILUS_ARMOR,
                        Items.DIAMOND_NAUTILUS_ARMOR, Items.NETHERITE_NAUTILUS_ARMOR)) {
                    bench.isTrue(WorkshopGameTests.anvil(bench, new ItemStack(armor), book.copy()).getSlot(2).getItem().isEmpty(),
                            "an anvil shouldn't put Frost Walker on " + armor);
                    ItemStack soulSpeed = bench.item(Items.ENCHANTED_BOOK, Enchantments.SOUL_SPEED, 1);
                    bench.isTrue(!WorkshopGameTests.anvil(bench, new ItemStack(armor), soulSpeed).getSlot(2).getItem().isEmpty(), "but Soul Speed on " + armor);
                }
            });
        }
        helper.succeed();
    }

    @GameTest
    public void maceCallsSharpnessBlunted(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var sharpness = bench.enchantment(Enchantments.SHARPNESS);
            ItemStack mace = bench.item(Items.MACE, Enchantments.SHARPNESS, 3);
            bench.equal(EnchantmentNames.of(mace, sharpness).getString(), "Blunted", "Sharpness on a mace");
            bench.equal(EnchantmentNames.of(new ItemStack(Items.IRON_SWORD), sharpness).getString(), "Sharpness", "Sharpness on a sword");
            bench.equal(EnchantmentNames.of(new ItemStack(Items.ENCHANTED_BOOK), sharpness).getString(), "Sharpness", "Sharpness on a book");
            bench.equal(bench.level(mace, Enchantments.SHARPNESS), 3, "the enchantment on the mace");
            Bench.with(Settings.BLUNTED_MACES, false,
                    () -> bench.equal(EnchantmentNames.of(mace, sharpness).getString(), "Sharpness", "on a mace, switched off"));
        }
        helper.succeed();
    }

    @GameTest
    public void finishedItemsNeedNoneOfTheNewEnchantments(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> {
                var registries = helper.getLevel().registryAccess();
                ItemStack mace = bench.item(Items.MACE, Enchantments.DENSITY, 5, Enchantments.WIND_BURST, 3, Enchantments.UNBREAKING, 5);
                bench.isTrue(Pinnacle.isReady(mace, registries), "a mace without Looting should be finished");
                ItemStack bow = bench.item(Items.BOW, Enchantments.POWER, 5, Enchantments.FLAME, 1, Enchantments.INFINITY, 1, Enchantments.UNBREAKING, 5);
                bench.isTrue(Pinnacle.isReady(bow, registries), "a bow without Quick Charge should be finished");
                ItemStack crossbow = bench.item(Items.CROSSBOW, Enchantments.PIERCING, 4, Enchantments.QUICK_CHARGE, 3, Enchantments.UNBREAKING, 5);
                bench.isTrue(Pinnacle.isReady(crossbow, registries), "a crossbow without Power should be finished");
                EnchantmentHelper.updateEnchantments(crossbow, levels -> levels.set(bench.enchantment(Enchantments.POWER), 5));
                bench.isTrue(Pinnacle.isReady(crossbow, registries), "a crossbow with Power should be finished too");
            });
        }
        helper.succeed();
    }

    /** Draws the held bow for {@code ticks}, lets go and collects the arrows. */
    private static List<Arrow> shootBow(Bench bench, ItemStack bow, int ticks) {
        bench.hold(bow);
        bench.player.setXRot(-90);
        bow.releaseUsing(bench.helper.getLevel(), bench.player, bow.getUseDuration(bench.player) - ticks);
        return collectArrows(bench);
    }

    private static List<Arrow> collectArrows(Bench bench) {
        List<Arrow> arrows = bench.helper.getLevel().getEntitiesOfClass(Arrow.class, new AABB(bench.player.blockPosition()).inflate(4));
        arrows.forEach(Entity::discard);
        return arrows;
    }

    @GameTest
    public void crossbowEnchantmentsWorkOnBows(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 64));
            bench.equal(shootBow(bench, bench.item(Items.BOW, Enchantments.MULTISHOT, 1), 20).size(), 3, "arrows from Multishot");
            bench.equal(bench.player.getOffhandItem().getCount(), 63, "arrows left after Multishot");
            bench.equal((int) shootBow(bench, bench.item(Items.BOW, Enchantments.PIERCING, 3), 20).getFirst().getPierceLevel(), 3, "piercing of the arrow");

            bench.isTrue(!shootBow(bench, new ItemStack(Items.BOW), 8).getFirst().isCritArrow(), "a plain bow shouldn't be drawn after 8 ticks");
            ItemStack quick = bench.item(Items.BOW, Enchantments.QUICK_CHARGE, 3);
            bench.isTrue(shootBow(bench, quick, 8).getFirst().isCritArrow(), "Quick Charge III should draw a bow in 8 ticks");
            Bench.with(Settings.SHARED_RANGED_ENCHANTMENTS, false,
                    () -> bench.isTrue(!shootBow(bench, quick, 8).getFirst().isCritArrow(), "Quick Charge should do nothing while switched off"));
        }
        helper.succeed();
    }

    @GameTest
    public void bowEnchantmentsWorkOnCrossbows(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 64));
            ItemStack crossbow = bench.hold(bench.item(Items.CROSSBOW, Enchantments.POWER, 5, Enchantments.PUNCH, 2, Enchantments.FLAME, 1,
                    Enchantments.INFINITY, 1));
            bench.player.startUsingItem(InteractionHand.MAIN_HAND);
            crossbow.onUseTick(helper.getLevel(), bench.player, crossbow.getUseDuration(bench.player) - 25);
            bench.player.stopUsingItem();
            bench.isTrue(!crossbow.get(DataComponents.CHARGED_PROJECTILES).isEmpty(), "the crossbow should be loaded");
            bench.equal(bench.player.getOffhandItem().getCount(), 64, "arrows left with Infinity");

            bench.player.setXRot(-90);
            crossbow.use(helper.getLevel(), bench.player, InteractionHand.MAIN_HAND);
            Arrow arrow = collectArrows(bench).getFirst();
            bench.equal(arrow.pickup, AbstractArrow.Pickup.CREATIVE_ONLY, "who can pick the arrow up");
            bench.isTrue(arrow.getRemainingFireTicks() > 0, "Flame should set the arrow alight");

            LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, GROUND);
            DamageSource source = helper.getLevel().damageSources().arrow(arrow, bench.player);
            bench.equal(EnchantmentHelper.modifyDamage(helper.getLevel(), arrow.getWeaponItem(), cow, source, 2.0F), 5.0F, "damage with Power V");
            bench.equal(EnchantmentHelper.modifyKnockback(helper.getLevel(), arrow.getWeaponItem(), cow, source, 0.0F), 2.0F, "Punch II");
        }
        helper.succeed();
    }

    private static ThrownTrident throwTrident(Bench bench, InteractionHand hand, ItemStack trident) {
        bench.player.setItemInHand(hand, trident);
        bench.player.startUsingItem(hand);
        trident.releaseUsing(bench.helper.getLevel(), bench.player, trident.getUseDuration(bench.player) - 20);
        bench.player.stopUsingItem();
        return bench.helper.getLevel().getEntitiesOfClass(ThrownTrident.class, new AABB(bench.player.blockPosition()).inflate(4)).getFirst();
    }

    private static void comeBack(Bench bench, ThrownTrident trident) {
        trident.setNoPhysics(true);
        trident.playerTouch(bench.player);
    }

    @GameTest
    public void tridentReturnsToWhereItWasThrownFrom(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Inventory inventory = bench.player.getInventory();
            inventory.setSelectedSlot(4);
            ThrownTrident trident = throwTrident(bench, InteractionHand.MAIN_HAND, bench.item(Items.TRIDENT, Enchantments.LOYALTY, 3));
            inventory.setSelectedSlot(0);
            comeBack(bench, trident);
            bench.isTrue(inventory.getItem(4).is(Items.TRIDENT), "the trident should be back in slot 4");
            bench.isTrue(trident.isRemoved(), "the thrown trident should be gone");
            inventory.clearContent();

            comeBack(bench, throwTrident(bench, InteractionHand.OFF_HAND, bench.item(Items.TRIDENT, Enchantments.LOYALTY, 1)));
            bench.isTrue(bench.player.getOffhandItem().is(Items.TRIDENT), "the trident should be back in the off hand");
            inventory.clearContent();

            inventory.setSelectedSlot(4);
            trident = throwTrident(bench, InteractionHand.MAIN_HAND, bench.item(Items.TRIDENT, Enchantments.LOYALTY, 1));
            inventory.setItem(4, new ItemStack(Items.STICK));
            comeBack(bench, trident);
            bench.isTrue(inventory.getItem(4).is(Items.STICK), "what lies in the slot should stay there");
            bench.isTrue(inventory.getItem(0).is(Items.TRIDENT), "the trident should go to the first free slot");
        }
        helper.succeed();
    }

    @GameTest
    public void aReturnIntoTheOnlyFreeSlotCounts(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PROGRESS_SOURCE, ProgressSource.DEEDS, () -> {
                Inventory inventory = bench.player.getInventory();
                for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                    inventory.setItem(slot, new ItemStack(Items.STICK, 64));
                }
                ThrownTrident trident = throwTrident(bench, InteractionHand.OFF_HAND, bench.item(Items.TRIDENT, Enchantments.LOYALTY, 1));
                comeBack(bench, trident);
                ItemStack returned = bench.player.getOffhandItem();
                bench.isTrue(returned.is(Items.TRIDENT), "the trident should be back in the off hand");
                int earned = Bench.points(returned, Enchantments.LOYALTY);
                bench.isTrue(earned > 0, "Loyalty should learn from it");

                trident = throwTrident(bench, InteractionHand.OFF_HAND, returned);
                bench.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                int before = Bench.points(trident.getWeaponItem(), Enchantments.LOYALTY);
                comeBack(bench, trident);
                comeBack(bench, trident);
                bench.isTrue(!trident.isRemoved(), "without any room the trident should wait");
                bench.equal(Bench.points(trident.getWeaponItem(), Enchantments.LOYALTY), before, "progress while it waits");
            });
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void loyaltyBringsTheTridentBackFromTheVoid(GameTestHelper helper) {
        Bench bench = new Bench(helper);
        ThrownTrident loyal = throwTrident(bench, InteractionHand.MAIN_HAND, bench.item(Items.TRIDENT, Enchantments.LOYALTY, 1));
        int bottom = helper.getLevel().getMinY();
        loyal.setPos(bench.player.getX(), bottom - 9, bench.player.getZ());
        loyal.setDeltaMovement(new Vec3(0, -4, 0));
        ItemStack plain = bench.item(Items.TRIDENT);
        ThrownTrident lost = new ThrownTrident(helper.getLevel(), bench.player, plain);
        lost.setPos(bench.player.getX(), bottom - 9, bench.player.getZ());
        lost.setDeltaMovement(new Vec3(0, -4, 0));
        helper.getLevel().addFreshEntity(lost);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(lost.isRemoved(), "a trident without Loyalty should be lost");
            helper.assertTrue(loyal.isRemoved() || loyal.getY() > bottom - 9, "the loyal trident should have turned round");
        });
        helper.succeedWhen(() -> {
            // The game only lets players who are really connected touch things, so this one is made to.
            helper.assertTrue(loyal.distanceTo(bench.player) < 3, "the loyal trident should come back");
            loyal.playerTouch(bench.player);
            helper.assertTrue(!bench.carried(Items.TRIDENT).isEmpty(), "the player should have the trident again");
            bench.close();
        });
    }

    @GameTest
    public void impalingHurtsWhateverIsWet(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack trident = bench.item(Items.TRIDENT, Enchantments.IMPALING, 5);
            DamageSource source = helper.getLevel().damageSources().playerAttack(bench.player);
            LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, GROUND);
            bench.equal(EnchantmentHelper.modifyDamage(helper.getLevel(), trident, cow, source, 8.0F), 8.0F, "damage to a dry cow");
            helper.setBlock(GROUND, Blocks.WATER);
            cow.baseTick();
            bench.isTrue(cow.isInWater(), "the cow should be in water");
            bench.equal(EnchantmentHelper.modifyDamage(helper.getLevel(), trident, cow, source, 8.0F), 20.5F, "damage to a wet cow");
            Bench.with(Settings.IMPALING_HURTS_WET_TARGETS, false, () ->
                    bench.equal(EnchantmentHelper.modifyDamage(helper.getLevel(), trident, cow, source, 8.0F), 8.0F, "damage to a wet cow, switched off"));
            LivingEntity squid = helper.spawnWithNoFreeWill(EntityTypes.SQUID, GROUND);
            squid.baseTick();
            bench.equal(EnchantmentHelper.modifyDamage(helper.getLevel(), trident, squid, source, 8.0F), 20.5F, "damage to a squid, only once");
        }
        helper.succeed();
    }

    @GameTest
    public void horseArmorProtectsAndLearns(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            LivingEntity plain = helper.spawnWithNoFreeWill(EntityTypes.HORSE, GROUND);
            LivingEntity horse = helper.spawnWithNoFreeWill(EntityTypes.HORSE, GROUND);
            plain.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.IRON_HORSE_ARMOR));
            ItemStack armor = bench.item(Items.IRON_HORSE_ARMOR, Enchantments.PROTECTION, 4, Enchantments.THORNS, 1);
            horse.setItemSlot(EquipmentSlot.BODY, armor);
            for (LivingEntity each : List.of(plain, horse)) {
                each.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                each.setHealth(100);
                each.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(plain), 20.0F);
            }
            bench.isTrue(horse.getHealth() > plain.getHealth(), "Protection should help the horse");
            bench.equal(Bench.points(armor, Enchantments.THORNS), 5, "progress after a hit for 20");
            bench.equal(Bench.points(armor, Enchantments.PROTECTION), 0, "progress of what is at its maximum");

            LivingEntity drowning = helper.spawnWithNoFreeWill(EntityTypes.HORSE, GROUND);
            ItemStack wet = bench.item(Items.IRON_HORSE_ARMOR, Enchantments.THORNS, 1);
            drowning.setItemSlot(EquipmentSlot.BODY, wet);
            drowning.hurtServer(helper.getLevel(), helper.getLevel().damageSources().drown(), 4.0F);
            bench.isTrue(drowning.getHealth() < drowning.getMaxHealth(), "drowning should hurt");
            bench.equal(Bench.points(wet, Enchantments.THORNS), 0, "progress after drowning");
        }
        helper.succeed();
    }

    @GameTest
    public void animalsWalkWithTheirArmorsEnchantments(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (int x = 1; x <= 5; x++) {
                for (int z = 1; z <= 5; z++) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
                }
            }
            helper.setBlock(GROUND, Blocks.STONE);
            LivingEntity horse = helper.spawnWithNoFreeWill(EntityTypes.HORSE, GROUND.above());
            ItemStack frost = bench.item(Items.IRON_HORSE_ARMOR, Enchantments.FROST_WALKER, 1);
            horse.setItemSlot(EquipmentSlot.BODY, frost);
            horse.setOnGround(true);
            EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), horse);
            helper.assertBlockPresent(Blocks.FROSTED_ICE, GROUND.east());
            bench.equal(Bench.points(frost, Enchantments.FROST_WALKER), 1, "progress from making ice");

            helper.setBlock(GROUND, Blocks.SOUL_SOIL);
            horse.setItemSlot(EquipmentSlot.BODY, bench.item(Items.IRON_HORSE_ARMOR, Enchantments.SOUL_SPEED, 1));
            double slow = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
            horse.setOnGround(true);
            EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), horse);
            bench.isTrue(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) > slow, "Soul Speed should speed the horse up");
        }
        helper.succeed();
    }

    private static double swim(LivingEntity animal) {
        Vec3 start = animal.position();
        animal.setDeltaMovement(Vec3.ZERO);
        animal.setSpeed(0.2F);
        animal.travel(new Vec3(0, 0, 1));
        return animal.position().subtract(start).horizontalDistance();
    }

    @GameTest(maxTicks = 100)
    public void depthStriderSpeedsAnimalsUpInWater(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 5; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
        Bench bench = new Bench(helper);
        List<EntityType<? extends Mob>> animals = List.of(EntityTypes.HORSE, EntityTypes.WOLF, EntityTypes.NAUTILUS);
        List<Item> armors = List.of(Items.IRON_HORSE_ARMOR, Items.WOLF_ARMOR, Items.IRON_NAUTILUS_ARMOR);
        List<Mob> slow = animals.stream().<Mob>map(type -> helper.spawnWithNoFreeWill(type, GROUND)).toList();
        List<Mob> fast = animals.stream().<Mob>map(type -> helper.spawnWithNoFreeWill(type, GROUND)).toList();
        for (int i = 0; i < animals.size(); i++) {
            slow.get(i).setItemSlot(EquipmentSlot.BODY, new ItemStack(armors.get(i)));
            fast.get(i).setItemSlot(EquipmentSlot.BODY, bench.item(armors.get(i), Enchantments.DEPTH_STRIDER, 2));
        }
        helper.runAfterDelay(5, () -> {
            try (bench) {
                for (int i = 0; i < animals.size(); i++) {
                    double without = swim(slow.get(i));
                    double with = swim(fast.get(i));
                    bench.isTrue(without > 0 && with > without * 1.15, armors.get(i) + " should make swimming faster: " + without + ", " + with);
                }

                Wolf wolf = (Wolf) fast.get(1);
                ItemStack armor = wolf.getItemBySlot(EquipmentSlot.BODY);
                int before = Bench.points(armor, Enchantments.DEPTH_STRIDER);
                for (int i = 0; i < 100; i++) {
                    AnimalArmorProgress.onMove(wolf);
                }
                bench.equal(Bench.points(armor, Enchantments.DEPTH_STRIDER), before, "progress of a wolf without an owner");
                wolf.tame(bench.player);
                // At one in ten, a point is as good as certain after this many blocks.
                Bench.with(Settings.PROGRESS_SOURCE, ProgressSource.WEAR, () -> {
                    for (int i = 0; i < 400 && Bench.points(armor, Enchantments.DEPTH_STRIDER) == before; i++) {
                        AnimalArmorProgress.onMove(wolf);
                    }
                });
                bench.equal(Bench.points(armor, Enchantments.DEPTH_STRIDER), before + 1, "progress from swimming");
            }
            helper.succeed();
        });
    }

    private static LivingEntity armoredWolf(GameTestHelper helper, ItemStack armor, float health) {
        LivingEntity wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, GROUND);
        wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        wolf.setHealth(health);
        wolf.setItemSlot(EquipmentSlot.BODY, armor);
        return wolf;
    }

    private static void hit(GameTestHelper helper, LivingEntity wolf, float damage) {
        wolf.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(wolf), damage);
    }

    @GameTest(maxTicks = 100)
    public void wolfArmorProtectsWithoutWearing(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack worn = new ItemStack(Items.WOLF_ARMOR);
            worn.setDamageValue(worn.getMaxDamage() - 1);
            bench.isTrue(!worn.isDamaged() && !worn.isBarVisible(), "worn armour should count as new");

            LivingEntity bare = armoredWolf(helper, ItemStack.EMPTY, 40);
            LivingEntity plain = armoredWolf(helper, worn, 40);
            ItemStack armor = bench.item(Items.WOLF_ARMOR, Enchantments.PROTECTION, 3, Enchantments.THORNS, 1);
            LivingEntity enchanted = armoredWolf(helper, armor, 40);
            LivingEntity weak = armoredWolf(helper, new ItemStack(Items.WOLF_ARMOR), 40);
            // The armour's points only count once the wolves have noticed what they wear.
            helper.runAfterDelay(5, () -> {
                Bench.with(Settings.PROGRESS_SOURCE, ProgressSource.WEAR, () -> List.of(bare, plain, enchanted).forEach(wolf -> hit(helper, wolf, 10)));
                bench.equal(bare.getHealth(), 30.0F, "health without armour");
                bench.isTrue(plain.getHealth() > 30 && plain.getHealth() < 40, "armour should hold off part of a hit, not all: " + plain.getHealth());
                bench.isTrue(enchanted.getHealth() > plain.getHealth() && enchanted.getHealth() < 40, "Protection should hold off more, not all");
                bench.equal(worn.getDamageValue(), worn.getMaxDamage() - 1, "stored wear");
                bench.equal(armor.getDamageValue(), 0, "wear of the enchanted armour");
                bench.equal(Bench.points(armor, Enchantments.PROTECTION), 2, "progress after a hit for 10");

                hit(helper, weak, 200);
                bench.isTrue(weak.isDeadOrDying(), "a wolf in armour should be able to die");
                bench.equal(plain.getItemBySlot(EquipmentSlot.BODY), worn, "what the wolf wears");
                helper.succeed();
            });
        }
    }

    @GameTest
    public void wolfArmorWearsAsInTheGameWhenSwitchedOff(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(values -> values.with(Settings.WOLF_ARMOR_NEVER_WEARS, false).with(Settings.PROGRESS_SOURCE, ProgressSource.WEAR), () -> {
                ItemStack armor = bench.item(Items.WOLF_ARMOR, Enchantments.PROTECTION, 3, Enchantments.THORNS, 1);
                LivingEntity wolf = armoredWolf(helper, armor, 40);
                hit(helper, wolf, 10);
                bench.equal(wolf.getHealth(), 40.0F, "health of the wolf");
                bench.equal(armor.getDamageValue(), 9, "wear with Protection III, 12% less than 10");
                bench.equal(Bench.points(armor, Enchantments.PROTECTION), 9, "progress from that wear");
                bench.isTrue(armor.isDamaged() && armor.isBarVisible(), "wear should show");

                ItemStack plain = new ItemStack(Items.WOLF_ARMOR);
                LivingEntity other = armoredWolf(helper, plain, 40);
                hit(helper, other, 10);
                bench.equal(plain.getDamageValue(), 10, "wear without enchantments");
                plain.setDamageValue(plain.getMaxDamage() - 1);
                LivingEntity last = armoredWolf(helper, plain, 40);
                hit(helper, last, 10);
                bench.equal(last.getHealth(), 40.0F, "health after the hit that uses the armour up");
                bench.isTrue(last.getItemBySlot(EquipmentSlot.BODY).isEmpty(), "spent armour should be gone");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void scutesAreNotSpentOnArmorThatNeverWears(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack armor = new ItemStack(Items.WOLF_ARMOR);
            armor.setDamageValue(32);
            Wolf wolf = (Wolf) armoredWolf(helper, armor, 40);
            wolf.tame(bench.player);
            wolf.setInSittingPose(true);
            ItemStack scutes = new ItemStack(Items.ARMADILLO_SCUTE, 2);
            bench.player.setItemInHand(InteractionHand.MAIN_HAND, scutes);
            wolf.mobInteract(bench.player, InteractionHand.MAIN_HAND);
            bench.equal(scutes.getCount(), 2, "scutes left");
            bench.isTrue(RepairTable.optionsFor(armor).isEmpty(), "an anvil should have nothing to repair");
            Bench.with(Settings.WOLF_ARMOR_NEVER_WEARS, false, () -> {
                wolf.setInSittingPose(true);
                wolf.mobInteract(bench.player, InteractionHand.MAIN_HAND);
                bench.equal(scutes.getCount(), 1, "scutes left when armour wears");
                bench.equal(armor.getDamageValue(), 24, "wear after one scute");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void animalArmorNeedsProtectionAndFeatherFallingForAnUpgrade(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var registries = helper.getLevel().registryAccess();
            for (Item item : List.of(Items.WOLF_ARMOR, Items.DIAMOND_HORSE_ARMOR, Items.IRON_NAUTILUS_ARMOR)) {
                ItemStack armor = bench.item(item, Enchantments.PROTECTION, 4, Enchantments.SOUL_SPEED, 3, Enchantments.DEPTH_STRIDER, 3);
                bench.isTrue(!Pinnacle.isReady(armor, registries), item + " without Feather Falling shouldn't be finished");
                armor = bench.item(item, Enchantments.BLAST_PROTECTION, 4, Enchantments.FEATHER_FALLING, 4);
                bench.isTrue(Pinnacle.isReady(armor, registries), item + " with a Protection and Feather Falling should be finished");
                for (var optional : List.of(Enchantments.SOUL_SPEED, Enchantments.FROST_WALKER, Enchantments.DEPTH_STRIDER)) {
                    armor = bench.item(item, Enchantments.PROTECTION, 4, Enchantments.FEATHER_FALLING, 4, optional, 1);
                    bench.isTrue(!Pinnacle.isReady(armor, registries), item + " shouldn't be finished with " + optional.identifier() + " I");
                    armor = bench.item(item, Enchantments.PROTECTION, 5, Enchantments.FEATHER_FALLING, 5, optional,
                            bench.enchantment(optional).value().getMaxLevel());
                    Pinnacle.raise(armor, Optional.empty(), registries, helper.getLevel().getRandom());
                    bench.isTrue(Pinnacle.isRaised(bench.enchantment(optional), bench.level(armor, optional)),
                            optional.identifier() + " should be what an upgrade picks when the rest is raised");
                }
                ItemStack raised = bench.item(item, Enchantments.PROTECTION, 5);
                bench.isTrue(Pinnacle.isPinnacle(raised), item + " raised earlier should stay raised");
                Pinnacle.finish(raised, registries);
                bench.equal(bench.level(raised, Enchantments.PROTECTION), 5, "Protection on " + item + " after finishing it");
            }
        }
        helper.succeed();
    }

    @GameTest
    public void allAnimalArmorIsKnown(GameTestHelper helper) {
        BuiltInRegistries.ITEM.forEach(item -> {
            String name = BuiltInRegistries.ITEM.getKey(item).getPath();
            boolean isAnimalArmor = name.endsWith("_horse_armor") || name.endsWith("_nautilus_armor") || name.equals("wolf_armor");
            helper.assertTrue(isAnimalArmor == new ItemStack(item).is(TemperTags.ANIMAL_ARMOR), name + " should be in the tag only if it is animals' armour");
        });
        helper.succeed();
    }
}
