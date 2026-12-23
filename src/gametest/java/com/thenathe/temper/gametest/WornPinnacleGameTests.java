package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.pinnacle.behaviour.ClearSight;
import com.thenathe.temper.pinnacle.behaviour.FrostWalkerPinnacle;
import com.thenathe.temper.pinnacle.behaviour.LavaCrustBlock;
import com.thenathe.temper.pinnacle.behaviour.RespirationPinnacle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** What upgraded armour and tools do beside their ordinary effect, and that it ends with the item, its durability or its switch. */
public class WornPinnacleGameTests {
    private static final BlockPos SPOT = new BlockPos(3, 1, 3);

    @SuppressWarnings("unchecked")
    static Setting<Boolean> switchOf(ResourceKey<Enchantment> enchantment) {
        return (Setting<Boolean>) Settings.byKey("pinnacle." + enchantment.identifier().getPath());
    }

    private static ItemStack wear(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        entity.setItemSlot(slot, stack);
        return stack;
    }

    /** Checks that something works with the upgraded item only: not one level lower, broken, switched off or taken off. */
    private static void checkOnlyWhileUpgraded(Bench bench, LivingEntity wearer, EquipmentSlot slot, Item item,
            ResourceKey<Enchantment> enchantment, BooleanSupplier works) {
        int maximum = bench.enchantment(enchantment).value().getMaxLevel();
        String name = enchantment.identifier().getPath();
        wear(wearer, slot, bench.item(item, enchantment, maximum));
        bench.isTrue(!works.getAsBoolean(), name + " at its maximum shouldn't have the behaviour");
        ItemStack upgraded = wear(wearer, slot, bench.item(item, enchantment, maximum + 1));
        bench.isTrue(works.getAsBoolean(), name + " above its maximum should have the behaviour");
        Bench.with(switchOf(enchantment), false, () -> bench.isTrue(!works.getAsBoolean(), name + " shouldn't, switched off"));
        bench.isTrue(works.getAsBoolean(), name + " should again, switched on");
        upgraded.setDamageValue(upgraded.getMaxDamage());
        bench.isTrue(!works.getAsBoolean(), name + " shouldn't on a broken item");
        upgraded.setDamageValue(0);
        bench.isTrue(works.getAsBoolean(), name + " should once it is repaired");
        wear(wearer, slot, ItemStack.EMPTY);
        bench.isTrue(!works.getAsBoolean(), name + " shouldn't once the item is off");
    }

