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
    private record Terms(int emeralds, int uses, int experience) {
    }

    /** For librarians of level 1 to 4. */
    private static final List<Terms> TERMS = List.of(new Terms(15, 1, 6), new Terms(18, 1, 15), new Terms(20, 2, 25), new Terms(24, 3, 45));
    private static final float PRICE_MULTIPLIER = 0.2F;

    private UnidentifiedBooks() {
    }

    /** The offer a librarian makes in place of one for an enchanted book; any other offer is returned unchanged. */
    public static MerchantOffer replace(MerchantOffer offer, Villager villager) {
        boolean librarian = villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN);
        if (!librarian || !offer.getResult().is(Items.ENCHANTED_BOOK) || !TemperConfig.get(Settings.RANDOMIZED_LIBRARIANS)) {
            return offer;
        }
        return offer(villager.getVillagerData().level());
    }

    static MerchantOffer offer(int librarianLevel) {
        Terms terms = TERMS.get(Math.clamp(librarianLevel, 1, TERMS.size()) - 1);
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
