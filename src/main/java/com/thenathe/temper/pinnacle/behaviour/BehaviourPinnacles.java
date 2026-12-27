package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.enchantment.CustomEnchantments;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Enchantments whose level above the maximum does something new instead of being stronger. Each has a switch,
 * {@code pinnacle.<enchantment>} or {@code pinnacle.<its own name>}; without it, an upgrade treats the enchantment like any other. See
 * docs/ADDING-ENCHANTMENTS.md.
 */
public final class BehaviourPinnacles {
    /**
     * @param items the items it works on; on others a level above the maximum is just a stronger one
     * @param renames whether the enchantment is shown under the behaviour's own name
     */
    private record Behaviour(String name, Setting<Boolean> setting, Predicate<ItemInstance> items, boolean renames) {
        private boolean worksOn(ItemInstance item) {
            return TemperConfig.get(setting) && items.test(item);
        }
    }

    /** Stands in for a switch {@code pinnacle.auto_smelt}, since without it there is nothing for Auto-Smelt to go up to. */
    public static final Setting<Boolean> AUTO_SMELT_FORTUNE = Setting.flag("auto_smelt_fortune", false);

    /** In the order they were added. An enchantment can have several, for different items. */
    private static final Map<ResourceKey<Enchantment>, List<Behaviour>> BY_ENCHANTMENT = new LinkedHashMap<>();

    static {
        add(Enchantments.INFINITY);

        // Weapons
        add(Enchantments.FLAME);
        add(Enchantments.MULTISHOT);
        add(Enchantments.CHANNELING);
        add(Enchantments.RIPTIDE);
        add(Enchantments.FIRE_ASPECT);
        add(Enchantments.BANE_OF_ARTHROPODS);
        add(Enchantments.SWEEPING_EDGE);
        add(Enchantments.LOYALTY);
        add(Enchantments.QUICK_CHARGE, item -> item.is(ItemTags.CROSSBOW_ENCHANTABLE));
        add(Enchantments.PIERCING);
        add(Enchantments.BREACH);
        add(Enchantments.KNOCKBACK);
        add(Enchantments.PUNCH);
        add(Enchantments.LOOTING);
        add(Enchantments.DENSITY);
        addNamed("butcher", Enchantments.SHARPNESS, item -> item.is(ItemTags.SWORDS));
        addNamed("beheading", Enchantments.SHARPNESS, item -> item.is(ItemTags.AXES));

        // Armour, tools and fishing rods
        add(Enchantments.AQUA_AFFINITY);
        add(Enchantments.FROST_WALKER);
        add(Enchantments.FIRE_PROTECTION);
        add(Enchantments.THORNS, BehaviourPinnacles::wears);
        add(Enchantments.SOUL_SPEED, BehaviourPinnacles::wears);
        add(Enchantments.SWIFT_SNEAK);
        add(Enchantments.PROJECTILE_PROTECTION);
        add(Enchantments.BLAST_PROTECTION);
        add(Enchantments.FEATHER_FALLING, item -> !item.is(TemperTags.ANIMAL_ARMOR));
        add(Enchantments.DEPTH_STRIDER);
        add(Enchantments.RESPIRATION);
        add(Enchantments.EFFICIENCY);
        add(Enchantments.LURE);
        add(Enchantments.LUCK_OF_THE_SEA);
        add("auto_smelt", CustomEnchantments.AUTO_SMELT.key(), AUTO_SMELT_FORTUNE, item -> true, false);
    }

    private BehaviourPinnacles() {
    }

    /** Sparing an animal's armour the wear would be no gain where it doesn't wear anyway. */
    private static boolean wears(ItemInstance item) {
        return !item.is(TemperTags.ANIMAL_ARMOR) || item.is(Items.WOLF_ARMOR) && !TemperConfig.get(Settings.WOLF_ARMOR_NEVER_WEARS);
    }

    private static void add(ResourceKey<Enchantment> enchantment) {
        add(enchantment, item -> true);
    }

    private static void add(ResourceKey<Enchantment> enchantment, Predicate<ItemInstance> items) {
        String name = enchantment.identifier().getPath();
        add(name, enchantment, switchFor(name), items, false);
    }

    /** One with a name and a switch of its own, {@code pinnacle.<name>}, which the enchantment is then shown under. */
    private static void addNamed(String name, ResourceKey<Enchantment> enchantment, Predicate<ItemInstance> items) {
        add(name, enchantment, switchFor(name), items, true);
    }

    private static Setting<Boolean> switchFor(String name) {
        return Setting.flag("pinnacle." + name, true);
    }

    private static void add(String name, ResourceKey<Enchantment> enchantment, Setting<Boolean> setting, Predicate<ItemInstance> items, boolean renames) {
        BY_ENCHANTMENT.computeIfAbsent(enchantment, key -> new ArrayList<>())
                .add(new Behaviour(name, setting, items, renames));
    }

    private static List<Behaviour> of(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(BY_ENCHANTMENT::get).orElse(List.of());
    }

    public static List<Setting<?>> settings() {
        return BY_ENCHANTMENT.values().stream().flatMap(List::stream).<Setting<?>>map(Behaviour::setting).toList();
    }

    /** Whether there is a behaviour for this enchantment, switched on or not. */
    public static boolean exists(Holder<Enchantment> enchantment) {
        return !of(enchantment).isEmpty();
    }

    /** Whether an upgrade gives this enchantment a behaviour on any item. */
    public static boolean isOn(Holder<Enchantment> enchantment) {
        return of(enchantment).stream().anyMatch(behaviour -> TemperConfig.get(behaviour.setting()));
    }

    /** Whether a level above the maximum gives this item the behaviour and not a stronger effect. */
    public static boolean replacesLevel(Holder<Enchantment> enchantment, ItemInstance item) {
        for (Behaviour behaviour : of(enchantment)) {
            if (behaviour.worksOn(item)) {
                return true;
            }
        }
        return false;
    }

    /** The name of the behaviour that this level gives the item, if the enchantment is shown under it. */
    public static Optional<String> shownName(Holder<Enchantment> enchantment, ItemInstance item, int level) {
        return at(enchantment, item, level).filter(Behaviour::renames).map(Behaviour::name);
    }

    /** The name of the behaviour that this level gives the item, for looking up what it does. */
    public static Optional<String> nameAt(Holder<Enchantment> enchantment, ItemInstance item, int level) {
        return at(enchantment, item, level).map(Behaviour::name);
    }

    private static Optional<Behaviour> at(Holder<Enchantment> enchantment, ItemInstance item, int level) {
        return level <= enchantment.value().getMaxLevel() ? Optional.empty()
                : of(enchantment).stream().filter(behaviour -> behaviour.worksOn(item)).findFirst();
    }

    /** Whether the behaviour of this enchantment is at work on the item. */
    public static boolean has(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (BrokenItems.isBroken(stack)) {
            return false;
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Holder<Enchantment> present = entry.getKey();
            if (present.is(enchantment)) {
                return entry.getIntValue() > present.value().getMaxLevel() && replacesLevel(present, stack)
                        && !WiderEnchantments.freezesTheWearersWater(stack, present);
            }
        }
        return false;
    }

    /** What someone holds or wears that has the behaviour, in a slot where the enchantment works; empty if nothing does. */
    public static ItemStack equipped(LivingEntity entity, ResourceKey<Enchantment> enchantment) {
        return entity.registryAccess().get(enchantment)
                .flatMap(holder -> holder.value().getSlotItems(entity).values().stream().filter(stack -> has(stack, enchantment)).findFirst())
                .orElse(ItemStack.EMPTY);
    }
}
