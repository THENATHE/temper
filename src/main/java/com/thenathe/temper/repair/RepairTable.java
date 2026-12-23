package com.thenathe.temper.repair;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.item.equipment.Equippable;

/**
 * What repairs each item in an anvil, and how many units a full repair takes. In order: the settings file, the items
 * listed here, and then the item's own repair material with a count that depends on where it is worn.
 */
public final class RepairTable {
    private static final int UNITS_FOR_TOOLS = 1;
    private static final int UNITS_FOR_SMALL_ARMOR = 2;
    private static final int UNITS_FOR_LARGE_ARMOR = 3;

    private static final Map<Item, List<RepairOption>> SPECIAL = Map.ofEntries(
            Map.entry(Items.CHAINMAIL_HELMET, List.of(of(1, Items.IRON_INGOT))),
            Map.entry(Items.CHAINMAIL_CHESTPLATE, List.of(of(1, Items.IRON_INGOT))),
            Map.entry(Items.CHAINMAIL_LEGGINGS, List.of(of(1, Items.IRON_INGOT))),
            Map.entry(Items.CHAINMAIL_BOOTS, List.of(of(1, Items.IRON_INGOT))),
            Map.entry(Items.BOW, List.of(of(2, Items.STICK, Items.STRING))),
            Map.entry(Items.CROSSBOW, List.of(of(2, Items.STICK, Items.STRING))),
            Map.entry(Items.TRIDENT, List.of(of(2, Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS))),
            Map.entry(Items.MACE, List.of(of(2, Items.BREEZE_ROD))),
            Map.entry(Items.FISHING_ROD, List.of(of(1, Items.STICK, Items.STRING))),
            Map.entry(Items.SHEARS, List.of(of(1, Items.IRON_INGOT))),
            Map.entry(Items.FLINT_AND_STEEL, List.of(of(1, Items.FLINT, Items.IRON_INGOT))),
            Map.entry(Items.BRUSH, List.of(of(1, Items.COPPER_INGOT, Items.FEATHER))),
            Map.entry(Items.ELYTRA, List.of(of(1, Items.PHANTOM_MEMBRANE), of(3, Items.LEATHER))),
            Map.entry(Items.TURTLE_HELMET, List.of(of(1, Items.TURTLE_SCUTE))),
            Map.entry(Items.WOLF_ARMOR, List.of(of(2, Items.ARMADILLO_SCUTE))),
            Map.entry(Items.CARROT_ON_A_STICK, List.of(of(1, Items.CARROT))),
            Map.entry(Items.WARPED_FUNGUS_ON_A_STICK, List.of(of(1, Items.WARPED_FUNGUS))));

    private RepairTable() {
    }

    private static RepairOption of(int units, Item... materials) {
        return new RepairOption(HolderSet.direct(BuiltInRegistries.ITEM::wrapAsHolder, materials), units);
    }

    /** Looked up each time, because what counts as planks can change when data is reloaded. */
    private static List<RepairOption> shieldOptions() {
        HolderSet<Item> planks = RepairOverride.resolve("#" + ItemTags.PLANKS.location());
        return List.of(of(1, Items.IRON_INGOT), new RepairOption(planks, 2));
    }

    public static List<RepairOption> optionsFor(ItemStack stack) {
        if (!stack.isDamageableItem() || Curses.refusesRepair(stack)) {
            return List.of();
        }
        List<RepairOption> fromSettings = fromSettings(stack);
        if (!fromSettings.isEmpty()) {
            return fromSettings;
        }
        if (stack.is(Items.SHIELD)) {
            return shieldOptions();
        }
        List<RepairOption> special = SPECIAL.get(stack.getItem());
        if (special != null) {
            return special;
        }
        if (stack.is(TemperTags.REPAIRED_WITH_DIAMOND)) {
            return List.of(of(unitsBySlot(stack), Items.DIAMOND));
        }
        Repairable repairable = stack.get(DataComponents.REPAIRABLE);
        return repairable == null ? List.of() : List.of(new RepairOption(repairable.items(), unitsBySlot(stack)));
    }

    /** The option that {@code material} belongs to. */
    public static Optional<RepairOption> find(ItemStack stack, ItemStack material) {
        return optionsFor(stack).stream().filter(option -> material.is(option.materials())).findFirst();
    }

    private static List<RepairOption> fromSettings(ItemStack stack) {
        List<RepairOption> options = new ArrayList<>();
        for (RepairOverride override : TemperConfig.get(Settings.REPAIR_OVERRIDES)) {
            HolderSet<Item> materials = RepairOverride.resolve(override.material());
            // A rule whose material doesn't exist would leave the item unrepairable; the built-in rules apply instead.
            if (materials.size() > 0 && stack.is(RepairOverride.resolve(override.item()))) {
                options.add(new RepairOption(materials, override.units()));
            }
        }
        return options;
    }

    /** Names in the settings file's rules that no item goes by. */
    public static List<String> unknownNames() {
        return TemperConfig.get(Settings.REPAIR_OVERRIDES).stream()
                .flatMap(override -> Stream.of(override.item(), override.material()))
                .filter(name -> RepairOverride.resolve(name).size() == 0).distinct().toList();
    }

    private static int unitsBySlot(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        EquipmentSlot slot = equippable == null ? EquipmentSlot.MAINHAND : equippable.slot();
        return switch (slot) {
            case HEAD, FEET -> UNITS_FOR_SMALL_ARMOR;
            case CHEST, LEGS -> UNITS_FOR_LARGE_ARMOR;
            default -> UNITS_FOR_TOOLS;
        };
    }
}
