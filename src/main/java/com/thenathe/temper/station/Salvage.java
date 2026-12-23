package com.thenathe.temper.station;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.repair.RepairMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.enchantment.Repairable;

/** Cutting tools, weapons and armour back into some of their material in a stonecutter. The less worn, the more comes back. */
public final class Salvage {
    private static final int NUGGETS_PER_INGOT = 9;
    /** An ingot of netherite is made from this many. */
    private static final int SCRAP_PER_NETHERITE_ITEM = 4;

    private record Kind(TagKey<Item> items, int pieces) {
    }

    /** What the game's recipes for these take. */
    private static final List<Kind> KINDS = List.of(
            new Kind(ItemTags.SWORDS, 2), new Kind(ItemTags.AXES, 3), new Kind(ItemTags.PICKAXES, 3), new Kind(ItemTags.SHOVELS, 1),
            new Kind(ItemTags.HOES, 2), new Kind(ItemTags.SPEARS, 1), new Kind(ItemTags.HEAD_ARMOR, 5), new Kind(ItemTags.CHEST_ARMOR, 8),
            new Kind(ItemTags.LEG_ARMOR, 7), new Kind(ItemTags.FOOT_ARMOR, 4));

    private static final Map<Item, Item> NUGGETS = Map.of(Items.IRON_INGOT, Items.IRON_NUGGET, Items.GOLD_INGOT, Items.GOLD_NUGGET,
            Items.COPPER_INGOT, Items.COPPER_NUGGET);

    /** A recipe made up for one item in one stonecutter. The game mustn't note it down for the player, since no data pack has it. */
    private static final class Cut extends StonecutterRecipe {
        Cut(Ingredient ingredient, ItemStackTemplate result) {
            super(new Recipe.CommonInfo(false), ingredient, result);
        }

        @Override
        public boolean isSpecial() {
            return true;
        }
    }

    private Salvage() {
    }

    /** What the item can be cut into, one stack for each choice; empty if it is worth nothing. */
    public static List<ItemStack> yields(ItemStack stack) {
        // Wings joined to a chestplate by another mod would be lost, and wings alone have no recipe.
        if (!TemperConfig.get(Settings.SALVAGE) || !stack.isDamageableItem() || stack.getCount() != 1 || stack.has(DataComponents.GLIDER)) {
            return List.of();
        }
        int pieces = KINDS.stream().filter(kind -> stack.is(kind.items())).findFirst().map(Kind::pieces).orElse(0);
        Item material = pieces == 0 ? null : materialOf(stack).orElse(null);
        if (material == null) {
            return List.of();
        }
        int percent = TemperConfig.get(Settings.SALVAGE_PERCENT);
        int left = stack.getMaxDamage() - stack.getDamageValue();
        List<ItemStack> yields = new ArrayList<>();
        int whole = RepairMath.shareLeft(pieces, percent, left, stack.getMaxDamage());
        if (whole > 0) {
            yields.add(new ItemStack(material, whole));
        } else if (NUGGETS.containsKey(material)) {
            int nuggets = RepairMath.shareLeft(pieces * NUGGETS_PER_INGOT, percent, left, stack.getMaxDamage());
            if (nuggets > 0) {
                yields.add(new ItemStack(NUGGETS.get(material), nuggets));
            }
        }
        if (stack.is(TemperTags.REPAIRED_WITH_DIAMOND)) {
            int scrap = RepairMath.shareLeft(SCRAP_PER_NETHERITE_ITEM, percent, left, stack.getMaxDamage());
            if (scrap > 0) {
                yields.add(new ItemStack(Items.NETHERITE_SCRAP, scrap));
            }
        }
        return yields;
    }

    /** Netherite gear is diamond gear with a little netherite. Anything else is made of what repairs it. */
    private static Optional<Item> materialOf(ItemStack stack) {
        if (stack.is(TemperTags.REPAIRED_WITH_DIAMOND)) {
            return Optional.of(Items.DIAMOND);
        }
        Repairable repairable = stack.get(DataComponents.REPAIRABLE);
        return repairable == null ? Optional.empty() : repairable.items().stream().findFirst().map(Holder::value);
    }

    /** Adds the cuts to what a stonecutter offers for an item anyway. */
    public static SelectableRecipe.SingleInputSet<StonecutterRecipe> addTo(SelectableRecipe.SingleInputSet<StonecutterRecipe> offered, ItemStack stack) {
        List<ItemStack> yields = yields(stack);
        if (yields.isEmpty()) {
            return offered;
        }
        List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> entries = new ArrayList<>(offered.entries());
        for (ItemStack yield : yields) {
            entries.add(entry(Ingredient.of(stack.getItem()), ItemStackTemplate.fromNonEmptyStack(yield)));
        }
        return new SelectableRecipe.SingleInputSet<>(entries);
    }

    private static SelectableRecipe.SingleInputEntry<StonecutterRecipe> entry(Ingredient ingredient, ItemStackTemplate result) {
        RecipeHolder<StonecutterRecipe> recipe = new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, Temper.id("salvage")), new Cut(ingredient, result));
        return new SelectableRecipe.SingleInputEntry<>(ingredient, new SelectableRecipe<>(new SlotDisplay.ItemStackSlotDisplay(result), Optional.of(recipe)));
    }
}
