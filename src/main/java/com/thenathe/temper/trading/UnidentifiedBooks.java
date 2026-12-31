package com.thenathe.temper.trading;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** Librarians' books that only reveal their enchantment once they are bought, so no villager can be rerolled for one. */
public final class UnidentifiedBooks {
    record Terms(int emeralds, int uses, int experience) {
    }

    /** The highest level at which librarians sell enchanted books. */
    private static final int LAST_LEVEL = 4;
    /** The game asks 5 to 19 emeralds for a book at level I. */
    private static final int MOST_EMERALDS = 19;
    private static final int MIDDLE_EMERALDS = 12;
    private static final int VANILLA_USES = 12;
    /** What the game's librarians learn from each book they sell, from their first level on. */
    private static final List<Integer> VANILLA_EXPERIENCE = List.of(1, 5, 10, 15);
    private static final float PRICE_MULTIPLIER = 0.2F;

    private UnidentifiedBooks() {
    }

    /** The offer a librarian makes in place of one for an enchanted book; any other offer is returned unchanged. */
    public static MerchantOffer replace(MerchantOffer offer, Villager villager) {
        boolean librarian = villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN);
        if (!librarian || !offer.getResult().is(Items.ENCHANTED_BOOK) || !TemperConfig.get(Settings.UNIDENTIFIED_BOOKS)) {
            return offer;
        }
        return offer(villager.getVillagerData().level());
    }

    /**
     * A novice asks the most the game would, and the price falls evenly to the middle of the game's range. Librarians have as
     * many copies as their level, and selling them all teaches as much as selling out does in the game.
     */
    static Terms terms(int librarianLevel) {
        int level = Math.clamp(librarianLevel, 1, LAST_LEVEL);
        int emeralds = MIDDLE_EMERALDS + Math.ceilDiv((MOST_EMERALDS - MIDDLE_EMERALDS) * (LAST_LEVEL - level), LAST_LEVEL - 1);
        return new Terms(emeralds, level, VANILLA_USES * VANILLA_EXPERIENCE.get(level - 1) / level);
    }

    private static MerchantOffer offer(int librarianLevel) {
        Terms terms = terms(librarianLevel);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(TemperComponents.UNIDENTIFIED, Unit.INSTANCE);
        return new MerchantOffer(new ItemCost(Items.EMERALD, terms.emeralds()), Optional.of(new ItemCost(Items.BOOK)), book,
                terms.uses(), terms.experience(), PRICE_MULTIPLIER);
    }

    public static boolean isUnidentified(ItemStack stack) {
        return stack.has(TemperComponents.UNIDENTIFIED);
    }

    /** Settles what a book holds. Called wherever a trade's result is taken; does nothing to any other item. */
    public static void identify(ServerPlayer player, ItemStack stack) {
        if (!isUnidentified(stack)) {
            return;
        }
        List<Holder<Enchantment>> possible = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.TRADEABLE)
                .map(HolderSet.Named::stream).stream().flatMap(stream -> stream)
                .filter(enchantment -> !DisabledEnchantments.isDisabled(enchantment))
                .toList();
        Util.getRandomSafe(possible, player.getRandom()).ifPresent(enchantment -> {
            stack.remove(TemperComponents.UNIDENTIFIED);
            stack.enchant(enchantment, 1);
        });
    }
}
