package com.thenathe.temper.enchantment;

import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.enchantment.CustomEnchantment.Earns;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/** Every enchantment that comes with Temper, and whether it is switched on. See docs/ADDING-ENCHANTMENTS.md. */
public final class CustomEnchantments {
    private static final Map<ResourceKey<Enchantment>, CustomEnchantment> BY_KEY = new LinkedHashMap<>();
    /** Those that {@code cursed_bargains} switches off as well. */
    private static final Set<CustomEnchantment> CURSES = new HashSet<>();

    public static final CustomEnchantment REPLANTING = add("replanting", Purpose.OTHER, Earns.FROM_DEEDS);
    public static final CustomEnchantment AUTO_SMELT = add("auto_smelt", Purpose.UTILITY, Earns.FROM_WEAR);
    public static final CustomEnchantment FROST = add("frost", Purpose.COMBAT, Earns.FROM_WEAR);
    public static final CustomEnchantment CLEAVING = add("cleaving", Purpose.COMBAT, Earns.FROM_WEAR);
    public static final CustomEnchantment REFLECT = add("reflect", Purpose.OTHER, Earns.FROM_DEEDS);
    public static final CustomEnchantment SPIKES = add("spikes", Purpose.OTHER, Earns.FROM_DEEDS);
    public static final CustomEnchantment BRACE = add("brace", Purpose.OTHER, Earns.FROM_DEEDS);
    public static final CustomEnchantment DOUBLE_CATCH = add("double_catch", Purpose.OTHER, Earns.FROM_WEAR);
    public static final CustomEnchantment LONG_CAST = add("long_cast", Purpose.OTHER, Earns.FROM_WEAR);
    public static final CustomEnchantment SEAR = add("sear", Purpose.OTHER, Earns.FROM_WEAR);
    public static final CustomEnchantment SWIFTNESS = add("swiftness", Purpose.OTHER, Earns.FROM_DEEDS);
    public static final CustomEnchantment CUSHION = add("cushion", Purpose.OTHER, Earns.FROM_DEEDS);

    public static final CustomEnchantment BRITTLE = addCurse("brittle");
    public static final CustomEnchantment WEIGHT = addCurse("weight");
    public static final CustomEnchantment HUNGER = addCurse("hunger");
    public static final CustomEnchantment RECKLESSNESS = addCurse("recklessness");
    public static final CustomEnchantment REFUSAL = addCurse("refusal");
    public static final CustomEnchantment VAMPIRIC = addCurse("vampiric");

    private CustomEnchantments() {
    }

    private static CustomEnchantment add(String name, Purpose purpose, Earns earns) {
        CustomEnchantment enchantment = CustomEnchantment.of(name, purpose, earns);
        BY_KEY.put(enchantment.key(), enchantment);
        return enchantment;
    }

    private static CustomEnchantment addCurse(String name) {
        CustomEnchantment curse = add(name, Purpose.OTHER, Earns.FROM_WEAR);
        CURSES.add(curse);
        return curse;
    }

    public static List<Setting<?>> settings() {
        return BY_KEY.values().stream().<Setting<?>>map(CustomEnchantment::setting).toList();
    }

    /** The entry for one of Temper's own, or null for any other enchantment. */
    public static @Nullable CustomEnchantment get(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(BY_KEY::get).orElse(null);
    }

    public static boolean isCustom(Holder<Enchantment> enchantment) {
        return get(enchantment) != null;
    }

    public static boolean isEnabled(CustomEnchantment enchantment) {
        return TemperConfig.get(enchantment.setting())
                && (enchantment != SWIFTNESS || Swiftness.hasUse())
                && (!CURSES.contains(enchantment) || TemperConfig.get(Settings.CURSED_BARGAINS));
    }

    /** True for one of Temper's own that is switched off. Nothing gives it then, and it does nothing where it already is. */
    public static boolean isSwitchedOff(Holder<Enchantment> enchantment) {
        CustomEnchantment custom = get(enchantment);
        return custom != null && !isEnabled(custom);
    }

    /** The level at which it works on the item: 0 if it isn't active there, is switched off, or the item is broken. */
    public static int level(ItemStack stack, CustomEnchantment enchantment) {
        if (!isEnabled(enchantment) || BrokenItems.isBroken(stack)) {
            return 0;
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (entry.getKey().is(enchantment.key())) {
                return entry.getIntValue();
            }
        }
        return 0;
    }
}
