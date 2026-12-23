package com.thenathe.temper.durability;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Armour that never wears out can still be worn down by other players, if that setting is on. It breaks but stays, and
 * protects nobody until it is repaired.
 */
public final class PvpArmorWear {
    /** Whether the armour being hurt right now is hurt by another player. Damage is only ever dealt on the server's thread. */
    private static boolean hitByPlayer;

    private PvpArmorWear() {
    }

    /** Runs what a hit does to someone's armour. */
    public static void whileHit(LivingEntity wearer, DamageSource source, Runnable hurtArmor) {
        boolean before = hitByPlayer;
        hitByPlayer = isFromAnotherPlayer(wearer, source);
        try {
            hurtArmor.run();
        } finally {
            hitByPlayer = before;
        }
    }

    /**
     * Whoever the game holds responsible decides: a player's own blows, and the arrows, tridents, fireworks and TNT they
     * sent, count. Their pets do not, nor does harm that has no one behind it, such as lava they poured.
     */
    public static boolean isFromAnotherPlayer(LivingEntity wearer, DamageSource source) {
        return wearer instanceof Player && source.getEntity() instanceof Player attacker && attacker != wearer;
    }

    /** Whether the setting makes a difference to this item. */
    public static boolean concerns(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return TemperConfig.get(Settings.PVP_ARMOR_WEAR) && equippable != null && equippable.damageOnHurt()
                && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && NeverWears.appliesTo(stack);
    }

    /** Whether the item is armour that a player is wearing down at this moment. */
    public static boolean isWearing(ItemStack stack) {
        return hitByPlayer && concerns(stack);
    }

    /** Such a hit wears the armour as it would if Unbreaking V weren't perfect. */
    public static int wear(int amount, RandomSource random) {
        float ignored = UnbreakingRule.chanceToIgnore(UnbreakingRule.MAX_LEVEL, false);
        int wear = 0;
        for (int point = 0; point < amount; point++) {
            if (random.nextFloat() >= ignored) {
                wear++;
            }
        }
        return wear;
    }
}
