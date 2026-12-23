package com.thenathe.temper.leveling;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.leveling.ItemProgress.LevelUp;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/**
 * Progress for what animals wear. Wolf armour wears out and learns from that like any other item. Horse and nautilus
 * armour never does, so it learns from the hits the animal takes and from what its enchantments do.
 */
public final class AnimalArmorProgress {
    /** The damage for which a player's armour wears by one point. */
    private static final float DAMAGE_PER_POINT = 4.0F;
    private static final double NOTICE_DISTANCE = 32.0;

    private AnimalArmorProgress() {
    }

    static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register(AnimalArmorProgress::onHurt);
    }

    private static void onHurt(LivingEntity animal, DamageSource source, float dealt, float taken, boolean blocked) {
        boolean concernsArmor = !source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypeTags.IS_FALL);
        if (dealt > 0 && concernsArmor) {
            earn(animal, animal.getItemBySlot(EquipmentSlot.BODY), (int) Math.max(1, dealt / DAMAGE_PER_POINT));
        }
    }

    /** An enchantment did something that would have worn armour, or that armour can learn from. */
    public static void onWork(EnchantedItemInUse item, int amount) {
        if (item.inSlot() == EquipmentSlot.BODY && item.owner() != null) {
            earn(item.owner(), item.itemStack(), amount);
        }
    }

    private static void earn(LivingEntity animal, ItemStack armor, int amount) {
        if (armor.is(TemperTags.ANIMAL_ARMOR) && !armor.isDamageableItem()) {
            ProgressEvents.earn(armor, amount, keeper(animal));
        }
    }

    /** Tells the animal's keeper what went up since {@code before}. */
    public static void announce(LivingEntity animal, ItemStack armor, ItemEnchantments before) {
        ItemEnchantments now = armor.getEnchantments();
        ServerPlayer keeper = now.equals(before) ? null : keeper(animal);
        if (keeper != null) {
            List<LevelUp> levelUps = now.keySet().stream()
                    .filter(enchantment -> now.getLevel(enchantment) > before.getLevel(enchantment))
                    .map(enchantment -> new LevelUp(enchantment, now.getLevel(enchantment)))
                    .toList();
            ProgressEvents.announce(armor, levelUps, keeper);
        }
    }

    /** Whoever rides the animal, or its owner if they are near enough to care. */
    private static @Nullable ServerPlayer keeper(LivingEntity animal) {
        if (animal.getControllingPassenger() instanceof ServerPlayer rider) {
            return rider;
        }
        if (animal instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner && owner.level() == animal.level()
                && owner.closerThan(animal, NOTICE_DISTANCE)) {
            return owner;
        }
        return null;
    }
}
