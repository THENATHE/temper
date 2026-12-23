package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.compat.SwiftFlight;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** Swiftness on animals, and items that come with the Swift Flight of Vanilla+ Features. */
public class SwiftnessGameTests {
    private static final ResourceKey<Enchantment> SWIFTNESS = CustomEnchantments.SWIFTNESS.key();
    /** From the stand-in among these tests, or from the mod itself if it is there. */
    private static final ResourceKey<Enchantment> SWIFT_FLIGHT =
            ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("swift_flight", "swift_flight"));
    private static final Item HARNESS = Items.HARNESS.white();

    private static Mob animal(GameTestHelper helper, EntityType<? extends Mob> type) {
        return helper.spawnWithNoFreeWill(type, new BlockPos(3, 2, 3));
    }

    private static void pass(Mob animal, int seconds) {
        for (int tick = 0; tick < seconds * 20; tick++) {
            animal.tick();
        }
    }

    /** How much faster the animal is than without the item, once it has worn it for a second. */
    private static double gain(Mob animal, Holder<Attribute> speed) {
        pass(animal, 1);
        return animal.getAttributeValue(speed) / animal.getAttributeBaseValue(speed) - 1;
    }

    private static void near(Bench bench, double actual, double expected, String what) {
        bench.isTrue(Math.abs(actual - expected) < 0.001, what + ": expected " + expected + ", was " + actual);
    }

    private record Case(EntityType<? extends Mob> animal, Item worn, Holder<Attribute> speed, double first, double further) {
    }

    @GameTest
    public void animalsAreFaster(GameTestHelper helper) {
        List<Case> cases = List.of(
                new Case(EntityTypes.HORSE, Items.IRON_HORSE_ARMOR, Attributes.MOVEMENT_SPEED, 0.1, 0.1),
                new Case(EntityTypes.WOLF, Items.WOLF_ARMOR, Attributes.MOVEMENT_SPEED, 0.1, 0.1),
                new Case(EntityTypes.NAUTILUS, Items.IRON_NAUTILUS_ARMOR, Attributes.MOVEMENT_SPEED, 0.1, 0.1),
                new Case(EntityTypes.HAPPY_GHAST, HARNESS, Attributes.FLYING_SPEED, 0.4, 0.2));
        try (Bench bench = new Bench(helper)) {
            for (Case next : cases) {
                Mob animal = animal(helper, next.animal());
                for (int level = 1; level <= 3; level++) {
                    animal.setItemSlot(EquipmentSlot.BODY, bench.item(next.worn(), SWIFTNESS, level));
                    near(bench, gain(animal, next.speed()), next.first() + (level - 1) * next.further(), next.worn() + " at level " + level);
                }
                for (var off : List.of(CustomEnchantments.SWIFTNESS.setting(), Settings.SWIFTNESS_ON_ANIMAL_ARMOR)) {
                    Bench.with(off, false, () -> near(bench, gain(animal, next.speed()), 0, next.worn() + " without " + off.key()));
                }
                Bench.with(Settings.SWIFTNESS_ON_ELYTRA, false,
                        () -> bench.isTrue(gain(animal, next.speed()) > 0.2, "the switch for elytra shouldn't matter to " + next.worn()));
                animal.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
                near(bench, gain(animal, next.speed()), 0, "after taking off " + next.worn());
                animal.discard();
            }
        }
        helper.succeed();
    }

    @GameTest
    public void animalArmorLearnsFromDistance(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item item : List.of(Items.IRON_HORSE_ARMOR, HARNESS)) {
                Mob animal = animal(helper, item == HARNESS ? EntityTypes.HAPPY_GHAST : EntityTypes.HORSE);
                ItemStack worn = bench.item(item, SWIFTNESS, 1);
                animal.setItemSlot(EquipmentSlot.BODY, worn);
                pass(animal, 1);
                double height = animal.getY();
                // A horse falls back some of the way each time.
                for (int i = 1; i <= 50; i++) {
                    animal.setPos(animal.getX(), height + i % 2 * 100, animal.getZ());
                    pass(animal, 1);
                }
                bench.equal(bench.level(worn, SWIFTNESS), 2, "Swiftness on " + item + " after about 4000 blocks");
                animal.discard();
            }
        }
        helper.succeed();
    }

    @GameTest
    public void theTableOffersItForAnimals(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setGameMode(GameType.CREATIVE);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            for (Item item : List.of(Items.LEATHER_HORSE_ARMOR, Items.WOLF_ARMOR, Items.NETHERITE_NAUTILUS_ARMOR, HARNESS)) {
                menu.getSlot(TemperTableMenu.ITEM_SLOT).set(new ItemStack(item));
                bench.equal(WorkshopGameTests.status(bench, menu, SWIFTNESS), Status.READY, "Swiftness for " + item);
                bench.equal(WorkshopGameTests.status(bench, menu, SWIFT_FLIGHT), null, "Swift Flight for " + item);
                Bench.with(Settings.SWIFTNESS_ON_ANIMAL_ARMOR, false,
                        () -> bench.equal(WorkshopGameTests.status(bench, menu, SWIFTNESS), null, "Swiftness for " + item + ", switched off"));
            }
        }
        helper.succeed();
    }

    @GameTest
    public void swiftFlightBecomesSwiftness(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack carried = bench.item(HARNESS, SWIFT_FLIGHT, 2, Enchantments.PROTECTION, 1);
            carried.set(TemperComponents.PROGRESS, new UseProgress(Map.of(SWIFT_FLIGHT, 5, Enchantments.PROTECTION, 3)));
            bench.player.getInventory().setItem(20, carried);
            ItemStack book = bench.item(Items.ENCHANTED_BOOK, SWIFT_FLIGHT, 3);
            SimpleContainer chest = new SimpleContainer(27);
            chest.setItem(4, book);
            ItemStack both = bench.item(HARNESS, SWIFT_FLIGHT, 1, SWIFTNESS, 2);
            both.set(TemperComponents.PROGRESS, new UseProgress(Map.of(SWIFTNESS, 9)));
            chest.setItem(5, both);
            bench.open(ChestMenu.threeRows(Bench.nextMenuId(), bench.player.getInventory(), chest));

            for (var off : List.of(CustomEnchantments.SWIFTNESS.setting(), Settings.SWIFTNESS_ON_ANIMAL_ARMOR)) {
                Bench.with(off, false, () -> {
                    SwiftFlight.convertWithin(bench.player);
                    bench.equal(bench.level(carried, SWIFT_FLIGHT), 2, "Swift Flight without " + off.key());
                    bench.isTrue(!DisabledEnchantments.isDisabled(bench.enchantment(SWIFT_FLIGHT)), "it should be left alone without " + off.key());
                });
            }

            SwiftFlight.convertWithin(bench.player);
            for (ItemStack stack : List.of(carried, book, both)) {
                bench.equal(bench.level(stack, SWIFT_FLIGHT), 0, "Swift Flight left on " + stack);
            }
            bench.equal(bench.level(carried, SWIFTNESS), 2, "Swiftness on the harness");
            bench.equal(bench.level(carried, Enchantments.PROTECTION), 1, "what else was on it");
            bench.equal(carried.get(TemperComponents.PROGRESS), new UseProgress(Map.of(Enchantments.PROTECTION, 3)), "progress on the harness");
            bench.equal(bench.level(book, SWIFTNESS), 3, "Swiftness in the book");
            bench.equal(bench.level(both, SWIFTNESS), 2, "the higher level of the two");
            bench.equal(Bench.points(both, SWIFTNESS), 9, "progress it already had");

            Mob ghast = animal(helper, EntityTypes.HAPPY_GHAST);
            ItemStack worn = bench.item(HARNESS, SWIFT_FLIGHT, 3);
            ghast.setItemSlot(EquipmentSlot.BODY, worn);
            pass(ghast, 1);
            // The other mod's own speed goes with its enchantment, once the game notices that the harness changed.
            near(bench, gain(ghast, Attributes.FLYING_SPEED), 0.8, "a harness already on a ghast");
            bench.equal(bench.level(ghast.getItemBySlot(EquipmentSlot.BODY), SWIFTNESS), 3, "Swiftness on it");
            ghast.discard();
        }
        helper.succeed();
    }
}
