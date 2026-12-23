package com.thenathe.temper.pinnacle.behaviour;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Respiration IV: clear sight while the head is under water. It is an ordinary status effect given by the server, so
 * nothing about how the game draws water changes, and shader packs see what they would see of a potion.
 */
public final class RespirationPinnacle {
    private RespirationPinnacle() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(RespirationPinnacle::update));
    }

    /** Gives, renews or takes away the effect. Nobody with a Night Vision of their own gets it. */
    public static void update(ServerPlayer player) {
        if (!seesClearly(player)) {
            if (ClearSight.isOn(player)) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        } else if (!player.hasEffect(MobEffects.NIGHT_VISION)
                || player.getEffect(MobEffects.NIGHT_VISION) instanceof ClearSight current && current.isRunningOut()) {
            player.addEffect(new ClearSight());
        }
    }

    @SuppressWarnings("deprecation") // The game itself asks for the head under water with this tag.
    private static boolean seesClearly(LivingEntity entity) {
        return entity.isAlive() && entity.isEyeInFluid(FluidTags.WATER) && !BehaviourPinnacles.equipped(entity, Enchantments.RESPIRATION).isEmpty();
    }
}
