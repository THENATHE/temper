package com.thenathe.temper.deeds;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ProgressSource;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What boots, leggings and helmets do on the way. Looked at once a second, and only where deeds count. */
public final class MovementDeeds {
    private static final int TICKS_BETWEEN_LOOKS = 20;
    private static final double LEAST_DISTANCE = 0.75;
    /** Further than this in a second is a teleport. */
    private static final double MOST_DISTANCE = 100;

    private static final Map<UUID, Vec3> LAST_SEEN = new HashMap<>();

    private MovementDeeds() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % TICKS_BETWEEN_LOOKS == 0 && TemperConfig.get(Settings.PROGRESS_SOURCE) != ProgressSource.WEAR) {
                server.getPlayerList().getPlayers().forEach(MovementDeeds::look);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> LAST_SEEN.remove(listener.player.getUUID()));
    }

    public static void look(ServerPlayer player) {
        Vec3 before = LAST_SEEN.put(player.getUUID(), player.position());
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        // With a potion or a conduit the air doesn't run down, and Respiration has nothing to do.
        if (player.isEyeInFluid(FluidTags.WATER) && player.getAirSupply() < player.getMaxAirSupply()) {
            report(Deed.HOLDING_BREATH, player, EquipmentSlot.HEAD);
        }
        double distance = before == null ? 0 : before.distanceTo(player.position());
        if (distance < LEAST_DISTANCE || distance > MOST_DISTANCE || player.isPassenger() || player.getAbilities().flying) {
            return;
        }
        reportFooting(player, EquipmentSlot.FEET);
        if (player.onGround() && player.isCrouching()) {
            report(Deed.SNEAKING, player, EquipmentSlot.LEGS);
        }
    }

    /** What someone on the move is moving through or on, for the armour in {@code slot}. */
    public static void reportFooting(LivingEntity mover, EquipmentSlot slot) {
        if (mover.isInWater()) {
            report(Deed.MOVING_IN_WATER, mover, slot);
        }
        if (!mover.onGround()) {
            return;
        }
        BlockState ground = mover.level().getBlockState(mover.getOnPos());
        if (ground.is(BlockTags.SOUL_SPEED_BLOCKS)) {
            report(Deed.MOVING_ON_SOUL_BLOCKS, mover, slot);
        }
        if (ground.is(Blocks.FROSTED_ICE)) {
            report(Deed.MOVING_ON_FROSTED_ICE, mover, slot);
        }
    }

    private static void report(Deed deed, LivingEntity mover, EquipmentSlot slot) {
        Deeds.report(deed, mover.getItemBySlot(slot), 1, mover);
    }
}
