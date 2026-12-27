package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.compat.AttachedElytra;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRules.Problem;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Swiftness and Cushion, on elytra and on chestplates that Vanilla+ Features joined one to. */
public class ElytraEnchantmentGameTests {
    private static final CustomEnchantment SWIFTNESS = CustomEnchantments.SWIFTNESS;
    private static final CustomEnchantment CUSHION = CustomEnchantments.CUSHION;

    /** One tick of level flight southwards from the middle of the test, starting at this speed. */
    private static void glideOneTick(Bench bench, ItemStack wings, double speed) {
        bench.player.setItemSlot(EquipmentSlot.CHEST, wings);
        Vec3 start = Vec3.atBottomCenterOf(bench.helper.absolutePos(new BlockPos(2, 3, 2)));
        bench.player.snapTo(start.x, start.y, start.z, 0, 0);
        bench.player.setOnGround(false);
        bench.player.startFallFlying();
        bench.player.setDeltaMovement(0, 0, speed);
        bench.player.travel(Vec3.ZERO);
    }

    private static double speedAfterATick(Bench bench, ItemStack wings) {
        glideOneTick(bench, wings, 1);
        return bench.player.getDeltaMovement().z;
    }

    private static float hurtByWall(Bench bench, ItemStack wings) {
        for (int y = 2; y <= 6; y++) {
            bench.helper.setBlock(new BlockPos(2, y, 4), Blocks.STONE);
        }
        bench.player.setHealth(bench.player.getMaxHealth());
        bench.player.damageCooldownTime = 0;
        glideOneTick(bench, wings, 1.8);
        for (int y = 2; y <= 6; y++) {
            bench.helper.setBlock(new BlockPos(2, y, 4), Blocks.AIR);
        }
        return bench.player.getMaxHealth() - bench.player.getHealth();
    }

    private static void expectBoth(Bench bench, ItemStack wings, int level, String what) {
        double plainSpeed = speedAfterATick(bench, new ItemStack(Items.ELYTRA));
        double ratio = speedAfterATick(bench, wings.copy()) / plainSpeed;
        double expected = (1 - 0.01 * (1 - 0.08 * level)) / 0.99;
        bench.isTrue(Math.abs(ratio - expected) < 1.0E-5, what + ": speed kept is " + ratio + " of an elytra's, expected " + expected);

        float plainDamage = hurtByWall(bench, new ItemStack(Items.ELYTRA));
        bench.isTrue(plainDamage > 2, "the wall should hurt, but did " + plainDamage);
        float share = hurtByWall(bench, wings.copy()) / plainDamage;
        bench.isTrue(Math.abs(share - (1 - 0.2F * level)) < 0.02, what + ": hurt by " + share + " of what the wall does");
    }

