package com.thenathe.temper.pinnacle;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/** Names in moving rainbow colours, for items that have every pinnacle upgrade they can take. */
public final class RainbowNames {
    private static final int CYCLE_MILLIS = 4000;
    private static final int LETTERS_PER_RAINBOW = 20;
    /** Pale enough for blue and violet to be readable on a dark tooltip. */
    private static final float SATURATION = 0.55F;
    private static final long ANSWER_LASTS_MILLIS = 1000;

    /**
     * What an answer was given for. Names are drawn every frame, while the parts of an item that matter here are replaced
     * rather than changed, so comparing them by identity is enough. Tags can change underneath, which is why answers expire.
     */
    private record Answer(Item item, @Nullable ItemEnchantments enchantments, @Nullable RestingEnchantments resting, SettingValues settings,
            HolderLookup.Provider registries, long givenAt, boolean isComplete) {
        private boolean isFor(ItemStack stack, HolderLookup.Provider registries, long now) {
            return stack.is(item) && stack.get(DataComponents.ENCHANTMENTS) == enchantments
                    && stack.get(TemperComponents.RESTING_ENCHANTMENTS) == resting && TemperConfig.values() == settings
                    && registries == this.registries && now - givenAt < ANSWER_LASTS_MILLIS;
        }
    }

    /** One for the tooltip and one for the name over the hotbar, which can be on the screen together. */
    private static final Answer[] ANSWERS = new Answer[2];
    private static int nextAnswer;

    private static volatile @Nullable MinecraftServer server;
    private static volatile Supplier<HolderLookup.@Nullable Provider> clientRegistries = () -> null;

    private RainbowNames() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(starting -> server = starting);
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
    }

    /** @param registries gives those of the world the client is in, or null outside one */
    public static void useOnClient(Supplier<HolderLookup.@Nullable Provider> registries) {
        clientRegistries = registries;
    }

    /** In single-player the server and the client each have their own registries, and an item only goes with one of them. */
    private static HolderLookup.@Nullable Provider registries() {
        MinecraftServer running = server;
        return running != null && running.isSameThread() ? running.registryAccess() : clientRegistries.get();
    }

    /** @param stack a pinnacle item */
    public static boolean has(ItemStack stack) {
        if (!TemperConfig.get(Settings.PINNACLE_NAMES_RAINBOW)) {
            return false;
        }
        HolderLookup.Provider registries = registries();
        return registries != null && isComplete(stack, registries);
    }

    private static synchronized boolean isComplete(ItemStack stack, HolderLookup.Provider registries) {
        long now = Util.getMillis();
        for (Answer answer : ANSWERS) {
            if (answer != null && answer.isFor(stack, registries, now)) {
                return answer.isComplete();
            }
        }
        boolean isComplete = Pinnacle.isComplete(stack, registries);
        ANSWERS[nextAnswer] = new Answer(stack.getItem(), stack.get(DataComponents.ENCHANTMENTS), stack.get(TemperComponents.RESTING_ENCHANTMENTS),
                TemperConfig.values(), registries, now, isComplete);
        nextAnswer = (nextAnswer + 1) % ANSWERS.length;
        return isComplete;
    }

    public static Component color(Component name) {
        return color(name, (float) (Util.getMillis() % CYCLE_MILLIS) / CYCLE_MILLIS);
    }

    /**
     * The same text in the same style, but with a colour for each letter.
     *
     * @param shift how far the colours have moved, from 0 to 1
     */
    static Component color(Component name, float shift) {
        // The style of the whole, with what a click or a hover does, stays in one place instead of being copied to each letter.
        MutableComponent result = Component.empty().setStyle(name.getStyle());
        int[] position = {0};
        name.copy().setStyle(Style.EMPTY).visitWithoutResult((style, text) -> {
            text.codePoints().forEach(letter -> {
                float hue = Mth.positiveModulo((float) position[0]++ / LETTERS_PER_RAINBOW - shift, 1);
                int color = Mth.hsvToRgb(hue, SATURATION, 1) & 0xFFFFFF;
                result.append(Component.literal(Character.toString(letter)).setStyle(style.withColor(color)));
            });
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }
}
