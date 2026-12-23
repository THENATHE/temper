package com.thenathe.temper.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.Temper;
import java.util.Optional;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** What Temper's advancements listen for. Each one reports a number, and an advancement asks for at least so many. */
public final class TemperTriggers extends SimpleCriterionTrigger<TemperTriggers.AtLeast> {
    /** Books around a table that was opened. */
    public static final TemperTriggers TABLE_BOOKS = register("table_books");
    /** Enchantments shelved around a table that was opened. */
    public static final TemperTriggers TABLE_UNLOCKS = register("table_unlocks");
    public static final TemperTriggers MOVED_ENCHANTMENT = register("moved_enchantment");
    /** Upgrades the item just upgraded has had in all. */
    public static final TemperTriggers PINNACLE_UPGRADES = register("pinnacle_upgrades");
    /** Pinnacle items carried and worn at once. */
    public static final TemperTriggers PINNACLE_ITEMS = register("pinnacle_items");
    /** The level that an enchantment just reached through use. */
    public static final TemperTriggers LEVELED_UP = register("leveled_up");
    /** The same, for one that has no higher level. */
    public static final TemperTriggers MAXIMUM = register("maximum");
    public static final TemperTriggers READY_ITEM = register("ready_item");
    public static final TemperTriggers BEHAVIOUR_PINNACLE = register("behaviour_pinnacle");
    public static final TemperTriggers LIFTED_CURSE = register("lifted_curse");
    public static final TemperTriggers BARGAINED = register("bargained");
    public static final TemperTriggers SWAPPED = register("swapped");
    public static final TemperTriggers REPAIRED_BROKEN = register("repaired_broken");
    public static final TemperTriggers FED_BOOK = register("fed_book");
    public static final TemperTriggers USED_KIT = register("used_kit");
    public static final TemperTriggers GILDED = register("gilded");

    public record AtLeast(Optional<Holder<LootItemCondition>> player, int count) implements SimpleInstance {
        public static final Codec<AtLeast> CODEC = RecordCodecBuilder.create(fields -> fields.group(
                LootItemCondition.CODEC.optionalFieldOf("player").forGetter(AtLeast::player),
                Codec.INT.optionalFieldOf("at_least", 1).forGetter(AtLeast::count)
        ).apply(fields, AtLeast::new));
    }

    private TemperTriggers() {
    }

    public static void register() {
        // Loading the class registers everything above.
    }

    private static TemperTriggers register(String name) {
        return Registry.register(BuiltInRegistries.TRIGGER_TYPES, Temper.id(name), new TemperTriggers());
    }

    @Override
    public Codec<AtLeast> codec() {
        return AtLeast.CODEC;
    }

    public void trigger(ServerPlayer player, int number) {
        trigger(player, wanted -> number >= wanted.count());
    }
}