    @GameTest
    public void elytraGlideFurtherAndCrashSofter(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (int level = 1; level <= 3; level++) {
                expectBoth(bench, bench.item(Items.ELYTRA, SWIFTNESS.key(), level, CUSHION.key(), level), level, "level " + level);
            }
            Bench.with(values -> values.with(SWIFTNESS.setting(), false).with(CUSHION.setting(), false), () ->
                    expectBoth(bench, bench.item(Items.ELYTRA, SWIFTNESS.key(), 3, CUSHION.key(), 3), 0, "switched off"));
        }
        helper.succeed();
    }

    /** Flies for so many seconds, covering a hundred blocks in each: down, and up again. */
    private static void fly(Bench bench, ItemStack wings, int seconds) {
        bench.player.setItemSlot(EquipmentSlot.CHEST, wings);
        Vec3 start = bench.player.position();
        for (int second = 0; second < seconds; second++) {
            for (int tick = 0; tick < 20; tick++) {
                bench.player.snapTo(start.x, start.y + second % 2 * 100, start.z, 0, 0);
                bench.player.setOnGround(false);
                bench.player.startFallFlying();
                bench.player.doTick();
            }
        }
        bench.player.stopFallFlying();
        bench.player.snapTo(start.x, start.y, start.z, 0, 0);
    }

    @GameTest
    public void elytraLearnFromDistanceAndCrashes(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack elytra = bench.item(Items.ELYTRA, SWIFTNESS.key(), 1, CUSHION.key(), 1);
            fly(bench, elytra, 31);
            int points = Bench.points(elytra, SWIFTNESS.key());
            bench.isTrue(points >= 28 && points <= 32, "3000 blocks should earn about 30 points, earned " + points);
            bench.equal(Bench.points(elytra, CUSHION.key()), 0, "progress of Cushion without a crash");
            hurtByWall(bench, elytra);
            bench.isTrue(Bench.points(elytra, CUSHION.key()) > 2, "a crash should teach Cushion");

            Bench.with(Settings.SWIFTNESS_ON_ELYTRA, false, () -> {
                fly(bench, elytra, 10);
                bench.equal(Bench.points(elytra, SWIFTNESS.key()), points, "progress while Swiftness is off for elytra");
                ItemStack swift = bench.item(Items.ELYTRA, SWIFTNESS.key(), 3);
                bench.equal(speedAfterATick(bench, swift), speedAfterATick(bench, new ItemStack(Items.ELYTRA)), "speed while it is off for elytra");
                bench.isTrue(!WiderEnchantments.accepts(new ItemStack(Items.ELYTRA), bench.enchantment(SWIFTNESS.key())), "elytra shouldn't take it");
                bench.isTrue(WiderEnchantments.accepts(new ItemStack(Items.IRON_HORSE_ARMOR), bench.enchantment(SWIFTNESS.key())), "horse armour still should");
                ItemStack finished = bench.item(Items.ELYTRA, Enchantments.UNBREAKING, 5, CUSHION.key(), 3, SWIFTNESS.key(), 1);
                bench.isTrue(Pinnacle.judge(finished, helper.getLevel().registryAccess()).orElseThrow().problem() != Problem.BELOW_MAXIMUM,
                        "Swiftness I shouldn't hold an elytra back while it can't learn");
            });
        }
        helper.succeed();
    }

    /** As Vanilla+ Features saves it, so this also runs without that mod. */
    private static ItemStack joinedByHand(Bench bench, Tag elytra) {
        CompoundTag joined = new CompoundTag();
        joined.put("elytra", elytra);
        CompoundTag data = new CompoundTag();
        data.put("vanilla_plus_features:armored_elytra", joined);
        ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 2);
        chestplate.set(DataComponents.GLIDER, Unit.INSTANCE);
        chestplate.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return chestplate;
    }

    @GameTest
    public void theElytraInsideCanBeRead(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var registries = helper.getLevel().registryAccess();
            ItemStack elytra = bench.item(Items.ELYTRA, Enchantments.UNBREAKING, 2, Enchantments.MENDING, 1, SWIFTNESS.key(), 1,
                    Enchantments.VANISHING_CURSE, 1);
            elytra.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.UNBREAKING, 40, SWIFTNESS.key(), 7)));
            EnchantmentSwaps.rest(elytra, CUSHION.key(), 3);
            bench.isTrue(EnchantmentSwaps.switchOff(elytra, bench.enchantment(Enchantments.MENDING), registries), "Mending should go off");
            Tag saved = ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), elytra).getOrThrow();

            ItemStack chestplate = joinedByHand(bench, saved);
            ItemStack before = chestplate.copy();
            ItemStack inside = AttachedElytra.read(chestplate, registries);
            bench.isTrue(ItemStack.matches(inside, elytra), "the elytra inside should be the one that was joined, but is " + inside.getComponentsPatch());
            inside.setDamageValue(100);
            bench.isTrue(ItemStack.matches(chestplate, before), "reading shouldn't change the chestplate");

            chestplate.remove(DataComponents.GLIDER);
            bench.isTrue(AttachedElytra.read(chestplate, registries).isEmpty(), "without wings there is no elytra");
            bench.isTrue(AttachedElytra.read(joinedByHand(bench, new CompoundTag()), registries).isEmpty(), "nothing saved");
            bench.isTrue(AttachedElytra.read(joinedByHand(bench, StringTag.valueOf("broken")), registries).isEmpty(), "something else saved");
            bench.isTrue(AttachedElytra.read(new ItemStack(Items.ELYTRA), registries).isEmpty(), "an elytra has none inside");
        }
        helper.succeed();
    }

    /** Any chestplate with wings will do for this, whoever made it. */
    @GameTest
    public void aWingedChestplateTakesThem(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
            ItemStack winged = chestplate.copy();
            winged.set(DataComponents.GLIDER, Unit.INSTANCE);
            for (CustomEnchantment custom : List.of(SWIFTNESS, CUSHION)) {
                var enchantment = bench.enchantment(custom.key());
                bench.isTrue(!WiderEnchantments.accepts(chestplate, enchantment), "a chestplate without wings has no use for it");
                bench.isTrue(WiderEnchantments.accepts(winged, enchantment), "one with wings should take " + custom.key().identifier());
            }
            bench.isTrue(!WiderEnchantments.accepts(winged, bench.enchantment(Enchantments.SHARPNESS)), "but nothing that isn't for wings");
        }
        helper.succeed();
    }

    @GameTest
    public void joinedWingsWorkWhicheverHasThem(GameTestHelper helper) {
        VanillaPlusGameTests.run(helper, bench -> {
            // Not Protection, which would soften the wall as well.
            ItemStack plainChestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.FIRE_PROTECTION, 2);
            ItemStack elytra = bench.item(Items.ELYTRA, SWIFTNESS.key(), 2, CUSHION.key(), 2);

            ItemStack fromElytra = VanillaPlusGameTests.join(bench, plainChestplate, elytra);
            expectBoth(bench, fromElytra, 2, "on the elytra inside");

            ItemStack onChestplate = VanillaPlusGameTests.join(bench, plainChestplate, new ItemStack(Items.ELYTRA));
            EnchantmentHelper.updateEnchantments(onChestplate, levels -> {
                levels.set(bench.enchantment(SWIFTNESS.key()), 3);
                levels.set(bench.enchantment(CUSHION.key()), 3);
            });
            expectBoth(bench, onChestplate, 3, "on the joined chestplate");

            // Taken apart, each keeps what it had, and joining them again brings it back.
            ItemStack chestplate = VanillaPlusGameTests.separate(bench, onChestplate);
            bench.equal(bench.level(chestplate, SWIFTNESS.key()), 3, "Swiftness on the chestplate alone");
            ItemStack both = VanillaPlusGameTests.join(bench, chestplate, elytra);
            expectBoth(bench, both, 3, "on both, the higher level");

            VanillaPlusGameTests.separate(bench, fromElytra);
            bench.isTrue(ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "an elytra that wasn't used should come back as it was");
        });
    }

    @GameTest
    public void theElytraInsideKeepsLearning(GameTestHelper helper) {
        VanillaPlusGameTests.run(helper, bench -> {
            ItemStack elytra = bench.item(Items.ELYTRA, SWIFTNESS.key(), 1, Enchantments.UNBREAKING, 1);
            ItemStack joined = VanillaPlusGameTests.join(bench, new ItemStack(Items.NETHERITE_CHESTPLATE), elytra);
            int needed = ItemProgress.pointsNeeded(elytra, bench.enchantment(SWIFTNESS.key()), 2);
            fly(bench, joined, needed + 36);
            bench.equal(AttachedElytra.level(joined, SWIFTNESS.key()), 2, "Swiftness on the elytra inside after " + needed + " hundred blocks");
            VanillaPlusGameTests.separate(bench, joined);
            ItemStack back = bench.carried(Items.ELYTRA);
            bench.equal(bench.level(back, SWIFTNESS.key()), 2, "Swiftness on the elytra that comes off");
            int points = Bench.points(back, SWIFTNESS.key());
            bench.isTrue(points > 25 && points <= 41, "the rest of the points should be on it too, not " + points);
            bench.equal(Bench.points(back, Enchantments.UNBREAKING), 0, "progress of what doesn't work from inside");
            bench.equal(back.getDamageValue(), 0, "wear of the elytra inside");
        });
    }

    @GameTest
    public void joinedWingsCanBeEnchanted(GameTestHelper helper) {
        VanillaPlusGameTests.run(helper, bench -> {
            ItemStack bare = VanillaPlusGameTests.join(bench, new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.ELYTRA));
            ItemStack inside = VanillaPlusGameTests.join(bench, new ItemStack(Items.DIAMOND_CHESTPLATE), bench.item(Items.ELYTRA, SWIFTNESS.key(), 1));
            bench.player.setGameMode(GameType.CREATIVE);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bare);
            bench.equal(WorkshopGameTests.status(bench, menu, SWIFTNESS.key()), Status.READY, "Swiftness for joined wings");
            bench.equal(WorkshopGameTests.status(bench, menu, CUSHION.key()), Status.READY, "Cushion for joined wings");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(inside);
            bench.equal(WorkshopGameTests.status(bench, menu, SWIFTNESS.key()), Status.APPLIED, "Swiftness if the elytra inside has it");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_CHESTPLATE));
            bench.equal(WorkshopGameTests.status(bench, menu, SWIFTNESS.key()), null, "Swiftness for a chestplate");
        });
    }
}
