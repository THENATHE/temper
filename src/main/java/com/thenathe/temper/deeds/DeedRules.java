package com.thenathe.temper.deeds;

import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ProgressSource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Which deeds bring an enchantment on, and by how many points each time. One without a rule, such as another mod's,
 * goes by wear, so nothing is ever stuck. The README lists the rules for players.
 *
 * <p>Rules normally count where {@code progress_source} lets deeds count. Some enchantments are on items that hardly wear
 * while they are at work, or not at all, and go by their rules and nothing else whatever that setting says.
 */
public final class DeedRules {
    private static final Map<ResourceKey<Enchantment>, Map<Deed, Integer>> RULES = new HashMap<>();
    private static final Map<Deed, Integer> WITHOUT_RULE = Map.of(Deed.WEAR, 1);
    private static final Set<ResourceKey<Enchantment>> NEVER_BY_WEAR = new HashSet<>();

    static {
        add(Enchantments.UNBREAKING, Deed.WEAR, 1);

        add(Enchantments.EFFICIENCY, Deed.BLOCK_MINED, 1);
        add(Enchantments.SILK_TOUCH, Deed.BLOCK_MINED, 1);
        add(Enchantments.FORTUNE, Deed.FORTUNE_ASKED, 5);

        add(Enchantments.SHARPNESS, Deed.KILL, 4);
        add(Enchantments.SMITE, Deed.UNDEAD_KILL, 5);
        add(Enchantments.BANE_OF_ARTHROPODS, Deed.ARTHROPOD_KILL, 5);
        add(Enchantments.LOOTING, Deed.KILL, 4);
        add(Enchantments.KNOCKBACK, Deed.HIT, 1);
        add(Enchantments.FIRE_ASPECT, Deed.HIT, 1);
        add(Enchantments.SWEEPING_EDGE, Deed.SWEEP, 2);
        add(Enchantments.DENSITY, Deed.SMASH, 3);
        add(Enchantments.WIND_BURST, Deed.SMASH, 3);
        add(Enchantments.BREACH, Deed.ARMORED_HIT, 2);
        add(Enchantments.LUNGE, Deed.LUNGE, 1);

        add(Enchantments.IMPALING, Deed.WET_KILL, 5);
        add(Enchantments.LOYALTY, Deed.TRIDENT_RETURN, 2);
        add(Enchantments.RIPTIDE, Deed.RIPTIDE, 1);
        add(Enchantments.CHANNELING, Deed.HIT, 1);

        add(Enchantments.POWER, Deed.ARROW_HIT, 2);
        add(Enchantments.PUNCH, Deed.ARROW_HIT, 2);
        add(Enchantments.FLAME, Deed.ARROW_HIT, 1);
        add(Enchantments.PIERCING, Deed.ARROW_HIT, 2);
        // Bows and crossbows only wear when they shoot.
        add(Enchantments.INFINITY, Deed.WEAR, 1);
        add(Enchantments.MULTISHOT, Deed.WEAR, 1);
        add(Enchantments.QUICK_CHARGE, Deed.WEAR, 1);

        add(Enchantments.LUCK_OF_THE_SEA, Deed.CATCH, 1);
        add(Enchantments.LURE, Deed.CATCH, 1);

        add(Enchantments.PROTECTION, Deed.HARM, 1);
        add(Enchantments.FIRE_PROTECTION, Deed.FIRE_HARM, 2);
        add(Enchantments.BLAST_PROTECTION, Deed.EXPLOSION_HARM, 3);
        add(Enchantments.PROJECTILE_PROTECTION, Deed.PROJECTILE_HARM, 2);
        add(Enchantments.FEATHER_FALLING, Deed.FALL_HARM, 3);
        add(Enchantments.THORNS, Deed.THORNS_HIT, 4);
        add(Enchantments.RESPIRATION, Deed.HOLDING_BREATH, 1);
        add(Enchantments.AQUA_AFFINITY, Deed.BLOCK_MINED_UNDER_WATER, 1);
        add(Enchantments.DEPTH_STRIDER, Deed.MOVING_IN_WATER, 1);
        add(Enchantments.FROST_WALKER, Deed.MOVING_ON_FROSTED_ICE, 1);
        add(Enchantments.SOUL_SPEED, Deed.MOVING_ON_SOUL_BLOCKS, 1);
        add(Enchantments.SWIFT_SNEAK, Deed.SNEAKING, 1);

        add(CustomEnchantments.FROST.key(), Deed.HIT, 1);
        add(CustomEnchantments.CLEAVING.key(), Deed.KILL, 4);
        add(CustomEnchantments.DOUBLE_CATCH.key(), Deed.CATCH, 1);
        add(CustomEnchantments.LONG_CAST.key(), Deed.CATCH, 1);
        addAlways(CustomEnchantments.REPLANTING.key(), Deed.CROP_REPLANTED, 1);
        addAlways(CustomEnchantments.REFLECT.key(), Deed.BLOCK, 1);
        addAlways(CustomEnchantments.SPIKES.key(), Deed.BLOCK, 1);
        addAlways(CustomEnchantments.BRACE.key(), Deed.BLOCK, 1);
        addAlways(CustomEnchantments.SWIFTNESS.key(), Deed.TRAVEL, 1);
        addAlways(CustomEnchantments.CUSHION.key(), Deed.FLIGHT_CRASH, 1);
    }

    private DeedRules() {
    }

    /** Adds a rule. An enchantment can have several, and once it has one, wear only counts for it if a rule says so. */
    public static void add(ResourceKey<Enchantment> enchantment, Deed deed, int points) {
        RULES.computeIfAbsent(enchantment, key -> new HashMap<>()).put(deed, points);
    }

    /** Adds a rule that counts whatever {@code progress_source} is, and keeps wear from counting. */
    public static void addAlways(ResourceKey<Enchantment> enchantment, Deed deed, int points) {
        add(enchantment, deed, points);
        NEVER_BY_WEAR.add(enchantment);
    }

    public static boolean hasRule(ResourceKey<Enchantment> enchantment) {
        return RULES.containsKey(enchantment);
    }

    /** What an enchantment gets for a deed; 0 if it isn't there for that, or if the settings have it learn from something else. */
    public static int points(Holder<Enchantment> enchantment, Deed deed, ProgressSource source) {
        return enchantment.unwrapKey().map(key -> points(key, deed, source)).orElse(0);
    }

    static int points(ResourceKey<Enchantment> enchantment, Deed deed, ProgressSource source) {
        if (source == ProgressSource.DEEDS || NEVER_BY_WEAR.contains(enchantment)) {
            return byRule(enchantment, deed);
        }
        if (deed == Deed.WEAR) {
            return 1;
        }
        return source == ProgressSource.BOTH ? byRule(enchantment, deed) : 0;
    }

    private static int byRule(ResourceKey<Enchantment> enchantment, Deed deed) {
        return RULES.getOrDefault(enchantment, WITHOUT_RULE).getOrDefault(deed, 0);
    }
}
