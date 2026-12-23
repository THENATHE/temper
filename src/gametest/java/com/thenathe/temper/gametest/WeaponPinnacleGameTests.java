package com.thenathe.temper.gametest;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.SummonEntityEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The pinnacle behaviours of weapons, each with its switch on and off. */
public class WeaponPinnacleGameTests {
    private static final int LONG_USE = 72000 - 40;
    /** Straight ahead of the player at the bench, at the height of a shot. */
    private static final BlockPos TARGET = new BlockPos(2, 2, 5);
    private static final BlockPos PREY = new BlockPos(2, 1, 4);

    @SuppressWarnings("unchecked")
    private static Setting<Boolean> behaviour(String name) {
        return (Setting<Boolean>) Settings.byKey("pinnacle." + name);
    }

    private static <T extends Entity> List<T> nearby(Bench bench, Class<T> type) {
        return bench.helper.getLevel().getEntitiesOfClass(type, new AABB(bench.player.blockPosition()).inflate(6));
    }

    private static void clear(Bench bench) {
        for (Class<? extends Entity> type : List.of(ItemEntity.class, ExperienceOrb.class, AbstractArrow.class, PrimedTnt.class, LightningBolt.class, Mob.class)) {
            nearby(bench, type).forEach(Entity::discard);
        }
    }

    private static <T extends Mob> T prey(Bench bench, EntityType<T> type) {
        T mob = bench.helper.spawn(type, PREY);
        mob.setNoAi(true);
        mob.setOnGround(true);
        return mob;
    }

    /** A creature high enough to be hit by what is thrown or shot straight ahead. */
    private static Mob target(Bench bench, BlockPos pos) {
        Mob cow = prey(bench, EntityTypes.COW);
        cow.setNoGravity(true);
        cow.setPos(Vec3.atBottomCenterOf(bench.helper.absolutePos(pos)).add(0, 0.6, 0));
        return cow;
    }

    private static DamageSource blow(Bench bench) {
        return bench.player.damageSources().playerAttack(bench.player);
    }

    /** Kills a creature with the held item and gives what it dropped. */
    private static List<ItemStack> kill(Bench bench, EntityType<? extends Mob> type) {
        clear(bench);
        prey(bench, type).hurtServer(bench.helper.getLevel(), blow(bench), 1000);
        List<ItemStack> drops = nearby(bench, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
        clear(bench);
        return drops;
    }

    private static int count(List<ItemStack> drops, Item item) {
        return (int) drops.stream().filter(stack -> stack.is(item)).count();
    }

    private static AbstractArrow shoot(Bench bench, ItemStack bow) {
        clear(bench);
        bench.player.getInventory().setItem(9, new ItemStack(Items.ARROW, 64));
        bench.hold(bow);
        bow.releaseUsing(bench.helper.getLevel(), bench.player, LONG_USE);
        List<AbstractArrow> shot = nearby(bench, AbstractArrow.class);
        bench.equal(shot.size(), 1, "arrows in the air");
        return shot.getFirst();
    }

    private static void fly(Entity projectile) {
        for (int i = 0; i < 10 && !projectile.isRemoved(); i++) {
            projectile.tick();
        }
    }

    // Flame

    private static boolean lightsInRain(Bench bench, int flame) {
        BlockPos beside = TARGET.east();
        bench.helper.setBlock(TARGET, Blocks.STONE);
        bench.helper.setBlock(beside, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        AbstractArrow arrow = shoot(bench, bench.item(Items.BOW, Enchantments.FLAME, flame));
        arrow.clearFire();
        fly(arrow);
        return bench.helper.getBlockState(beside).getValue(BlockStateProperties.LIT);
    }

    private static int primedTnt(Bench bench, int flame) {
        bench.helper.setBlock(TARGET, Blocks.TNT);
        AbstractArrow arrow = shoot(bench, bench.item(Items.BOW, Enchantments.FLAME, flame));
        arrow.clearFire();
        fly(arrow);
        int primed = nearby(bench, PrimedTnt.class).size();
        clear(bench);
        return primed;
    }

    private static int burnTicks(Bench bench, int flame) {
        bench.helper.setBlock(TARGET, Blocks.AIR);
        clear(bench);
        AbstractArrow arrow = shoot(bench, bench.item(Items.BOW, Enchantments.FLAME, flame));
        Mob cow = target(bench, PREY);
        fly(arrow);
        return cow.getRemainingFireTicks();
    }

    @GameTest
    public void flameTwoLightsBlocksAndBurnsLonger(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.isTrue(!lightsInRain(bench, 1), "Flame I shouldn't light a campfire beside its target");
            bench.isTrue(lightsInRain(bench, 2), "Flame II should");
            bench.equal(primedTnt(bench, 1), 0, "TNT set off by a Flame I arrow that went out");
            bench.equal(primedTnt(bench, 2), 1, "TNT set off by a Flame II arrow that went out");
            bench.equal(burnTicks(bench, 1), 100, "burning with Flame I");
            bench.equal(burnTicks(bench, 2), 200, "burning with Flame II");
            Bench.with(behaviour("flame"), false, () -> {
                bench.equal(burnTicks(bench, 2), 100, "burning, switched off");
                bench.isTrue(!lightsInRain(bench, 2), "switched off, it shouldn't light the campfire");
            });
            clear(bench);
        }
        helper.succeed();
    }

    // Multishot, Piercing and Quick Charge

    private static List<AbstractArrow> shootCrossbow(Bench bench, ItemStack crossbow) {
        clear(bench);
        bench.player.getInventory().setItem(9, new ItemStack(Items.ARROW, 64));
        bench.hold(crossbow);
        // Crossbows aim where the head points, which the bench leaves alone.
        bench.player.setYHeadRot(0);
        crossbow.getItem().onUseTick(bench.helper.getLevel(), bench.player, crossbow, LONG_USE);
        bench.isTrue(CrossbowItem.isCharged(crossbow), "the crossbow should be loaded");
        crossbow.use(bench.helper.getLevel(), bench.player, InteractionHand.MAIN_HAND);
        return nearby(bench, AbstractArrow.class);
    }

    @GameTest
    public void multishotTwoShootsFiveBolts(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(shootCrossbow(bench, bench.item(Items.CROSSBOW, Enchantments.MULTISHOT, 1)).size(), 3, "bolts with Multishot I");
            List<AbstractArrow> bolts = shootCrossbow(bench, bench.item(Items.CROSSBOW, Enchantments.MULTISHOT, 2));
            bench.equal(bolts.size(), 5, "bolts with Multishot II");
            bench.equal(bolts.stream().filter(bolt -> bolt.pickup == AbstractArrow.Pickup.ALLOWED).count(), 1L, "bolts that can be picked up");
            bench.equal(bench.player.getInventory().getItem(9).getCount(), 63, "arrows left");
            clear(bench);
        }
        helper.succeed();
    }

