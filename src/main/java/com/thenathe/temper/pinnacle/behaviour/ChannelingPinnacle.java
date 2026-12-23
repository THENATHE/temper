package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** Channeling II: the lightning leaves the thrower and everything lying around alone, and starts no fires. */
public final class ChannelingPinnacle {
    /** A bolt of lightning that can be told what to spare. */
    public interface Bolt {
        void temper$spare(@Nullable Entity thrower);
    }

    private ChannelingPinnacle() {
    }

    public static void onSummoned(@Nullable Entity summoned, EnchantedItemInUse item) {
        if (summoned instanceof Bolt bolt && BehaviourPinnacles.has(item.itemStack(), Enchantments.CHANNELING)) {
            bolt.temper$spare(item.owner());
        }
    }

    public static boolean isSpared(Entity struck, @Nullable Entity thrower) {
        return struck == thrower || struck instanceof ItemEntity || struck instanceof ExperienceOrb;
    }
}
