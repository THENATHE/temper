package com.thenathe.temper.deeds;

/**
 * Something that an enchantment can be there for. Whoever notices it happen calls {@link Deeds#report}, and
 * {@link DeedRules} says which enchantments it brings on. A feature with a deed of its own makes another one of these.
 */
public record Deed(String name) {
    /** A use that costs durability. Counted by {@link com.thenathe.temper.leveling.ProgressEvents}, never reported. */
    public static final Deed WEAR = new Deed("wear");

    /** A block mined with a tool that is faster at it than a hand. */
    public static final Deed BLOCK_MINED = new Deed("block_mined");
    public static final Deed BLOCK_MINED_UNDER_WATER = new Deed("block_mined_under_water");
    public static final Deed CROP_REPLANTED = new Deed("crop_replanted");
    /** A block whose drops Fortune had a say in, whatever they turned out to be. */
    public static final Deed FORTUNE_ASKED = new Deed("fortune_asked");

    /** A blow or a thrown trident that got through. */
    public static final Deed HIT = new Deed("hit");
    public static final Deed ARMORED_HIT = new Deed("armored_hit");
    /** A mace coming down from a height. */
    public static final Deed SMASH = new Deed("smash");
    /** Each creature hit beside the one that was aimed at. */
    public static final Deed SWEEP = new Deed("sweep");
    public static final Deed LUNGE = new Deed("lunge");
    public static final Deed ARROW_HIT = new Deed("arrow_hit");
    public static final Deed KILL = new Deed("kill");
    public static final Deed UNDEAD_KILL = new Deed("undead_kill");
    public static final Deed ARTHROPOD_KILL = new Deed("arthropod_kill");
    /** A sea creature, or anything that was in water or rain. */
    public static final Deed WET_KILL = new Deed("wet_kill");
    public static final Deed TRIDENT_RETURN = new Deed("trident_return");
    public static final Deed RIPTIDE = new Deed("riptide");
    public static final Deed CATCH = new Deed("catch");

    /** Harm to someone in armour, counted as often as a piece of armour would lose durability. */
    public static final Deed HARM = new Deed("harm");
    public static final Deed FIRE_HARM = new Deed("fire_harm");
    public static final Deed EXPLOSION_HARM = new Deed("explosion_harm");
    public static final Deed PROJECTILE_HARM = new Deed("projectile_harm");
    public static final Deed FALL_HARM = new Deed("fall_harm");
    public static final Deed THORNS_HIT = new Deed("thorns_hit");
    /** A shield stopping some of a hit. */
    public static final Deed BLOCK = new Deed("block");
    /** Flying into something, counted by the harm it would have done. */
    public static final Deed FLIGHT_CRASH = new Deed("flight_crash");
    /** A hundred blocks, in the air or as an animal. */
    public static final Deed TRAVEL = new Deed("travel");

    /** These are counted once a second. */
    public static final Deed HOLDING_BREATH = new Deed("holding_breath");
    public static final Deed MOVING_IN_WATER = new Deed("moving_in_water");
    public static final Deed MOVING_ON_FROSTED_ICE = new Deed("moving_on_frosted_ice");
    public static final Deed MOVING_ON_SOUL_BLOCKS = new Deed("moving_on_soul_blocks");
    public static final Deed SNEAKING = new Deed("sneaking");
}