    /** What is left of a bolt that hits more creatures than it can go through. */
    private static int boltsLeft(Bench bench, int piercing) {
        AbstractArrow bolt = shootCrossbow(bench, bench.item(Items.CROSSBOW, Enchantments.PIERCING, piercing)).getFirst();
        for (int i = 0; i < 8; i++) {
            target(bench, PREY);
        }
        fly(bolt);
        bench.isTrue(bolt.isRemoved(), "the bolt should have spent itself on the cows");
        int left = count(nearby(bench, ItemEntity.class).stream().map(ItemEntity::getItem).toList(), Items.ARROW);
        clear(bench);
        return left;
    }

    @GameTest
    public void piercingFiveNeverLosesABolt(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(boltsLeft(bench, 4), 0, "bolts left with Piercing IV");
            bench.equal(boltsLeft(bench, 5), 1, "bolts left with Piercing V");
            Bench.with(behaviour("piercing"), false, () -> bench.equal(boltsLeft(bench, 5), 0, "bolts left, switched off"));
        }
        helper.succeed();
    }

    private static boolean reloads(Bench bench, int quickCharge, int ticks) {
        ItemStack crossbow = bench.item(Items.CROSSBOW, Enchantments.QUICK_CHARGE, quickCharge);
        bench.player.getInventory().clearContent();
        bench.player.setItemSlot(EquipmentSlot.OFFHAND, crossbow);
        bench.player.getInventory().setItem(9, new ItemStack(Items.ARROW, 2));
        for (int i = 0; i < ticks; i++) {
            bench.player.doTick();
        }
        boolean loaded = CrossbowItem.isCharged(crossbow);
        bench.equal(bench.player.getInventory().getItem(9).getCount(), loaded ? 1 : 2, "arrows left");
        return loaded;
    }

    @GameTest
    public void quickChargeFourReloadsInTheOffHand(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.isTrue(!reloads(bench, 3, 60), "Quick Charge III shouldn't load by itself");
            bench.isTrue(!reloads(bench, 4, 15), "Quick Charge IV should take a second");
            bench.isTrue(reloads(bench, 4, 25), "Quick Charge IV should have loaded by itself");
            Bench.with(behaviour("quick_charge"), false, () -> bench.isTrue(!reloads(bench, 4, 60), "nor should it while switched off"));

            bench.player.getInventory().clearContent();
            ItemStack inMainHand = bench.hold(bench.item(Items.CROSSBOW, Enchantments.QUICK_CHARGE, 4));
            bench.player.getInventory().setItem(9, new ItemStack(Items.ARROW));
            for (int i = 0; i < 60; i++) {
                bench.player.doTick();
            }
            bench.isTrue(!CrossbowItem.isCharged(inMainHand), "the one in the main hand is loaded by hand");
        }
        helper.succeed();
    }

    // Punch and Knockback

    private static double pushed(Bench bench, int punch, boolean sneaking) {
        bench.helper.setBlock(TARGET, Blocks.AIR);
        bench.player.setShiftKeyDown(sneaking);
        AbstractArrow arrow = shoot(bench, bench.item(Items.BOW, Enchantments.PUNCH, punch));
        bench.player.setShiftKeyDown(false);
        Mob cow = target(bench, PREY);
        fly(arrow);
        double movement = cow.getDeltaMovement().z;
        clear(bench);
        return movement;
    }

    @GameTest
    public void punchThreePullsWhenShotSneaking(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.isTrue(pushed(bench, 2, true) > 0, "Punch II should push");
            bench.isTrue(pushed(bench, 3, false) > 0, "Punch III should push from standing");
            bench.isTrue(pushed(bench, 3, true) < -0.3, "Punch III should pull when shot sneaking");
            Bench.with(behaviour("punch"), false, () -> bench.isTrue(pushed(bench, 3, true) > 0, "switched off, it should push"));
        }
        helper.succeed();
    }

    private static double lifted(Bench bench, Item weapon, int knockback) {
        clear(bench);
        bench.hold(bench.item(weapon, Enchantments.KNOCKBACK, knockback));
        Mob cow = prey(bench, EntityTypes.COW);
        bench.player.attack(cow);
        double movement = cow.getDeltaMovement().y;
        clear(bench);
        return movement;
    }

    @GameTest
    public void knockbackThreeThrowsUp(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item weapon : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.TRIDENT, Items.DIAMOND_SPEAR)) {
                double before = lifted(bench, weapon, 2);
                bench.isTrue(before <= 0.41, weapon + " with Knockback II lifts by " + before);
                double after = lifted(bench, weapon, 3);
                bench.isTrue(after > 0.6, weapon + " with Knockback III lifts by " + after);
            }
            Bench.with(behaviour("knockback"), false,
                    () -> bench.isTrue(lifted(bench, Items.DIAMOND_SWORD, 3) <= 0.41, "switched off, it shouldn't throw up"));
        }
        helper.succeed();
    }

    // Channeling, Riptide and Loyalty

    private static ItemEntity strike(Bench bench, int channeling) {
        clear(bench);
        ServerLevel level = bench.helper.getLevel();
        bench.player.setHealth(20);
        bench.player.clearFire();
        ItemStack trident = bench.item(Items.TRIDENT, Enchantments.CHANNELING, channeling);
        Vec3 spot = bench.player.position().add(0, 0, 1);
        ItemEntity drop = new ItemEntity(level, spot.x, spot.y, spot.z, new ItemStack(Items.BEEF));
        level.addFreshEntity(drop);
        new SummonEntityEffect(HolderSet.direct(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(EntityTypes.LIGHTNING_BOLT)), false)
                .apply(level, 1, new EnchantedItemInUse(trident, EquipmentSlot.MAINHAND, bench.player), bench.player, spot);
        List<LightningBolt> bolts = nearby(bench, LightningBolt.class);
        bench.equal(bolts.size(), 1, "bolts of lightning");
        while (!bolts.getFirst().isRemoved()) {
            bolts.getFirst().tick();
        }
        return drop;
    }

    private static boolean isAnythingBurning(Bench bench) {
        BlockPos center = bench.player.blockPosition();
        return BlockPos.betweenClosedStream(center.offset(-3, -1, -3), center.offset(3, 3, 3))
                .anyMatch(pos -> bench.helper.getLevel().getBlockState(pos).is(Blocks.FIRE));
    }

    @GameTest
    public void channelingTwoSparesThrowerAndDrops(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemEntity spared = strike(bench, 2);
            bench.isTrue(spared.isAlive() && !spared.isOnFire(), "Channeling II should leave the drops alone");
            bench.equal(bench.player.getHealth(), 20.0F, "health after Channeling II");
            bench.isTrue(!isAnythingBurning(bench), "Channeling II should start no fires");
            Mob cow = prey(bench, EntityTypes.COW);
            float before = cow.getHealth();
            new SummonEntityEffect(HolderSet.direct(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(EntityTypes.LIGHTNING_BOLT)), false).apply(helper.getLevel(), 1,
                    new EnchantedItemInUse(bench.item(Items.TRIDENT, Enchantments.CHANNELING, 2), EquipmentSlot.MAINHAND, bench.player), cow, cow.position());
            nearby(bench, LightningBolt.class).forEach(LightningBolt::tick);
            nearby(bench, LightningBolt.class).forEach(LightningBolt::tick);
            bench.isTrue(cow.getHealth() < before, "its target should be hurt");

            Bench.with(behaviour("channeling"), false, () -> {
                ItemEntity burnt = strike(bench, 2);
                bench.isTrue(!burnt.isAlive() || burnt.isOnFire(), "switched off, the drops should burn");
                bench.isTrue(bench.player.getHealth() < 20, "switched off, the thrower should be hurt");
            });
            BlockPos center = bench.player.blockPosition();
            BlockPos.betweenClosedStream(center.offset(-3, -1, -3), center.offset(3, 3, 3))
                    .filter(pos -> helper.getLevel().getBlockState(pos).is(Blocks.FIRE)).map(BlockPos::immutable).toList()
                    .forEach(pos -> helper.getLevel().removeBlock(pos, false));
            clear(bench);
        }
        helper.succeed();
    }

    private static double launch(Bench bench, int riptide, boolean onGround) {
        ItemStack trident = bench.hold(bench.item(Items.TRIDENT, Enchantments.RIPTIDE, riptide));
        bench.player.setDeltaMovement(Vec3.ZERO);
        bench.player.setOnGround(onGround);
        trident.releaseUsing(bench.helper.getLevel(), bench.player, LONG_USE);
        return bench.player.getDeltaMovement().length();
    }

    @GameTest
    public void riptideFourWorksOnLand(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack charged = bench.hold(bench.item(Items.TRIDENT, Enchantments.RIPTIDE, 3));
            bench.isTrue(!charged.use(helper.getLevel(), bench.player, InteractionHand.MAIN_HAND).consumesAction(), "Riptide III shouldn't charge on land");
            charged = bench.hold(bench.item(Items.TRIDENT, Enchantments.RIPTIDE, 4));
            bench.isTrue(charged.use(helper.getLevel(), bench.player, InteractionHand.MAIN_HAND).consumesAction(), "Riptide IV should");
            bench.player.stopUsingItem();

            bench.equal(launch(bench, 3, true), 0.0, "launch with Riptide III");
            bench.isTrue(Math.abs(launch(bench, 4, true) - 1.5) < 0.01, "Riptide IV should launch at half the strength of III");
            bench.equal(launch(bench, 4, false), 0.0, "launch from the air");
            Bench.with(behaviour("riptide"), false, () -> bench.equal(launch(bench, 4, true), 0.0, "launch, switched off"));
        }
        helper.succeed();
    }

    private static ThrownTrident throwAtCow(Bench bench, int loyalty) {
        clear(bench);
        bench.player.getInventory().clearContent();
        ItemStack trident = bench.hold(bench.item(Items.TRIDENT, Enchantments.LOYALTY, loyalty));
        trident.releaseUsing(bench.helper.getLevel(), bench.player, LONG_USE);
        List<ThrownTrident> thrown = nearby(bench, ThrownTrident.class);
        bench.equal(thrown.size(), 1, "tridents in the air");
        Mob cow = target(bench, new BlockPos(2, 1, 6));
        cow.setHealth(1);
        for (int i = 0; i < 5 && cow.isAlive(); i++) {
            thrown.getFirst().tick();
        }
        bench.isTrue(!cow.isAlive(), "the trident should have killed the cow");
        return thrown.getFirst();
    }

    private static double farthestDrop(Bench bench) {
        List<Entity> drops = new ArrayList<>(nearby(bench, ItemEntity.class));
        drops.addAll(nearby(bench, ExperienceOrb.class));
        bench.isTrue(nearby(bench, ExperienceOrb.class).size() > 0 && drops.size() > 1, "the cow should leave beef and experience");
        return drops.stream().mapToDouble(drop -> drop.distanceTo(bench.player)).max().orElseThrow();
    }

    private static double farthestDropAfterReturn(Bench bench, int loyalty) {
        ThrownTrident trident = throwAtCow(bench, loyalty);
        for (int i = 0; i < 200 && !trident.isRemoved(); i++) {
            trident.tick();
            if (trident.position().distanceTo(bench.player.getEyePosition()) < 1.5) {
                trident.playerTouch(bench.player);
            }
        }
        bench.isTrue(!bench.carried(Items.TRIDENT).isEmpty(), "the trident should have come back");
        double farthest = farthestDrop(bench);
        clear(bench);
        return farthest;
    }

    @GameTest
    public void loyaltyFourBringsTheDrops(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.isTrue(farthestDropAfterReturn(bench, 3) > 3, "Loyalty III should leave the drops where they fell");
            double farthest = farthestDropAfterReturn(bench, 4);
            bench.isTrue(farthest < 1, "Loyalty IV should bring them, but one is " + farthest + " blocks away");
            Bench.with(behaviour("loyalty"), false,
                    () -> bench.isTrue(farthestDropAfterReturn(bench, 4) > 3, "switched off, it should leave them"));

            ThrownTrident lost = throwAtCow(bench, 4);
            lost.tick();
            lost.discard();
            farthestDrop(bench);
            clear(bench);
        }
        helper.succeed();
    }

    // Fire Aspect

    private static boolean use(Bench bench, ItemStack weapon, BlockPos pos, boolean sneaking) {
        bench.player.setShiftKeyDown(sneaking);
        BlockPos clicked = bench.helper.absolutePos(pos);
        var result = weapon.useOn(new UseOnContext(bench.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false)));
        bench.player.setShiftKeyDown(false);
        return result.consumesAction();
    }

    private static boolean lights(Bench bench, ItemStack weapon, Block block) {
        bench.helper.setBlock(PREY, block.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        use(bench, weapon, PREY, false);
        return bench.helper.getBlockState(PREY).getValue(BlockStateProperties.LIT);
    }

    @GameTest
    public void fireAspectThreeLightsThings(GameTestHelper helper) {
        BlockPos floor = new BlockPos(5, 1, 5);
        try (Bench bench = new Bench(helper)) {
            for (Item item : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.TRIDENT, Items.MACE, Items.DIAMOND_SPEAR)) {
                ItemStack second = bench.hold(bench.item(item, Enchantments.FIRE_ASPECT, 2));
                bench.isTrue(!lights(bench, second, Blocks.CAMPFIRE), item + " with Fire Aspect II shouldn't light a campfire");
                ItemStack third = bench.hold(bench.item(item, Enchantments.FIRE_ASPECT, 3));
                bench.isTrue(lights(bench, third, Blocks.CAMPFIRE), item + " with Fire Aspect III should light a campfire");
                bench.isTrue(lights(bench, third, Blocks.CANDLE), item + " should light a candle");
                bench.isTrue(lights(bench, third, Blocks.CANDLE_CAKE), item + " should light a candle on a cake");
                bench.equal(third.getDamageValue(), 3, "wear of " + item);
                Bench.with(behaviour("fire_aspect"), false,
                        () -> bench.isTrue(!lights(bench, third, Blocks.CAMPFIRE), "switched off, " + item + " shouldn't light a campfire"));

                clear(bench);
                helper.setBlock(PREY, Blocks.TNT);
                bench.isTrue(use(bench, third, PREY, false), item + " should set off TNT");
                bench.equal(nearby(bench, PrimedTnt.class).size(), 1, "TNT set off by " + item);
                clear(bench);

                helper.setBlock(floor, Blocks.STONE);
                bench.isTrue(!use(bench, third, floor, false), item + " shouldn't light the ground from standing");
                bench.isTrue(use(bench, third, floor, true), item + " should light the ground when sneaking");
                helper.assertBlockPresent(Blocks.FIRE, floor.above());
                helper.setBlock(floor.above(), Blocks.AIR);
            }
            helper.setBlock(PREY, Blocks.AIR);
        }
        helper.succeed();
    }

    // Bane of Arthropods, Breach, Density and Sweeping Edge

    private static float damage(Bench bench, ItemStack weapon, Entity victim) {
        return EnchantmentHelper.modifyDamage(bench.helper.getLevel(), weapon, victim, blow(bench), 1) - 1;
    }

    @GameTest
    public void baneSixWorksOnMoreCreatures(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item item : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.TRIDENT, Items.DIAMOND_SPEAR)) {
                ItemStack fifth = bench.item(item, Enchantments.BANE_OF_ARTHROPODS, 5);
                ItemStack sixth = bench.item(item, Enchantments.BANE_OF_ARTHROPODS, 6);
                clear(bench);
                Mob guardian = prey(bench, EntityTypes.GUARDIAN);
                bench.equal(damage(bench, fifth, guardian), 0.0F, "V against a guardian");
                bench.equal(damage(bench, sixth, guardian), 12.5F, "VI against a guardian");
                bench.equal(damage(bench, sixth, prey(bench, EntityTypes.SHULKER)), 12.5F, "VI against a shulker");
                bench.equal(damage(bench, sixth, prey(bench, EntityTypes.SPIDER)), 12.5F, "VI against a spider");
                bench.equal(damage(bench, sixth, prey(bench, EntityTypes.SILVERFISH)), 12.5F, "VI against a silverfish");
                bench.equal(damage(bench, sixth, prey(bench, EntityTypes.COW)), 0.0F, "VI against a cow");
                EnchantmentHelper.doPostAttackEffectsWithItemSource(helper.getLevel(), guardian, blow(bench), fifth);
                bench.isTrue(!guardian.hasEffect(MobEffects.SLOWNESS), "V shouldn't slow a guardian");
                EnchantmentHelper.doPostAttackEffectsWithItemSource(helper.getLevel(), guardian, blow(bench), sixth);
                bench.isTrue(guardian.hasEffect(MobEffects.SLOWNESS), "VI should slow a guardian");
                Bench.with(behaviour("bane_of_arthropods"), false, () -> {
                    bench.equal(damage(bench, sixth, guardian), 0.0F, "switched off, against a guardian");
                    bench.equal(damage(bench, sixth, prey(bench, EntityTypes.SPIDER)), 15.0F, "switched off, against a spider");
                });
            }
            clear(bench);
        }
        helper.succeed();
    }

    private static boolean disablesShield(Bench attacker, Bench defender, int breach) {
        attacker.hold(attacker.item(Items.MACE, Enchantments.BREACH, breach));
        ItemStack shield = new ItemStack(Items.SHIELD);
        defender.player.setItemSlot(EquipmentSlot.OFFHAND, shield);
        defender.player.getCooldowns().removeCooldown(defender.player.getCooldowns().getCooldownGroup(shield));
        defender.player.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 10; i++) {
            defender.player.doTick();
        }
        attacker.isTrue(defender.player.getItemBlockingWith() == shield, "the shield should be up");
        Vec3 behind = attacker.player.position().add(0, 0, 1.5);
        defender.player.snapTo(behind.x, behind.y, behind.z, 180, 0);
        defender.player.setYHeadRot(180);
        defender.player.applyItemBlocking(attacker.helper.getLevel(), blow(attacker), 5);
        return defender.player.getCooldowns().isOnCooldown(shield);
    }

    @GameTest
    public void breachFiveDisablesShields(GameTestHelper helper) {
        try (Bench attacker = new Bench(helper); Bench defender = new Bench(helper)) {
            attacker.isTrue(!disablesShield(attacker, defender, 4), "Breach IV shouldn't disable a shield");
            attacker.isTrue(disablesShield(attacker, defender, 5), "Breach V should");
            Bench.with(behaviour("breach"), false,
                    () -> attacker.isTrue(!disablesShield(attacker, defender, 5), "nor should it while switched off"));
        }
        helper.succeed();
    }

    private static float smash(Bench bench, int density, double fallen) {
        ItemStack mace = bench.hold(bench.item(Items.MACE, Enchantments.DENSITY, density));
        bench.player.fallDistance = fallen;
        float bonus = mace.getItem().getAttackDamageBonus(bench.player, 0, blow(bench));
        bench.player.fallDistance = 0;
        return bonus;
    }

    @GameTest
    public void densitySixHasAFloor(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(smash(bench, 6, 1), 0.0F, "a hop, which is no smash attack");
            bench.equal(smash(bench, 6, 2), smash(bench, 5, 4), "a fall of 2 with VI against one of 4 with V");
            bench.equal(smash(bench, 6, 10), smash(bench, 5, 10), "a fall of 10 with VI against V");
            Bench.with(Settings.PINNACLE_DENSITY_FLOOR, 6.0, () -> bench.equal(smash(bench, 6, 2), smash(bench, 5, 6), "with a floor of 6"));
            Bench.with(behaviour("density"), false, () -> {
                bench.equal(smash(bench, 6, 2), 8 + 3.0F * 2, "a fall of 2, switched off");
                bench.isTrue(smash(bench, 6, 10) > smash(bench, 5, 10), "switched off, VI should be stronger than V");
            });
        }
        helper.succeed();
    }

    private static void waitTicks(Bench bench, int ticks) {
        for (int i = 0; i < ticks; i++) {
            bench.player.tickCount++;
            bench.player.doTick();
        }
    }

    private static float delayAfterSweep(Bench bench, int sweepingEdge) {
        clear(bench);
        bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.SWEEPING_EDGE, sweepingEdge));
        waitTicks(bench, 20);
        bench.player.resetAttackStrengthTicker();
        waitTicks(bench, 20);
        bench.player.setOnGround(true);
        bench.player.setDeltaMovement(Vec3.ZERO);
        float before = bench.player.getCurrentItemAttackStrengthDelay();
        bench.player.attack(prey(bench, EntityTypes.COW));
        bench.player.resetAttackStrengthTicker();
        float ratio = bench.player.getCurrentItemAttackStrengthDelay() / before;
        waitTicks(bench, 5);
        bench.player.resetAttackStrengthTicker();
        bench.equal(bench.player.getCurrentItemAttackStrengthDelay(), before, "delay after swinging at nothing");
        clear(bench);
        return ratio;
    }

    @GameTest
    public void sweepingEdgeFourRecoversSooner(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.equal(delayAfterSweep(bench, 3), 1.0F, "delay with Sweeping Edge III");
            bench.isTrue(Math.abs(delayAfterSweep(bench, 4) - 0.8F) < 0.001F, "Sweeping Edge IV should shorten the delay by a fifth");
            Bench.with(behaviour("sweeping_edge"), false, () -> bench.equal(delayAfterSweep(bench, 4), 1.0F, "delay, switched off"));
        }
        helper.succeed();
    }

    // Looting and Sharpness

    private static int blazesWithoutRod(Bench bench, int looting) {
        bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.LOOTING, looting));
        int without = 0;
        for (int i = 0; i < 150; i++) {
            List<ItemStack> drops = kill(bench, EntityTypes.BLAZE);
            if (count(drops, Items.BLAZE_ROD) == 0) {
                without++;
            }
        }
        return without;
    }

    @GameTest
    public void lootingFourAlwaysDropsRareOnes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.isTrue(blazesWithoutRod(bench, 3) > 0, "with Looting III some blazes should drop nothing");
            bench.equal(blazesWithoutRod(bench, 4), 0, "blazes without a rod with Looting IV");
            Bench.with(behaviour("looting"), false,
                    () -> bench.isTrue(blazesWithoutRod(bench, 4) > 0, "switched off, some should drop nothing"));

            bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.LOOTING, 4));
            int skulls = 0;
            for (int i = 0; i < 20; i++) {
                skulls += count(kill(bench, EntityTypes.WITHER_SKELETON), Items.WITHER_SKELETON_SKULL);
            }
            bench.isTrue(skulls < 20, "skulls should stay a matter of luck");
        }
        helper.succeed();
    }

    private static ItemStack sharp(Bench bench, Item item, int level) {
        return bench.hold(bench.item(item, Enchantments.SHARPNESS, level));
    }

    @GameTest
    public void butcherGivesOneMoreMeat(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            sharp(bench, Items.DIAMOND_SWORD, 5);
            bench.equal(count(kill(bench, EntityTypes.COW), Items.BEEF), 1, "stacks of beef with Sharpness V");
            sharp(bench, Items.DIAMOND_SWORD, 6);
            bench.equal(count(kill(bench, EntityTypes.COW), Items.BEEF), 2, "stacks of beef with Butcher");
            for (int i = 0; i < 10; i++) {
                bench.isTrue(count(kill(bench, EntityTypes.ZOMBIE), Items.ROTTEN_FLESH) <= 1, "Butcher shouldn't touch rotten flesh");
            }
            for (Item other : List.of(Items.DIAMOND_AXE, Items.TRIDENT, Items.DIAMOND_SPEAR)) {
                sharp(bench, other, 6);
                bench.equal(count(kill(bench, EntityTypes.COW), Items.BEEF), 1, "stacks of beef with " + other);
            }
            sharp(bench, Items.DIAMOND_SWORD, 6);
            Bench.with(behaviour("butcher"), false,
                    () -> bench.equal(count(kill(bench, EntityTypes.COW), Items.BEEF), 1, "stacks of beef, switched off"));
        }
        helper.succeed();
    }

    @GameTest
    public void beheadingTakesHeads(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PINNACLE_BEHEADING_PERCENT, 100, () -> {
                sharp(bench, Items.DIAMOND_AXE, 6);
                bench.equal(count(kill(bench, EntityTypes.ZOMBIE), Items.ZOMBIE_HEAD), 1, "zombie heads");
                bench.equal(count(kill(bench, EntityTypes.CREEPER), Items.CREEPER_HEAD), 1, "creeper heads");
                bench.equal(count(kill(bench, EntityTypes.PIGLIN), Items.PIGLIN_HEAD), 1, "piglin heads");
                sharp(bench, Items.DIAMOND_AXE, 5);
                bench.equal(count(kill(bench, EntityTypes.ZOMBIE), Items.ZOMBIE_HEAD), 0, "zombie heads with Sharpness V");
                sharp(bench, Items.DIAMOND_SWORD, 6);
                bench.equal(count(kill(bench, EntityTypes.ZOMBIE), Items.ZOMBIE_HEAD), 0, "zombie heads with a sword");
                sharp(bench, Items.DIAMOND_AXE, 6);
                Bench.with(behaviour("beheading"), false,
                        () -> bench.equal(count(kill(bench, EntityTypes.ZOMBIE), Items.ZOMBIE_HEAD), 0, "zombie heads, switched off"));
            });
            Bench.with(Settings.PINNACLE_BEHEADING_PERCENT, 0,
                    () -> bench.equal(count(kill(bench, EntityTypes.ZOMBIE), Items.ZOMBIE_HEAD), 0, "zombie heads at 0%"));
        }
        helper.succeed();
    }

    /** Sharpness V adds 3, and each level half a point. */
    @GameTest
    public void sharpnessDependsOnWhatItIsOn(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Mob cow = prey(bench, EntityTypes.COW);
            for (Item item : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE)) {
                bench.equal(damage(bench, sharp(bench, item, 5), cow), 3.0F, "damage of V on " + item);
                bench.equal(damage(bench, sharp(bench, item, 6), cow), 3.0F, "damage of VI on " + item + ", which has a behaviour instead");
                bench.isTrue(Pinnacle.isPinnacle(sharp(bench, item, 6)), item + " should still count as raised");
            }
            for (Item item : List.of(Items.TRIDENT, Items.DIAMOND_SPEAR)) {
                ItemStack sixth = sharp(bench, item, 6);
                bench.isTrue(!BehaviourPinnacles.has(sixth, Enchantments.SHARPNESS), item + " shouldn't have a behaviour");
                bench.equal(damage(bench, sixth, cow), 3.5F, "damage of VI on " + item);
            }
            Bench.with(behaviour("butcher"), false, () -> {
                bench.equal(damage(bench, sharp(bench, Items.DIAMOND_SWORD, 6), cow), 3.5F, "damage on a sword without Butcher");
                bench.equal(damage(bench, sharp(bench, Items.DIAMOND_AXE, 6), cow), 3.0F, "damage on an axe, whose switch is another");
            });
            clear(bench);
        }
        helper.succeed();
    }

    private static boolean canRaise(Bench bench, Item item, ResourceKey<Enchantment> key, int level) {
        ItemStack stack = bench.item(item, key, level);
        return Pinnacle.raise(stack, Optional.empty(), bench.helper.getLevel().registryAccess(), bench.helper.getLevel().getRandom()).isPresent();
    }

    /** One on the list of exclusions can be picked for its behaviour, so only on the items that have it. */
    @GameTest
    public void exclusionsLookAtTheItem(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.PINNACLE_EXCLUDED, List.of(Enchantments.SHARPNESS.identifier(), Enchantments.FIRE_ASPECT.identifier()), () -> {
                bench.isTrue(canRaise(bench, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5), "Sharpness should be picked on a sword");
                bench.isTrue(canRaise(bench, Items.DIAMOND_AXE, Enchantments.SHARPNESS, 5), "Sharpness should be picked on an axe");
                bench.isTrue(!canRaise(bench, Items.DIAMOND_SPEAR, Enchantments.SHARPNESS, 5), "Sharpness shouldn't be picked on a spear");
                bench.isTrue(canRaise(bench, Items.TRIDENT, Enchantments.FIRE_ASPECT, 2), "Fire Aspect should be picked on a trident");
                Bench.with(behaviour("butcher"), false,
                        () -> bench.isTrue(!canRaise(bench, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5), "nor on a sword without Butcher"));
            });
        }
        helper.succeed();
    }

    @GameTest
    public void sharpnessIsOnlyShownUnderAnotherName(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var sharpness = bench.enchantment(Enchantments.SHARPNESS);
            ItemStack sword = sharp(bench, Items.DIAMOND_SWORD, 6);
            ItemStack before = sword.copy();
            bench.equal(EnchantmentNames.of(sword, sharpness), Component.translatable("temper.pinnacle.butcher"), "name on a sword");
            String description = EnchantmentNames.ownDescription(sword, sharpness).orElseThrow().getString();
            bench.isTrue(description.endsWith("(Sharpness V)"), "the description should end with the real one: " + description);
            bench.isTrue(ItemStack.matches(sword, before), "naming it shouldn't change the item");
            bench.equal(sword.get(DataComponents.ENCHANTMENTS).getLevel(sharpness), 6, "Sharpness on the item");

            bench.equal(EnchantmentNames.of(sharp(bench, Items.DIAMOND_AXE, 6), sharpness), Component.translatable("temper.pinnacle.beheading"), "name on an axe");
            for (ItemStack plain : List.of(sharp(bench, Items.DIAMOND_SWORD, 5), sharp(bench, Items.DIAMOND_SPEAR, 6), sharp(bench, Items.TRIDENT, 6))) {
                bench.equal(EnchantmentNames.of(plain, sharpness), sharpness.value().description(), "name on " + plain);
            }
            Bench.with(behaviour("butcher"), false,
                    () -> bench.equal(EnchantmentNames.of(sword, sharpness), sharpness.value().description(), "name with Butcher switched off"));

            ItemStack resting = bench.item(Items.DIAMOND_SWORD, Enchantments.SMITE, 5);
            EnchantmentSwaps.rest(resting, Enchantments.SHARPNESS, 6);
            bench.equal(EnchantmentNames.of(resting, sharpness), Component.translatable("temper.pinnacle.butcher"), "name at rest");
        }
        helper.succeed();
    }

    /** With each behaviour, the enchantment itself works at its maximum; switched off, at the level on the item. */
    @GameTest
    public void everyWeaponBehaviourKeepsTheMaximum(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            record Case(String name, ResourceKey<Enchantment> key, List<Item> items) {
            }
            List<Item> melee = List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.TRIDENT, Items.DIAMOND_SPEAR);
            for (Case it : List.of(new Case("flame", Enchantments.FLAME, List.of(Items.BOW)), new Case("punch", Enchantments.PUNCH, List.of(Items.BOW)),
                    new Case("piercing", Enchantments.PIERCING, List.of(Items.CROSSBOW)), new Case("quick_charge", Enchantments.QUICK_CHARGE, List.of(Items.CROSSBOW)),
                    new Case("riptide", Enchantments.RIPTIDE, List.of(Items.TRIDENT)), new Case("loyalty", Enchantments.LOYALTY, List.of(Items.TRIDENT)),
                    new Case("breach", Enchantments.BREACH, List.of(Items.MACE)), new Case("density", Enchantments.DENSITY, List.of(Items.MACE)),
                    new Case("sweeping_edge", Enchantments.SWEEPING_EDGE, List.of(Items.DIAMOND_SWORD)), new Case("knockback", Enchantments.KNOCKBACK, melee),
                    new Case("looting", Enchantments.LOOTING, melee), new Case("fire_aspect", Enchantments.FIRE_ASPECT, melee),
                    new Case("bane_of_arthropods", Enchantments.BANE_OF_ARTHROPODS, melee))) {
                var enchantment = bench.enchantment(it.key());
                int maximum = enchantment.value().getMaxLevel();
                for (Item item : it.items()) {
                    ItemStack stack = bench.item(item, it.key(), maximum + 1);
                    bench.equal(EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack), maximum, it.name() + " on " + item);
                    bench.equal(bench.level(stack, it.key()), maximum + 1, "level that " + item + " shows for " + it.name());
                    bench.isTrue(BehaviourPinnacles.has(stack, it.key()), item + " should have the behaviour of " + it.name());
                    Bench.with(behaviour(it.name()), false, () -> bench.equal(EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack), maximum + 1,
                            it.name() + " on " + item + ", switched off"));
                }
            }
        }
        helper.succeed();
    }

    /** By then it has left the hand of its owner, where the game looks for Looting. */
    @GameTest
    public void aThrownTridentKillsWithItsLooting(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.getInventory().clearContent();
            for (int i = 0; i < 20; i++) {
                clear(bench);
                ItemStack trident = bench.item(Items.TRIDENT, Enchantments.LOOTING, 4);
                ThrownTrident thrown = new ThrownTrident(helper.getLevel(), bench.player, trident);
                LivingEntity blaze = prey(bench, EntityTypes.BLAZE);
                blaze.hurtServer(helper.getLevel(), bench.player.damageSources().trident(thrown, bench.player), 1000);
                List<ItemStack> drops = nearby(bench, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
                bench.equal(count(drops, Items.BLAZE_ROD), 1, "blaze rods");
            }
            clear(bench);
        }
        helper.succeed();
    }
}
