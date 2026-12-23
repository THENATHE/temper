package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.leveling.ProgressEvents;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/** Thorns IV and Soul Speed IV: what they do no longer wears the armour. */
public final class WearlessPinnacles {
    /** The item whose enchantment is at work right now without wearing it. Only the server thread gets here. */
    private static @Nullable ItemStack spared;

    private WearlessPinnacles() {
    }

    /** Runs the effects of one enchantment on one item. They can set off another item's, whose turn then comes in between. */
    public static void run(Enchantment enchantment, ItemStack stack, Runnable effects) {
        ItemStack before = spared;
        spared = isWearless(enchantment, stack) ? stack : null;
        try {
            effects.run();
        } finally {
            spared = before;
        }
    }

    private static boolean isWearless(Enchantment enchantment, ItemStack stack) {
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Holder<Enchantment> present = entry.getKey();
            if (present.value() == enchantment) {
                return present.is(Enchantments.THORNS) && BehaviourPinnacles.has(stack, Enchantments.THORNS)
                        || present.is(Enchantments.SOUL_SPEED) && BehaviourPinnacles.has(stack, Enchantments.SOUL_SPEED);
            }
        }
        return false;
    }

    /**
     * Whether an enchantment's effect may not wear the item. The rest of the piece levels from wear, so what this would
     * have cost still counts for it.
     */
    public static boolean spares(ItemStack stack, int wear, @Nullable ServerPlayer player) {
        if (stack != spared || wear <= 0) {
            return false;
        }
        if (stack.isDamageableItem()) {
            ProgressEvents.onWear(stack, wear, player);
        }
        return true;
    }
}