    private static Mob husk(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityTypes.HUSK, SPOT);
    }

    @GameTest
    public void aMultiLevelEnchantmentStaysAtItsMaximum(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var blast = bench.enchantment(Enchantments.BLAST_PROTECTION);
            var source = helper.getLevel().damageSources().explosion(null, null);
            ItemStack chestplate = wear(bench.player, EquipmentSlot.CHEST, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.BLAST_PROTECTION, 5));
            ItemStack pickaxe = bench.item(Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 6);
            bench.equal(EnchantmentHelper.getDamageProtection(helper.getLevel(), bench.player, source), 8.0F, "protection with the behaviour");
            bench.equal(miningEfficiency(pickaxe), 26.0, "mining efficiency with the behaviour");
            bench.equal(EnchantmentHelper.getItemEnchantmentLevel(blast, chestplate), 4, "level the game goes by");
            bench.equal(bench.level(chestplate, Enchantments.BLAST_PROTECTION), 5, "level the item shows");
            bench.isTrue(Pinnacle.isPinnacle(chestplate), "it should count as upgraded");
            Bench.with(values -> values.with(switchOf(Enchantments.BLAST_PROTECTION), false).with(switchOf(Enchantments.EFFICIENCY), false), () -> {
                bench.equal(EnchantmentHelper.getDamageProtection(helper.getLevel(), bench.player, source), 10.0F, "protection, switched off");
                bench.equal(miningEfficiency(pickaxe), 37.0, "mining efficiency, switched off");
                bench.isTrue(Pinnacle.isPinnacle(chestplate), "it should still count as upgraded");
            });
        }
        helper.succeed();
    }

    private static double miningEfficiency(ItemStack pickaxe) {
        double[] sum = {0};
        EnchantmentHelper.forEachModifier(pickaxe, EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.MINING_EFFICIENCY)) {
                sum[0] += modifier.amount();
            }
        });
        return sum[0];
    }

    /** Thorns is on the list of exclusions from the start. */
    @GameTest
    public void thornsIsNotNeededButCanBeRaised(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 5);
            bench.isTrue(Pinnacle.isReady(chestplate, helper.getLevel().registryAccess()), "a chestplate without Thorns should be ready");
            EnchantmentHelper.updateEnchantments(chestplate, levels -> levels.set(bench.enchantment(Enchantments.THORNS), 3));
            bench.isTrue(raises(bench, chestplate, Enchantments.THORNS), "an upgrade should pick Thorns now and then");
            Bench.with(switchOf(Enchantments.THORNS), false,
                    () -> bench.isTrue(!raises(bench, chestplate, Enchantments.THORNS), "switched off, it should never"));
        }
        helper.succeed();
    }

    private static boolean raises(Bench bench, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        for (int i = 0; i < 60; i++) {
            var raised = Pinnacle.raise(stack.copy(), Optional.empty(), bench.helper.getLevel().registryAccess(), bench.player.getRandom());
            if (raised.isPresent() && raised.get().enchantment().is(enchantment)) {
                return true;
            }
        }
        return false;
    }

    @GameTest
    public void aquaAffinityMinesOffTheGround(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.hold(new ItemStack(Items.DIAMOND_PICKAXE));
            BlockState stone = Blocks.STONE.defaultBlockState();
            float onTheGround = bench.player.getDestroySpeed(stone);
            bench.player.setOnGround(false);
            checkOnlyWhileUpgraded(bench, bench.player, EquipmentSlot.HEAD, Items.DIAMOND_HELMET, Enchantments.AQUA_AFFINITY,
                    () -> bench.player.getDestroySpeed(stone) == onTheGround);
        }
        helper.succeed();
    }

    private static void submerge(Bench bench) {
        BlockPos feet = new BlockPos(2, 1, 2);
        bench.helper.setBlock(feet, Blocks.WATER);
        bench.helper.setBlock(feet.above(), Blocks.WATER);
        bench.player.baseTick();
        bench.player.setOnGround(true);
    }

    private static void surface(Bench bench) {
        BlockPos feet = new BlockPos(2, 1, 2);
        bench.helper.setBlock(feet.above(), Blocks.AIR);
        bench.helper.setBlock(feet, Blocks.AIR);
        bench.player.baseTick();
    }

    @GameTest
    public void efficiencyMinesUnderWater(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            submerge(bench);
            BlockState stone = Blocks.STONE.defaultBlockState();
            checkOnlyWhileUpgraded(bench, bench.player, EquipmentSlot.MAINHAND, Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, () -> {
                float underWater = bench.player.getDestroySpeed(stone);
                surface(bench);
                bench.player.setOnGround(true);
                float dry = bench.player.getDestroySpeed(stone);
                submerge(bench);
                return underWater == dry;
            });
        }
        helper.succeed();
    }

    @GameTest
    public void arrowsDontPushProjectileProtection(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Mob husk = husk(helper);
            ItemStack punch = bench.item(Items.BOW, Enchantments.PUNCH, 2);
            checkOnlyWhileUpgraded(bench, husk, EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE, Enchantments.PROJECTILE_PROTECTION, () -> {
                float health = shoot(husk, punch);
                bench.isTrue(husk.getHealth() < health, "the arrow should still hurt");
                return husk.getDeltaMovement().horizontalDistance() < 1.0E-4;
            });
        }
        helper.succeed();
    }

    /** Shoots someone from a block away, and gives the health they had before. */
    private static float shoot(LivingEntity target, ItemStack bow) {
        target.setHealth(target.getMaxHealth());
        target.setDeltaMovement(Vec3.ZERO);
        target.damageCooldownTime = 0;
        Arrow arrow = new Arrow(target.level(), target.getX() - 1.5, target.getY() + 1, target.getZ(), new ItemStack(Items.ARROW), bow);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setDeltaMovement(2, 0, 0);
        target.level().addFreshEntity(arrow);
        for (int tick = 0; tick < 5 && !arrow.isRemoved(); tick++) {
            arrow.tick();
        }
        arrow.discard();
        return target.getMaxHealth();
    }

    private static double throwFrom(Mob target, ExplosionDamageCalculator calculator) {
        target.setHealth(target.getMaxHealth());
        target.setDeltaMovement(Vec3.ZERO);
        target.damageCooldownTime = 0;
        target.level().explode(null, null, calculator, target.position().add(-1.5, 0.5, 0), 1.5F, false, Level.ExplosionInteraction.NONE);
        return target.getDeltaMovement().length();
    }

    @GameTest
    public void explosionsDontThrowBlastProtection(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Mob husk = husk(helper);
            checkOnlyWhileUpgraded(bench, husk, EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, Enchantments.BLAST_PROTECTION,
                    () -> throwFrom(husk, null) < 1.0E-4);
            wear(husk, EquipmentSlot.LEGS, bench.item(Items.DIAMOND_LEGGINGS, Enchantments.BLAST_PROTECTION, 5));
            bench.isTrue(throwFrom(husk, AbstractWindCharge.EXPLOSION_DAMAGE_CALCULATOR) > 0.01, "a wind charge should still lift its user");
        }
        helper.succeed();
    }

    @GameTest
    public void pearlsDontHurtFeatherFalling(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            checkOnlyWhileUpgraded(bench, bench.player, EquipmentSlot.FEET, Items.DIAMOND_BOOTS, Enchantments.FEATHER_FALLING, () -> {
                bench.player.setHealth(20);
                bench.player.damageCooldownTime = 0;
                return !bench.player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().enderPearl(), 5);
            });
            wear(bench.player, EquipmentSlot.FEET, bench.item(Items.DIAMOND_BOOTS, Enchantments.FEATHER_FALLING, 5));
            bench.player.damageCooldownTime = 0;
            bench.isTrue(bench.player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 15), "a long fall should still hurt");
        }
        helper.succeed();
    }

    @GameTest
    public void currentsDontPushDepthStrider(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 1, 3), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, x - 1));
        }
        try (Bench bench = new Bench(helper)) {
            Mob husk = husk(helper);
            checkOnlyWhileUpgraded(bench, husk, EquipmentSlot.FEET, Items.DIAMOND_BOOTS, Enchantments.DEPTH_STRIDER, () -> {
                husk.setDeltaMovement(Vec3.ZERO);
                husk.baseTick();
                bench.isTrue(husk.isInWater(), "it should stand in the water");
                return husk.getDeltaMovement().horizontalDistance() < 1.0E-4;
            });
        }
        helper.succeed();
    }

    /** A fresh sensor each time, so that nothing else in the world is in its memory. */
    private static boolean isHeard(GameTestHelper helper, BlockPos pos, Runnable action) {
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, Blocks.SCULK_SENSOR);
        SculkSensorBlockEntity sensor = helper.getBlockEntity(pos, SculkSensorBlockEntity.class);
        action.run();
        var data = sensor.getVibrationData();
        return data.getCurrentVibration() != null || data.getSelectionStrategy().chosenCandidate(Long.MAX_VALUE).isPresent();
    }

    @GameTest
    public void swiftSneakStepsAreSilent(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        BlockPos sensor = new BlockPos(5, 1, 5);
        try (Bench bench = new Bench(helper)) {
            Mob husk = husk(helper);
            checkOnlyWhileUpgraded(bench, husk, EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, Enchantments.SWIFT_SNEAK, () -> !isHeard(helper, sensor, () -> {
                for (int step = 0; step < 12; step++) {
                    husk.setOnGround(true);
                    husk.move(MoverType.SELF, new Vec3(step % 6 < 3 ? 0.5 : -0.5, -0.1, 0));
                }
            }));
            checkOnlyWhileUpgraded(bench, husk, EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, Enchantments.SWIFT_SNEAK, () -> !isHeard(helper, sensor,
                    () -> Blocks.SCULK_SENSOR.stepOn(helper.getLevel(), helper.absolutePos(sensor), helper.getBlockState(sensor), husk)));
        }
        helper.succeed();
    }

    @GameTest
    public void thornsDoesntWearTheArmor(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Mob husk = husk(helper);
            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.THORNS, 4, Enchantments.PROTECTION, 1);
            wear(bench.player, EquipmentSlot.CHEST, chestplate);
            bench.isTrue(prick(bench, husk) > 0, "Thorns should still hurt");
            bench.equal(chestplate.getDamageValue(), 0, "wear from Thorns IV");
            bench.isTrue(Bench.points(chestplate, Enchantments.PROTECTION) > 0 || bench.level(chestplate, Enchantments.PROTECTION) > 1,
                    "Protection should still level");
            Bench.with(switchOf(Enchantments.THORNS), false, () -> prick(bench, husk));
            bench.isTrue(chestplate.getDamageValue() > 0, "switched off, Thorns should wear it");

            ItemStack ordinary = wear(bench.player, EquipmentSlot.CHEST, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.THORNS, 3));
            prick(bench, husk);
            bench.isTrue(ordinary.getDamageValue() > 0, "Thorns III should wear it");
        }
        helper.succeed();
    }

    private static int prick(Bench bench, Mob attacker) {
        int hurt = 0;
        for (int i = 0; i < 60; i++) {
            attacker.setHealth(attacker.getMaxHealth());
            attacker.damageCooldownTime = 0;
            EnchantmentHelper.doPostAttackEffects(bench.helper.getLevel(), bench.player, bench.helper.getLevel().damageSources().mobAttack(attacker));
            hurt += attacker.getHealth() < attacker.getMaxHealth() ? 1 : 0;
        }
        return hurt;
    }

    @GameTest
    public void soulSpeedDoesntWearTheBoots(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.SOUL_SOIL);
        try (Bench bench = new Bench(helper)) {
            ItemStack boots = wear(bench.player, EquipmentSlot.FEET, bench.item(Items.DIAMOND_BOOTS, Enchantments.SOUL_SPEED, 4, Enchantments.PROTECTION, 1));
            run(bench);
            bench.equal(boots.getDamageValue(), 0, "wear from Soul Speed IV");
            bench.isTrue(Bench.points(boots, Enchantments.PROTECTION) > 0 || bench.level(boots, Enchantments.PROTECTION) > 1, "Protection should still level");
            Bench.with(switchOf(Enchantments.SOUL_SPEED), false, () -> run(bench));
            bench.isTrue(boots.getDamageValue() > 0, "switched off, Soul Speed should wear them");
        }
        helper.succeed();
    }

    private static void run(Bench bench) {
        for (int i = 0; i < 300; i++) {
            EnchantmentHelper.runLocationChangedEffects(bench.helper.getLevel(), bench.player);
        }
    }

    /** What touching lava for a moment does to the player's health. */
    private static float burn(Bench bench) {
        bench.player.setHealth(20);
        bench.player.damageCooldownTime = 0;
        bench.player.lavaIgnite();
        bench.player.lavaHurt();
        float lost = 20 - bench.player.getHealth();
        bench.equal(bench.player.isOnFire(), lost > 0, "being on fire after losing " + lost);
        bench.player.clearFire();
        return lost;
    }

    @GameTest(maxTicks = 200)
    public void fireProtectionSheltersFromLavaForAWhile(GameTestHelper helper) {
        Bench bench = new Bench(helper);
        try {
            wear(bench.player, EquipmentSlot.CHEST, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.FIRE_PROTECTION, 4));
            bench.isTrue(burn(bench) > 0, "Fire Protection IV shouldn't shelter anyone");
            bench.player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100));
            ItemStack chestplate = wear(bench.player, EquipmentSlot.CHEST, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.FIRE_PROTECTION, 5));
            bench.player.lavaHurt();
            bench.player.removeEffect(MobEffects.FIRE_RESISTANCE);
            Bench.with(values -> values.with(Settings.FIRE_PROTECTION_LAVA_SECONDS, 1).with(Settings.FIRE_PROTECTION_LAVA_COOLDOWN, 2), () -> {
                Bench.with(switchOf(Enchantments.FIRE_PROTECTION), false, () -> bench.isTrue(burn(bench) > 0, "nor should V, switched off"));
                bench.equal(burn(bench), 0.0F, "health lost on touching lava");
                bench.isTrue(!bench.player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().onFire(), 1), "other fire shouldn't hurt either");
                Bench.with(switchOf(Enchantments.FIRE_PROTECTION), false, () -> bench.isTrue(burn(bench) > 0, "switching it off should end it"));
                chestplate.setDamageValue(chestplate.getMaxDamage());
                bench.isTrue(burn(bench) > 0, "breaking should end it");
                chestplate.setDamageValue(0);
                wear(bench.player, EquipmentSlot.CHEST, ItemStack.EMPTY);
                bench.isTrue(burn(bench) > 0, "taking it off should end it");
                wear(bench.player, EquipmentSlot.CHEST, chestplate);
                bench.equal(burn(bench), 0.0F, "health lost with it on again in time");
            });
        } catch (RuntimeException | Error failure) {
            bench.close();
            throw failure;
        }
        helper.runAfterDelay(30, () -> {
            boolean hurt = burn(bench) > 0;
            if (!hurt) {
                bench.close();
            }
            helper.assertTrue(hurt, "the shelter should end after a second");
        });
        helper.runAfterDelay(70, () -> {
            boolean hurt = burn(bench) > 0;
            bench.close();
            helper.assertTrue(!hurt, "it should be ready again two seconds later");
            helper.succeed();
        });
    }

    /** A trough of stone with a pool of still lava and an arm in which it flows. */
    private static Map<BlockPos, BlockState> fillWithLava(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 1, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        Map<BlockPos, BlockState> lava = new LinkedHashMap<>();
        for (int x = 1; x <= 3; x++) {
            for (int z = 2; z <= 4; z++) {
                lava.put(new BlockPos(x, 1, z), Blocks.LAVA.defaultBlockState());
            }
        }
        for (int step = 1; step <= 3; step++) {
            lava.put(new BlockPos(3 + step, 1, 3), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2 * step));
        }
        lava.forEach(helper::setBlock);
        return lava;
    }

    private static int crusted(GameTestHelper helper, Map<BlockPos, BlockState> lava) {
        return (int) lava.keySet().stream().filter(pos -> helper.getBlockState(pos).is(LavaCrustBlock.BLOCK)).count();
    }

    @GameTest(maxTicks = 400)
    public void frostWalkerCrossesLavaAndLeavesNothing(GameTestHelper helper) {
        Map<BlockPos, BlockState> lava = fillWithLava(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(3, 2, 1));
        try (Bench bench = new Bench(helper)) {
            checkOnlyWhileUpgraded(bench, husk, EquipmentSlot.FEET, Items.DIAMOND_BOOTS, Enchantments.FROST_WALKER, () -> {
                lava.forEach(helper::setBlock);
                husk.setOnGround(true);
                FrostWalkerPinnacle.onStep(helper.getLevel(), husk);
                return crusted(helper, lava) > 0;
            });
            lava.forEach(helper::setBlock);
            wear(husk, EquipmentSlot.FEET, bench.item(Items.DIAMOND_BOOTS, Enchantments.FROST_WALKER, 3));
        }
        // Onto the lava, with everything from here on left to the game.
        Vec3 middle = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        husk.setOnGround(true);
        FrostWalkerPinnacle.onStep(helper.getLevel(), husk);
        husk.snapTo(middle.x, middle.y, middle.z, 0, 0);
        BlockPos flowing = new BlockPos(4, 1, 3);
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(crusted(helper, lava) == lava.size(), "all of the lava should be under a crust, was " + crusted(helper, lava));
            helper.assertTrue(husk.onGround() && !husk.isInLava() && !husk.isOnFire(), "whoever stands on it should be safe");
            helper.assertTrue(helper.getBlockState(flowing).getFluidState().equals(lava.get(flowing).getFluidState()), "it should still be the same lava");
            helper.getLevel().destroyBlock(helper.absolutePos(flowing), true);
            helper.assertTrue(helper.getBlockState(flowing).equals(lava.get(flowing)), "mining it should give the lava back");
            husk.discard();
        });
        helper.runAfterDelay(290, () -> {
            lava.forEach((pos, state) -> helper.assertTrue(helper.getBlockState(pos).equals(state),
                    "lava at " + pos + ": expected " + state + ", was " + helper.getBlockState(pos)));
            helper.succeed();
        });
    }

    private static ItemStack divingHelmet(Bench bench) {
        return wear(bench.player, EquipmentSlot.HEAD, bench.item(Items.DIAMOND_HELMET, Enchantments.RESPIRATION, 4));
    }

    private static MobEffectInstance nightVision(Bench bench) {
        RespirationPinnacle.update(bench.player);
        return bench.player.getEffect(MobEffects.NIGHT_VISION);
    }

    @GameTest
    public void respirationSeesUnderWater(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            submerge(bench);
            checkOnlyWhileUpgraded(bench, bench.player, EquipmentSlot.HEAD, Items.DIAMOND_HELMET, Enchantments.RESPIRATION, () -> nightVision(bench) != null);
            divingHelmet(bench);
            MobEffectInstance sight = nightVision(bench);
            bench.isTrue(!sight.isVisible() && !sight.showIcon(), "it should have neither particles nor an icon");
            surface(bench);
            bench.isTrue(nightVision(bench) == null, "it should end at the surface");
        }
        helper.succeed();
    }

    @GameTest
    public void respirationNeverFlickers(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            submerge(bench);
            divingHelmet(bench);
            bench.player.setGameMode(GameType.CREATIVE);
            int shortest = Integer.MAX_VALUE;
            for (int tick = 0; tick < 1500; tick++) {
                bench.player.baseTick();
                shortest = Math.min(shortest, nightVision(bench).getDuration());
            }
            bench.isTrue(shortest > 400, "it flickers from 200 ticks on, and got down to " + shortest);
        }
        helper.succeed();
    }

    @GameTest
    public void respirationLeavesAPotionAlone(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            submerge(bench);
            divingHelmet(bench);
            bench.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300));
            bench.equal(nightVision(bench).getDuration(), 300, "length of a potion drunk before diving");
            surface(bench);
            bench.isTrue(nightVision(bench) != null && nightVision(bench).isVisible(), "that potion should last at the surface");
            bench.player.removeEffect(MobEffects.NIGHT_VISION);

            submerge(bench);
            bench.isTrue(nightVision(bench) instanceof ClearSight, "without a potion the helmet should do it");
            bench.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300));
            bench.equal(nightVision(bench).getDuration(), 300, "length of a potion drunk under water");
            wear(bench.player, EquipmentSlot.HEAD, ItemStack.EMPTY);
            bench.isTrue(nightVision(bench) != null, "that potion should last without the helmet");
        }
        helper.succeed();
    }

    @GameTest
    public void respirationLeavesNothingBehind(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            submerge(bench);
            divingHelmet(bench);
            bench.player.addEffect(new MobEffectInstance(MobEffects.SPEED, 300));
            nightVision(bench);
            String saved = saved(bench);
            bench.isTrue(saved.contains("minecraft:speed") && !saved.contains("minecraft:night_vision"), "only the potion should be saved: " + saved);

            bench.player.setHealth(0);
            bench.isTrue(nightVision(bench) == null, "it should end with death");
            bench.player.setHealth(20);
            nightVision(bench);
            bench.player = helper.getLevel().getServer().getPlayerList().respawn(bench.player, true, Entity.RemovalReason.CHANGED_DIMENSION);
            bench.isTrue(bench.player.hasEffect(MobEffects.SPEED), "a potion should come back from the End");
            bench.isTrue(!bench.player.hasEffect(MobEffects.NIGHT_VISION), "this shouldn't");
        }
        helper.succeed();
    }

    private static String saved(Bench bench) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, bench.player.registryAccess());
        bench.player.saveWithoutId(output);
        return output.buildResult().get("active_effects").toString();
    }

    @GameTest
    public void anyWornPieceWillDo(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                Item item = Map.of(EquipmentSlot.HEAD, Items.IRON_HELMET, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE,
                        EquipmentSlot.LEGS, Items.IRON_LEGGINGS, EquipmentSlot.FEET, Items.IRON_BOOTS).get(slot);
                ItemStack worn = wear(bench.player, slot, bench.item(item, Enchantments.FIRE_PROTECTION, 5));
                bench.isTrue(BehaviourPinnacles.equipped(bench.player, Enchantments.FIRE_PROTECTION) == worn, "it should work on " + slot);
                wear(bench.player, slot, ItemStack.EMPTY);
            }
            bench.hold(bench.item(Items.IRON_CHESTPLATE, Enchantments.FIRE_PROTECTION, 5));
            bench.isTrue(BehaviourPinnacles.equipped(bench.player, Enchantments.FIRE_PROTECTION).isEmpty(), "armour in the hand shouldn't");
        }
        helper.succeed();
    }
}
