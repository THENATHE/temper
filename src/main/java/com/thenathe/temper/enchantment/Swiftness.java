package com.thenathe.temper.enchantment;

import com.thenathe.temper.Temper;
import com.thenathe.temper.compat.SwiftFlight;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ProgressEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Makes gliders faster, see {@link ElytraEnchantments}, and animals in armour or a harness, through their speed
 * attributes. It learns from the distance covered.
 */
public final class Swiftness {
    private static final Identifier MODIFIER = Temper.id("swiftness");
    private static final double WALKING_PER_LEVEL = 0.1;
    private static final double FLYING_AT_FIRST_LEVEL = 0.4;
    private static final double FLYING_PER_FURTHER_LEVEL = 0.2;

    private static final int TICKS_BETWEEN_LOOKS = 20;
    private static final double BLOCKS_PER_POINT = 100;
    /** Nothing moves this far between two looks. It must have been teleported. */
    private static final double TELEPORTED = 150;

    /** How far a creature has come since the enchantment last learned from it. */
    public static final class Journey {
        private int ticks;
        private double blocks;
        private @Nullable Vec3 lastSeen;

        /** @param position where it is now, or null if it isn't moving in a way that counts */
        int pointsAt(@Nullable Vec3 position) {
            double moved = position == null || lastSeen == null ? 0 : position.distanceTo(lastSeen);
            lastSeen = position;
            if (moved < TELEPORTED) {
                blocks += moved;
            }
            int points = (int) (blocks / BLOCKS_PER_POINT);
            blocks -= points * BLOCKS_PER_POINT;
            return points;
        }
    }

    private Swiftness() {
    }

    /** Wings and what animals wear have a switch each. */
    public static boolean worksOn(ItemStack stack) {
        return TemperConfig.get(stack.has(DataComponents.GLIDER) ? Settings.SWIFTNESS_ON_ELYTRA : Settings.SWIFTNESS_ON_ANIMAL_ARMOR);
    }

    /** False if both kinds of item are switched off, and so nothing could use it. */
    static boolean hasUse() {
        return TemperConfig.get(Settings.SWIFTNESS_ON_ELYTRA) || TemperConfig.get(Settings.SWIFTNESS_ON_ANIMAL_ARMOR);
    }

    /** Whether this is Swiftness on a kind of item for which it is switched off. */
    public static boolean isIdleOn(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(CustomEnchantments.SWIFTNESS.key()) && !worksOn(stack);
    }

    /** Runs each tick for every creature on the server, but only looks at it once a second. */
    public static void tick(LivingEntity creature, Journey journey) {
        if (++journey.ticks < TICKS_BETWEEN_LOOKS) {
            return;
        }
        journey.ticks = 0;
        if (creature.isFallFlying()) {
            ElytraEnchantments.learn(creature, CustomEnchantments.SWIFTNESS, journey.pointsAt(creature.position()));
        } else if (creature instanceof Mob animal) {
            lookAtAnimal(animal, journey);
        } else {
            journey.pointsAt(null);
        }
    }

    private static void lookAtAnimal(Mob animal, Journey journey) {
        ItemStack worn = animal.getItemBySlot(EquipmentSlot.BODY);
        int level = 0;
        if (!worn.isEmpty()) {
            SwiftFlight.convert(worn, animal.registryAccess());
            level = worksOn(worn) ? CustomEnchantments.level(worn, CustomEnchantments.SWIFTNESS) : 0;
        }
        speedUp(animal, Attributes.MOVEMENT_SPEED, level * WALKING_PER_LEVEL);
        speedUp(animal, Attributes.FLYING_SPEED, level == 0 ? 0 : FLYING_AT_FIRST_LEVEL + (level - 1) * FLYING_PER_FURTHER_LEVEL);
        if (level > 0 && !animal.isPassenger()) {
            ServerPlayer rider = animal.getControllingPassenger() instanceof ServerPlayer player ? player : null;
            ProgressEvents.onDeed(worn, CustomEnchantments.SWIFTNESS, journey.pointsAt(animal.position()), rider);
        } else {
            journey.pointsAt(null);
        }
    }

    /** Set here and not by the enchantment's data, so that a change of settings also reaches animals already wearing it. */
    private static void speedUp(Mob animal, Holder<Attribute> attribute, double share) {
        AttributeInstance speed = animal.getAttribute(attribute);
        if (speed == null) {
            return;
        }
        AttributeModifier present = speed.getModifier(MODIFIER);
        if (share == 0 && present != null) {
            speed.removeModifier(MODIFIER);
        } else if (share != 0 && (present == null || present.amount() != share)) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
