package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Enchantments whose level above the maximum does something new instead of being stronger. Each has a switch,
 * {@code pinnacle.<enchantment>}; without it, an upgrade treats the enchantment like any other. See
 * docs/ADDING-ENCHANTMENTS.md.
 */
public final class BehaviourPinnacles {
    /** @param items the items it works on; on others a level above the maximum is just a stronger one */
    private record Behaviour(Setting<Boolean> setting, Predicate<ItemInstance> items) {
    }

    private static final Map<ResourceKey<Enchantment>, Behaviour> BY_ENCHANTMENT = new LinkedHashMap<>();

    static {
        add(Enchantments.INFINITY);

        add(Enchantments.AQUA_AFFINITY);
        add(Enchantments.FROST_WALKER);
        add(Enchantments.FIRE_PROTECTION);
        add(Enchantments.THORNS);
        add(Enchantments.SOUL_SPEED);
        add(Enchantments.SWIFT_SNEAK);
        add(Enchantments.PROJECTILE_PROTECTION);
        add(Enchantments.BLAST_PROTECTION);
        add(Enchantments.FEATHER_FALLING);
        add(Enchantments.DEPTH_STRIDER);
        add(Enchantments.RESPIRATION);
        add(Enchantments.EFFICIENCY);
        add(Enchantments.LURE);
        add(Enchantments.LUCK_OF_THE_SEA);
    }

    private BehaviourPinnacles() {
    }

    private static void add(ResourceKey<Enchantment> enchantment) {
        add(enchantment, item -> true);
    }

    private static void add(ResourceKey<Enchantment> enchantment, Predicate<ItemInstance> items) {
        BY_ENCHANTMENT.put(enchantment, new Behaviour(Setting.flag("pinnacle." + enchantment.identifier().getPath(), true), items));
    }

    public static List<Setting<?>> settings() {
        return BY_ENCHANTMENT.values().stream().<Setting<?>>map(Behaviour::setting).toList();
    }

    /** Whether there is a behaviour for this enchantment, switched on or not. */
    public static boolean exists(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().filter(BY_ENCHANTMENT::containsKey).isPresent();
    }

    /** Whether an upgrade gives this enchantment a behaviour, on the items it works on. */
    public static boolean isOn(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(BY_ENCHANTMENT::get).filter(behaviour -> TemperConfig.get(behaviour.setting())).isPresent();
    }

    /** Whether a level above the maximum gives this item the behaviour and not a stronger effect. */
    public static boolean replacesLevel(Holder<Enchantment> enchantment, ItemInstance item) {
        Behaviour behaviour = enchantment.unwrapKey().map(BY_ENCHANTMENT::get).orElse(null);
        return behaviour != null && TemperConfig.get(behaviour.setting()) && behaviour.items().test(item);
    }

    /** Whether the behaviour of this enchantment is at work on the item. */
    public static boolean has(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (BrokenItems.isBroken(stack)) {
            return false;
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Holder<Enchantment> present = entry.getKey();
            if (present.is(enchantment)) {
                return entry.getIntValue() > present.value().getMaxLevel() && replacesLevel(present, stack);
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
