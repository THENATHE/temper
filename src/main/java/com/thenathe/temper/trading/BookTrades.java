package com.thenathe.temper.trading;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.loot.EnchantmentBooks;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** Enchanted books from traders other than librarians, offered beside what they sell anyway. */
public final class BookTrades {
    private static final Map<ResourceKey<VillagerProfession>, List<Item>> SPECIALITIES = Map.of(
            VillagerProfession.FLETCHER, List.of(Items.BOW, Items.CROSSBOW),
            VillagerProfession.FISHERMAN, List.of(Items.FISHING_ROD));
    private static final Item TYPICAL_TOOL = Items.DIAMOND_PICKAXE;

    private static final int MASTER_PRICE = 36;
    private static final int MASTER_USES = 3;
    private static final int MASTER_EXPERIENCE = 30;
    private static final float MASTER_PRICE_MULTIPLIER = 0.2F;

    private static final int WANDERING_TRADER_OUT_OF = 4;
    private static final int WANDERING_TRADER_LEAST_PRICE = 48;
    private static final int WANDERING_TRADER_MOST_PRICE = 64;

    private BookTrades() {
    }

    /** Called when a villager has just got the offers of its level. */
    public static void addToVillager(Villager villager) {
        VillagerData data = villager.getVillagerData();
        if (data.level() < VillagerData.MAX_VILLAGER_LEVEL || !TemperConfig.get(Settings.MASTER_VILLAGER_BOOKS)) {
            return;
        }
        data.profession().unwrapKey().map(SPECIALITIES::get).ifPresent(items ->
                add(villager, enchantment -> isFor(enchantment, items), MASTER_PRICE, MASTER_USES, MASTER_EXPERIENCE, MASTER_PRICE_MULTIPLIER));
    }

    public static void addToWanderingTrader(WanderingTrader trader) {
        if (!TemperConfig.get(Settings.WANDERING_TRADER_BOOKS) || trader.getRandom().nextInt(WANDERING_TRADER_OUT_OF) != 0) {
            return;
        }
        int price = trader.getRandom().nextIntBetweenInclusive(WANDERING_TRADER_LEAST_PRICE, WANDERING_TRADER_MOST_PRICE);
        add(trader, enchantment -> enchantment.is(EnchantmentTags.TREASURE), price, 1, 1, 0);
    }

    private static void add(AbstractVillager trader, Predicate<Holder<Enchantment>> wanted, int price, int uses, int experience, float multiplier) {
        EnchantmentBooks.random(trader.registryAccess(), trader.getRandom(), wanted).ifPresent(book -> trader.getOffers().add(
                new MerchantOffer(new ItemCost(Items.EMERALD, price), Optional.of(new ItemCost(Items.BOOK)), book, uses, experience, multiplier)));
    }

    /** Whether the enchantment is about these items, unlike Unbreaking and the like, which a pickaxe takes too. */
    private static boolean isFor(Holder<Enchantment> enchantment, List<Item> items) {
        return items.stream().anyMatch(item -> fits(enchantment, item)) && !fits(enchantment, TYPICAL_TOOL);
    }

    private static boolean fits(Holder<Enchantment> enchantment, Item item) {
        return enchantment.value().getSupportedItems().contains(BuiltInRegistries.ITEM.wrapAsHolder(item));
    }
}
