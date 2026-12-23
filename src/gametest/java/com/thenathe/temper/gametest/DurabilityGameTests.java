package com.thenathe.temper.gametest;

import com.google.gson.JsonParseException;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingMode;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

/** Items that stay broken without Mending, full repairs from Unbreaking V, and armour that only players wear out. */
public class DurabilityGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static void wearOut(Bench bench, ItemStack stack) {
        stack.setDamageValue(stack.getMaxDamage() - 1);
        bench.hold(stack);
        stack.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
    }

    @GameTest
    public void everythingStaysBroken(GameTestHelper helper) {
        run(helper, bench -> {
            for (MendingMode mode : new MendingMode[] {MendingMode.VANILLA, MendingMode.OFF}) {
                Bench.with(values -> values.with(Settings.MENDING, mode).with(Settings.BROKEN_FOR_ALL, true), () -> {
                    ItemStack sword = new ItemStack(Items.IRON_SWORD);
                    wearOut(bench, sword);
                    bench.isTrue(BrokenItems.isBroken(sword), "a plain sword should stay, broken, with Mending " + mode.key());
                });
                Bench.with(values -> values.with(Settings.MENDING, mode).with(Settings.BROKEN_FOR_ALL, false), () -> {
                    ItemStack sword = new ItemStack(Items.IRON_SWORD);
                    wearOut(bench, sword);
                    bench.isTrue(sword.isEmpty(), "a plain sword should be gone with Mending " + mode.key());
                });
            }
        });
    }

    private static <T> String refusal(Setting<T> setting, T value) {
        try {
            TemperConfig.change(setting, value);
            return "";
        } catch (JsonParseException problem) {
            return problem.getMessage();
        }
    }

    @GameTest
    public void brokenForAllAndMendingRefuseEachOther(GameTestHelper helper) {
        run(helper, bench -> {
            if (TemperConfig.get(Settings.MENDING).keepsBroken()) {
                bench.isTrue(refusal(Settings.BROKEN_FOR_ALL, true).contains("mending"), "broken_for_all beside this Mending mode");
                bench.isTrue(!TemperConfig.get(Settings.BROKEN_FOR_ALL), "the setting should stay off");
            } else {
                bench.equal(refusal(Settings.BROKEN_FOR_ALL, true), "", "broken_for_all beside this Mending mode");
                bench.isTrue(refusal(Settings.MENDING, MendingMode.KEEPS).contains("broken_for_all"), "a Mending mode beside broken_for_all");
                refusal(Settings.BROKEN_FOR_ALL, false);
            }
        });
    }

    @GameTest
    public void unbreakingFiveRepairsAtOnce(GameTestHelper helper) {
        run(helper, bench -> {
            if (!TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS)) {
                return;
            }
            ItemStack pickaxe = bench.item(Items.IRON_PICKAXE, Enchantments.UNBREAKING, 4);
            pickaxe.setDamageValue(100);
            bench.command("temper progress @s 1");
            bench.equal(pickaxe.getDamageValue(), 100, "damage at IV");
            bench.hold(pickaxe);
            bench.command("temper max");
            bench.equal(bench.level(pickaxe, Enchantments.UNBREAKING), 5, "Unbreaking after the command");
            bench.equal(pickaxe.getDamageValue(), 0, "damage once at V");

            pickaxe.setDamageValue(90);
            bench.player.doTick();
            bench.player.getInventory().tick();
            bench.equal(pickaxe.getDamageValue(), 0, "damage of one that was at V before, once carried");
            ItemStack lesser = bench.item(Items.IRON_PICKAXE, Enchantments.UNBREAKING, 4);
            lesser.setDamageValue(90);
            bench.hold(lesser);
            bench.player.getInventory().tick();
            bench.equal(lesser.getDamageValue(), 90, "damage of one at IV");
        });
    }

    private static ItemStack hit(Bench bench, ItemStack chestplate, DamageSource source, int times) {
        bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate);
        for (int i = 0; i < times; i++) {
            bench.player.setHealth(bench.player.getMaxHealth());
            bench.player.damageCooldownTime = 0;
            bench.isTrue(bench.player.hurtServer(bench.helper.getLevel(), source, 12.0F), "the hit should get through: " + source);
        }
        return chestplate;
    }

    @GameTest
    public void onlyPlayersWearFinishedArmor(GameTestHelper helper) {
        run(helper, bench -> {
            if (!TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS)) {
                return;
            }
            try (Bench other = new Bench(helper)) {
                Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
                zombie.setNoAi(true);
                var sources = helper.getLevel().damageSources();
                Bench.with(Settings.PVP_ARMOR_WEAR, false, () -> bench.equal(
                        hit(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.UNBREAKING, 5), sources.playerAttack(other.player), 60).getDamageValue(),
                        0, "wear from a player with the setting off"));
                Bench.with(Settings.PVP_ARMOR_WEAR, true, () -> {
                    ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.UNBREAKING, 5);
                    hit(bench, chestplate, sources.mobAttack(zombie), 60);
                    hit(bench, chestplate, sources.playerAttack(bench.player), 20);
                    bench.equal(chestplate.getDamageValue(), 0, "wear from a zombie and from oneself");
                    hit(bench, chestplate, sources.playerAttack(other.player), 60);
                    int wear = chestplate.getDamageValue();
                    bench.isTrue(wear > 10 && wear < 80, "60 hits for 3 points at a fifth should wear about 36, wore " + wear);
                    bench.player.doTick();
                    bench.equal(chestplate.getDamageValue(), wear, "it isn't repaired just by being worn");

                    chestplate.setDamageValue(chestplate.getMaxDamage() - 1);
                    hit(bench, chestplate, sources.mobAttack(zombie), 20);
                    bench.isTrue(!BrokenItems.isBroken(chestplate), "a zombie can't break it");
                    hit(bench, chestplate, sources.playerAttack(other.player), 60);
                    bench.isTrue(!chestplate.isEmpty() && BrokenItems.isBroken(chestplate), "a player breaks it, and it stays");
                    bench.player.doTick();
                    bench.equal(bench.player.getArmorValue(), 0, "armour from a broken chestplate");
                });
                bench.player.doTick();
                bench.player.getInventory().tick();
                bench.equal(bench.player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue(), 0, "damage once the setting is off");
            }
        });
    }
}
