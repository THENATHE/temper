package com.thenathe.temper.leveling;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.MovementDeeds;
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
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/**
 * Progress for what animals wear. It doesn't wear, so it learns from the hits the animal takes and from what its
 * enchantments do. Only wolf armour that the settings let wear learns from that instead, like any other item.
 */
public final class AnimalArmorProgress {
    /** The damage for which a player's armour wears by one point. */
    private static final float DAMAGE_PER_POINT = 4.0F;
    /** How many blocks an animal swims with Depth Strider for one point, on average. */
    private static final int BLOCKS_SWUM_PER_POINT = 10;
    /** What players do for a second to earn a point, animals do for this many blocks. */
    private static final int BLOCKS_PER_DEED = 5;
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

    /**
     * An animal got to another block, which counts if it swam there with Depth Strider. Nautiluses never stop swimming, so
     * it only counts with a rider or the owner around.
     */
    public static void onMove(LivingEntity animal) {
        ItemStack armor = animal.getItemBySlot(EquipmentSlot.BODY);
        if (armor.isEmpty() || keeper(animal) == null) {
            return;
        }
        if (animal.isInWater() && hasDepthStrider(armor) && animal.getRandom().nextInt(BLOCKS_SWUM_PER_POINT) == 0) {
            earn(animal, armor, 1);
        }
        if (animal.getRandom().nextInt(BLOCKS_PER_DEED) == 0) {
            MovementDeeds.reportFooting(animal, EquipmentSlot.BODY);
        }
    }

    private static boolean hasDepthStrider(ItemStack armor) {
        return armor.getEnchantments().keySet().stream().anyMatch(enchantment -> enchantment.is(Enchantments.DEPTH_STRIDER));
    }

    private static void earn(LivingEntity animal, ItemStack armor, int amount) {
        if (armor.is(TemperTags.ANIMAL_ARMOR) && !armor.isDamageableItem()) {
            ProgressEvents.earn(Deed.WEAR, armor, amount, keeper(animal));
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
    public static @Nullable ServerPlayer keeper(LivingEntity animal) {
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
