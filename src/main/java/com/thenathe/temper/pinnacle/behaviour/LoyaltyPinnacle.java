package com.thenathe.temper.pinnacle.behaviour;

import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Loyalty IV: what a thrown trident kills drops travels back with it. The drops stay ordinary items and orbs in the world all
 * the way, so if anything happens to the trident they are simply left lying there.
 */
public final class LoyaltyPinnacle {
    /** A trident that takes things along. */
    public interface Carrier {
        void temper$carry(List<Entity> drops);
    }

    private LoyaltyPinnacle() {
    }

    public static void drop(DamageSource source, Runnable drops) {
        if (source.getDirectEntity() instanceof ThrownTrident trident && BehaviourPinnacles.has(trident.getWeaponItem(), Enchantments.LOYALTY)) {
            ((Carrier) trident).temper$carry(KillDrops.collect(drops));
        } else {
            drops.run();
        }
    }
}
