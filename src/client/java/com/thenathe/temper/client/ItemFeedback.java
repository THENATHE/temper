package com.thenathe.temper.client;

import com.thenathe.temper.network.TemperNetworking.Feedback;
import com.thenathe.temper.network.TemperNetworking.FeedbackPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;

/** Sounds and particles for what happens to the player's items. Only they notice them, and can switch them off. */
final class ItemFeedback {
    private static final int LEVEL_UP_GLYPHS = 16;
    private static final int REPAIR_SPARKS = 6;
    private static final int READY_SPARKS = 10;

    /** Several enchantments can gain a level at once. */
    private static long lastLevelUp = -1;

    private ItemFeedback() {
    }

    static void levelUp(Minecraft client) {
        if (client.player == null || client.player.level().getGameTime() == lastLevelUp) {
            return;
        }
        lastLevelUp = client.player.level().getGameTime();
        play(client.player, SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 0.9F);
        scatter(client.player, ParticleTypes.ENCHANT, LEVEL_UP_GLYPHS, 0.5);
    }

    static void receive(Minecraft client, FeedbackPayload payload) {
        LocalPlayer player = client.player;
        if (player == null) {
            return;
        }
        if (payload.feedback() == Feedback.READY) {
            play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
            scatter(player, ParticleTypes.END_ROD, READY_SPARKS, 0.03);
            LevelUpNotice.add(client, Component.translatable("temper.ready", payload.itemName()));
            return;
        }
        // Every way of repairing makes a sound already, except for experience, which only gets one for a broken item.
        if (payload.feedback() == Feedback.RESTORED) {
            play(player, SoundEvents.SMITHING_TABLE_USE, 0.4F, 1.4F);
        }
        scatter(player, ParticleTypes.WAX_OFF, REPAIR_SPARKS, 1.0);
    }

    private static void play(LocalPlayer player, SoundEvent sound, float volume, float pitch) {
        if (ClientSettings.get().sounds) {
            player.playSound(sound, volume, pitch + player.getRandom().nextFloat() * 0.1F);
        }
    }

    /** Around the chest, where they are in sight without filling the view. */
    private static void scatter(LocalPlayer player, ParticleOptions particle, int count, double speed) {
        if (!ClientSettings.get().particles) {
            return;
        }
        RandomSource random = player.getRandom();
        for (int i = 0; i < count; i++) {
            player.level().addParticle(particle, player.getRandomX(0.9), player.getY(0.4 + 0.5 * random.nextDouble()), player.getRandomZ(0.9),
                    random.nextGaussian() * speed, random.nextGaussian() * speed, random.nextGaussian() * speed);
        }
    }
}
