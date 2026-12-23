package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/** Frost, Cleaving and what shields can have. */
public class FightingEnchantmentGameTests {
    private static final int BLOCKING_AFTER_TICKS = 10;

    private static <T extends Mob> T inFront(GameTestHelper helper, EntityType<T> type, int distance) {
        T mob = helper.spawnWithNoFreeWill(type, new BlockPos(2, 1, 2 + distance));
        mob.setYRot(180);
        return mob;
    }

    private static void hit(Bench bench, LivingEntity target) {
        target.damageCooldownTime = 0;
        bench.player.attack(target);
    }

    @GameTest
    public void frostSlowsAndFreezes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (var item : new Item[] {Items.WOODEN_SWORD, Items.WOODEN_AXE}) {
                for (int level = 1; level <= 2; level++) {
                    Mob cow = inFront(helper, EntityTypes.COW, 2);
                    bench.hold(bench.item(item, CustomEnchantments.FROST.key(), level));
                    hit(bench, cow);
                    MobEffectInstance slowness = cow.getEffect(MobEffects.SLOWNESS);
                    bench.isTrue(slowness != null, "a hit with Frost should slow");
                    bench.equal(slowness.getAmplifier(), level - 1, "strength of the slowness");
                    bench.equal(slowness.getDuration(), 20 * (level + 1), "ticks of slowness");
                    bench.equal(cow.getTicksFrozen(), cow.getTicksRequiredToFreeze() + 40 * level, "frozen ticks");
                    cow.discard();
                }
            }
            Mob stray = inFront(helper, EntityTypes.STRAY, 2);
            hit(bench, stray);
            bench.isTrue(stray.hasEffect(MobEffects.SLOWNESS) && stray.getTicksFrozen() == 0, "a stray is slowed but doesn't freeze");
            stray.discard();

