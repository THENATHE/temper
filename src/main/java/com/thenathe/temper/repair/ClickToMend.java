package com.thenathe.temper.repair;

import com.thenathe.temper.advancement.Milestones;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingRepair;
import com.thenathe.temper.history.HistoryKeeper;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/** Sneaking and using an item whose Mending repairs with experience puts some of the player's own into it. */
public final class ClickToMend {
    /** For one use. Holding the button down uses the item five times a second. */
    private static final int EXPERIENCE_PER_USE = 20;
    /** Uses closer together than this are one repair to the item's history. */
    private static final int TICKS_BETWEEN_REPAIRS = 20;

    private static final Map<ServerPlayer, Integer> LAST_USE = new WeakHashMap<>();

    private ClickToMend() {
    }

    public static void register() {
        UseItemCallback.EVENT.register(ClickToMend::use);
    }

    private static InteractionResult use(Player player, Level level, InteractionHand hand) {
        ItemStack item = player.getItemInHand(hand);
        if (!TemperConfig.get(Settings.CLICK_TO_MEND) || !player.isSecondaryUseActive() || player.isSpectator() || player.hasInfiniteMaterials()
                || !item.isDamaged() || Curses.refusesRepair(item) || !MendingRepair.drawsExperience(MendingRepair.levelOn(item)) || hasOtherUse(player, item)
                || !player.getItemInHand(other(hand)).isEmpty()) {
            return InteractionResult.PASS;
        }
        int experience = Math.min(EXPERIENCE_PER_USE, Experience.of(player));
        if (experience == 0) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            mend(serverPlayer, item, experience);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Someone who sneaks with a drawn bow or a raised shield wants just that, and with something in the other hand the
     * click may be meant for it.
     */
    private static boolean hasOtherUse(Player player, ItemStack item) {
        return item.getUseDuration(player) > 0 || item.getItem() instanceof FishingRodItem;
    }

    private static InteractionHand other(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private static void mend(ServerPlayer player, ItemStack item, int experience) {
        int asInVanilla = EnchantmentHelper.modifyDurabilityToRepairFromXp(player.level(), item, experience);
        int durability = MendingRepair.durabilityFor(player.level(), item, experience, asInVanilla);
        boolean wasBroken = BrokenItems.isBroken(item);
        int repaired = Math.min(durability, item.getDamageValue());
        item.setDamageValue(item.getDamageValue() - repaired);
        int tick = player.level().getServer().getTickCount();
        Integer last = LAST_USE.put(player, tick);
        boolean isNewRepair = last == null || tick - last > TICKS_BETWEEN_REPAIRS;
        if (isNewRepair) {
            HistoryKeeper.noteRepair(item);
        }
        if (isNewRepair || wasBroken) {
            Milestones.repaired(player, item, wasBroken);
        }
        player.giveExperiencePoints(-Experience.spentOn(repaired, durability, experience));
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.2F,
                0.8F + player.getRandom().nextFloat() * 0.2F);
    }
}
