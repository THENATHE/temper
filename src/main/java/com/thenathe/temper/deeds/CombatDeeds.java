package com.thenathe.temper.deeds;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.enchantment.ShieldEnchantments;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.leveling.ProgressEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** What weapons do to others, and what armour goes through. */
final class CombatDeeds {
    /** The game takes a point of durability from armour for this much harm, and at least one. */
    private static final float HARM_PER_POINT = 4.0F;

    private CombatDeeds() {
    }

    static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, dealt, taken, blocked) -> {
            if (!blocked || taken > 0) {
                onHit(victim, source);
                onHarm(victim, source, dealt);
            }
        });
        // The game reports the last hit only as a death.
        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            onHit(victim, source);
            onKill(victim, source);
        });
    }

    private static void onHit(LivingEntity victim, DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == victim) {
            return;
        }
        if (source.is(DamageTypes.THORNS)) {
            if (!ShieldEnchantments.areSpikesHurting()) {
                reportWorn(Deed.THORNS_HIT, attacker, 1);
            }
            return;
        }
        ItemStack weapon = weapon(source, attacker);
        if (isShot(source)) {
            Deeds.report(Deed.ARROW_HIT, weapon, 1, attacker);
            return;
        }
        Deeds.report(Deed.HIT, weapon, 1, attacker);
        if (victim.getArmorValue() > 0) {
            Deeds.report(Deed.ARMORED_HIT, weapon, 1, attacker);
        }
        if (source.is(DamageTypes.MACE_SMASH)) {
            Deeds.report(Deed.SMASH, weapon, 1, attacker);
        }
    }

    private static void onKill(LivingEntity victim, DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == victim || source.is(DamageTypes.THORNS)) {
            return;
        }
        ItemStack weapon = weapon(source, attacker);
        Deeds.report(Deed.KILL, weapon, 1, attacker);
        if (victim.is(EntityTypeTags.SENSITIVE_TO_SMITE)) {
            Deeds.report(Deed.UNDEAD_KILL, weapon, 1, attacker);
        }
        if (victim.is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            Deeds.report(Deed.ARTHROPOD_KILL, weapon, 1, attacker);
        }
        if (victim.is(EntityTypeTags.SENSITIVE_TO_IMPALING) || victim.isInWaterOrRain()) {
            Deeds.report(Deed.WET_KILL, weapon, 1, attacker);
        }
        if (attacker instanceof ServerPlayer player) {
            HistoryKeeper.countKill(player, weapon);
        }
    }

    private static void onHarm(LivingEntity victim, DamageSource source, float harm) {
        if (harm <= 0 || source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        int times = (int) Math.max(1, harm / HARM_PER_POINT);
        reportWorn(Deed.HARM, victim, times);
        if (source.is(DamageTypeTags.IS_FIRE)) {
            reportWorn(Deed.FIRE_HARM, victim, times);
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            reportWorn(Deed.EXPLOSION_HARM, victim, times);
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            reportWorn(Deed.PROJECTILE_HARM, victim, times);
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            reportWorn(Deed.FALL_HARM, victim, times);
        }
    }

    private static void reportWorn(Deed deed, LivingEntity wearer, int times) {
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (stack.is(TemperTags.LEVELS_AS_ARMOR) && ProgressEvents.belongsIn(stack, slot)) {
                Deeds.report(deed, stack, times, wearer);
            }
        }
    }

    private static boolean isShot(DamageSource source) {
        return source.getDirectEntity() instanceof AbstractArrow arrow && !(arrow instanceof ThrownTrident);
    }

    /** The item itself. An arrow only knows a copy of what shot it, so the bow is looked for on whoever shot. */
    private static ItemStack weapon(DamageSource source, LivingEntity attacker) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!isShot(source)) {
            return weapon;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            if (attacker.getItemInHand(hand).is(weapon.getItem())) {
                return attacker.getItemInHand(hand);
            }
        }
        if (attacker instanceof ServerPlayer player) {
            for (ItemStack stack : player.getInventory()) {
                if (stack.is(weapon.getItem())
                        && EnchantmentHelper.getEnchantmentsForCrafting(stack).equals(EnchantmentHelper.getEnchantmentsForCrafting(weapon))) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