            Bench.with(CustomEnchantments.FROST.setting(), false, () -> {
                Mob cow = inFront(helper, EntityTypes.COW, 2);
                hit(bench, cow);
                bench.isTrue(cow.getHealth() < cow.getMaxHealth(), "the hit should land");
                bench.isTrue(!cow.hasEffect(MobEffects.SLOWNESS) && cow.getTicksFrozen() == 0, "switched off, Frost should do nothing");
                cow.discard();
            });
        }
        helper.succeed();
    }

    @GameTest
    public void frostSwapsWithFireAspect(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var frost = bench.enchantment(CustomEnchantments.FROST.key());
            bench.isTrue(!Enchantment.areCompatible(frost, bench.enchantment(Enchantments.FIRE_ASPECT)), "Frost shouldn't go with Fire Aspect");
            bench.isTrue(Enchantment.areCompatible(frost, bench.enchantment(Enchantments.SHARPNESS)), "Frost should go with Sharpness");
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
                ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.FIRE_ASPECT, 2));
                EnchantmentSwaps.rest(sword, CustomEnchantments.FROST.key(), 1);
                EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, frost);
                bench.equal(bench.level(sword, CustomEnchantments.FROST.key()), 1, "Frost once it is active");
                bench.equal(bench.resting(sword, Enchantments.FIRE_ASPECT), 2, "Fire Aspect at rest");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void cleavingHitsHarderAndMakesACombatAxe(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Mob cow = inFront(helper, EntityTypes.COW, 2);
            float[] added = {0, 1, 1.75F, 2.5F};
            for (int level = 1; level <= 3; level++) {
                ItemStack axe = bench.item(Items.DIAMOND_AXE, CustomEnchantments.CLEAVING.key(), level);
                var source = bench.player.damageSources().playerAttack(bench.player);
                bench.equal(EnchantmentHelper.modifyDamage(helper.getLevel(), axe, cow, source, 5), 5 + added[level], "damage at level " + level);
            }
            ItemStack axe = bench.item(Items.DIAMOND_AXE, CustomEnchantments.CLEAVING.key(), 3, Enchantments.UNBREAKING, 5);
            bench.isTrue(Pinnacle.isReady(axe, helper.getLevel().registryAccess()), "Cleaving should be enough of a combat enchantment");
            bench.isTrue(!Enchantment.areCompatible(bench.enchantment(CustomEnchantments.CLEAVING.key()), bench.enchantment(Enchantments.SHARPNESS)),
                    "Cleaving shouldn't go with Sharpness");
            cow.discard();
        }
        helper.succeed();
    }

    /** Holds up a shield with these enchantments, facing south. */
    private static ItemStack block(Bench bench, Object... enchantments) {
        ItemStack shield = bench.hold(bench.item(Items.SHIELD, enchantments));
        bench.player.setYHeadRot(0);
        bench.player.getCooldowns().removeCooldown(bench.player.getCooldowns().getCooldownGroup(shield));
        bench.player.startUsingItem(InteractionHand.MAIN_HAND);
        for (int tick = 0; tick < BLOCKING_AFTER_TICKS; tick++) {
            bench.player.doTick();
        }
        bench.isTrue(bench.player.getItemBlockingWith() == shield, "the shield should be up");
        bench.player.damageCooldownTime = 0;
        return shield;
    }

    private static int ticksDisabled(Bench bench, ItemStack shield) {
        int ticks = 0;
        while (bench.player.getCooldowns().isOnCooldown(shield) && ticks < 1000) {
            bench.player.getCooldowns().tick();
            ticks++;
        }
        return ticks;
    }

    @GameTest
    public void axesDisableShieldsForLongerOrShorter(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Mob husk = inFront(helper, EntityTypes.HUSK, 1);
            int[][] cases = {{0, 0, 100}, {1, 0, 120}, {3, 0, 160}, {0, 1, 80}, {0, 3, 40}, {3, 3, 64}};
            for (int[] levels : cases) {
                ItemStack axe = levels[0] == 0 ? new ItemStack(Items.WOODEN_AXE)
                        : bench.item(Items.WOODEN_AXE, CustomEnchantments.CLEAVING.key(), levels[0]);
                husk.setItemSlot(EquipmentSlot.MAINHAND, axe);
                ItemStack shield = levels[1] == 0 ? block(bench) : block(bench, CustomEnchantments.BRACE.key(), levels[1]);
                husk.doHurtTarget(helper.getLevel(), bench.player);
                bench.equal(ticksDisabled(bench, shield), levels[2], "ticks with Cleaving " + levels[0] + " against Brace " + levels[1]);
            }
            husk.setItemSlot(EquipmentSlot.MAINHAND, bench.item(Items.WOODEN_SWORD, CustomEnchantments.CLEAVING.key(), 3));
            ItemStack shield = block(bench);
            husk.doHurtTarget(helper.getLevel(), bench.player);
            bench.equal(ticksDisabled(bench, shield), 0, "ticks for a weapon that doesn't disable shields");
            husk.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void spikesHurtWhoHitsTheShield(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (int level = 1; level <= 3; level++) {
                Mob husk = inFront(helper, EntityTypes.HUSK, 1);
                husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
                float before = husk.getHealth();
                float own = bench.player.getHealth();
                ItemStack shield = block(bench, CustomEnchantments.SPIKES.key(), level, CustomEnchantments.BRACE.key(), 1);
                husk.doHurtTarget(helper.getLevel(), bench.player);
                bench.equal(before - husk.getHealth(), (float) level, "damage to the attacker at level " + level);
                bench.equal(bench.player.getHealth(), own, "health behind the shield");
                bench.equal(Bench.points(shield, CustomEnchantments.BRACE.key()), 1, "progress of Brace for a block");
                if (level < 3) {
                    bench.equal(Bench.points(shield, CustomEnchantments.SPIKES.key()), 1, "progress of Spikes for a block");
                }
                husk.discard();
            }
            Mob husk = inFront(helper, EntityTypes.HUSK, 1);
            ItemStack shield = block(bench, CustomEnchantments.SPIKES.key(), 2);
            Bench.with(CustomEnchantments.SPIKES.setting(), false, () -> husk.doHurtTarget(helper.getLevel(), bench.player));
            bench.equal(husk.getHealth(), husk.getMaxHealth(), "health of the attacker with Spikes switched off");
            bench.equal(Bench.points(shield, CustomEnchantments.SPIKES.key()), 0, "progress with Spikes switched off");
            husk.discard();
        }
        helper.succeed();
    }

    /** An arrow on its way to the player from someone four blocks away. */
    private static Arrow shoot(Bench bench, Entity shooter) {
        Arrow arrow = new Arrow(EntityTypes.ARROW, bench.helper.getLevel());
        arrow.setOwner(shooter);
        arrow.setPos(bench.player.getX(), bench.player.getEyeY() - 0.3, bench.player.getZ() + 2.5);
        arrow.shoot(0, 0, -1, 1.6F, 0);
        bench.helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    private static void fly(AbstractArrow arrow) {
        for (int tick = 0; tick < 20 && arrow.isAlive(); tick++) {
            arrow.tick();
        }
    }

    @GameTest
    public void reflectSendsArrowsBack(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (int level = 0; level <= 3; level++) {
                Mob skeleton = inFront(helper, EntityTypes.SKELETON, 4);
                ItemStack shield = level == 0 ? block(bench) : block(bench, CustomEnchantments.REFLECT.key(), level);
                Arrow arrow = shoot(bench, skeleton);
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                fly(arrow);
                bench.equal(skeleton.getHealth() < skeleton.getMaxHealth(), level > 0, "the skeleton is hit by its own arrow at level " + level);
                if (level > 0) {
                    bench.isTrue(skeleton.getLastDamageSource().getEntity() == bench.player, "the hit should count as the player's");
                }
                if (level > 0 && level < 3) {
                    bench.equal(Bench.points(shield, CustomEnchantments.REFLECT.key()), 1, "progress for a block");
                }
                arrow.discard();
                skeleton.discard();
            }

            // From a dispenser there is nobody to aim at.
            block(bench, CustomEnchantments.REFLECT.key(), 3);
            Arrow arrow = shoot(bench, null);
            for (int tick = 0; tick < 4 && arrow.getOwner() == null; tick++) {
                arrow.tick();
            }
            Vec3 movement = arrow.getDeltaMovement();
            bench.isTrue(movement.z > 1, "an arrow from nobody should fly back the way it came, but moves " + movement);
            bench.equal(arrow.pickup, AbstractArrow.Pickup.DISALLOWED, "who may pick it up");
            arrow.discard();

            Mob skeleton = inFront(helper, EntityTypes.SKELETON, 4);
            Bench.with(CustomEnchantments.REFLECT.setting(), false, () -> {
                block(bench, CustomEnchantments.REFLECT.key(), 3);
                Arrow plain = shoot(bench, skeleton);
                fly(plain);
                bench.equal(skeleton.getHealth(), skeleton.getMaxHealth(), "health of the skeleton with Reflect switched off");
                plain.discard();
            });
            skeleton.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void aShieldCanBeFinished(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (CustomEnchantment custom : new CustomEnchantment[] {CustomEnchantments.REFLECT, CustomEnchantments.SPIKES, CustomEnchantments.BRACE}) {
                bench.isTrue(bench.enchantment(custom.key()).value().canEnchant(new ItemStack(Items.SHIELD)), custom.key().identifier() + " goes on shields");
            }
            ItemStack shield = bench.item(Items.SHIELD, Enchantments.UNBREAKING, 5, CustomEnchantments.SPIKES.key(), 3);
            bench.isTrue(Pinnacle.isReady(shield, helper.getLevel().registryAccess()), "with Spikes at its maximum there is something to raise");
        }
        helper.succeed();
    }
}
