package com.thenathe.temper.leveling;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.DeedRules;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.network.TemperNetworking;
import java.util.List;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

/** The events that earn progress: wear on any item, and kills for what the killer wears. */
public final class ProgressEvents {
    private static final int LEVEL_UP_GLYPHS = 16;
    private static final int FLIGHT_SECONDS_PER_POINT = 10;
    private static final RandomSource RANDOM = RandomSource.createThreadLocalInstance();

    private ProgressEvents() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(ProgressEvents::onDeath);
        AnimalArmorProgress.register();
    }

    /**
     * Something asked for {@code wear} durability from the item. Counted before Unbreaking has its say, so that never
     * slows levelling, and before the wear is taken, so a level gained here already helps with it.
     */
    public static void onWear(ItemStack stack, int wear, @Nullable ServerPlayer player) {
        boolean creative = player != null && player.hasInfiniteMaterials();
        if (wear > 0 && !creative && !BrokenItems.isBroken(stack) && !isIdleFlight(stack, wear, player)) {
            earn(Deed.WEAR, stack, stack.is(TemperTags.LEVELS_AS_ARMOR) ? wear : 1, player);
        }
    }

    /**
     * Armour with wings attached, which other mods make, loses a point for every second in the air. Only some of those
     * count, or a long flight would teach a chestplate as much as a long fight.
     */
    private static boolean isIdleFlight(ItemStack stack, int wear, @Nullable ServerPlayer player) {
        return player != null && player.isFallFlying() && wear == 1
                && stack.has(DataComponents.GLIDER) && stack.is(TemperTags.LEVELS_AS_ARMOR)
                && player.getRandom().nextInt(FLIGHT_SECONDS_PER_POINT) != 0;
    }

    private static void onDeath(LivingEntity victim, DamageSource source) {
        boolean hostile = victim instanceof Enemy || victim.is(TemperTags.COUNTS_AS_HOSTILE);
        if (!hostile || !(source.getEntity() instanceof LivingEntity killer) || killer instanceof Player player && player.hasInfiniteMaterials()) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = killer.getItemBySlot(slot);
            if (stack.is(TemperTags.LEVELS_AS_ARMOR) && belongsIn(stack, slot) && !BrokenItems.isBroken(stack)) {
                earn(Deed.WEAR, stack, 1, killer instanceof ServerPlayer player ? player : null);
            }
        }
    }

    /** Armour counts where it is worn; a shield counts in the off hand. */
    public static boolean belongsIn(ItemStack stack, EquipmentSlot slot) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return slot == (equippable != null ? equippable.slot() : EquipmentSlot.OFFHAND);
    }

    /** Gives each enchantment on the item what the settings and {@link DeedRules} say for a deed, and what curses make of that. */
    public static void earn(Deed deed, ItemStack stack, int times, @Nullable ServerPlayer player) {
        ProgressSource source = TemperConfig.get(Settings.PROGRESS_SOURCE);
        float roll = RANDOM.nextFloat();
        give(stack, enchantment -> Curses.progress(stack, DeedRules.points(enchantment, deed, source) * times, roll), player);
    }

    /** Gives each enchantment on the item exactly these points, and lets the player know about new levels. */
    public static void give(ItemStack stack, ToIntFunction<Holder<Enchantment>> points, @Nullable ServerPlayer player) {
        announce(stack, ItemProgress.add(stack, points), player);
    }

    static void announce(ItemStack stack, List<ItemProgress.LevelUp> levelUps, @Nullable ServerPlayer player) {
        if (player == null || levelUps.isEmpty()) {
            return;
        }
        float pitch = 0.9F + player.getRandom().nextFloat() * 0.1F;
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, pitch);
        player.level().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getEyeY(), player.getZ(), LEVEL_UP_GLYPHS, 0.4, 0.4, 0.4, 0.5);
        levelUps.forEach(levelUp -> TemperNetworking.sendLevelUp(player, levelUp, stack));
    }
}
