package com.thenathe.temper.gilded;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.Temper;
import com.thenathe.temper.leveling.ItemProgress;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.level.Level;

/**
 * Turns a piece of gold gear into another item and keeps everything on it, as the game does from diamond to netherite.
 * Netherite needs many times the points gold does, so the progress is fitted to it.
 */
public final class GildedRecipe extends SimpleSmithingRecipe {
    private static final MapCodec<GildedRecipe> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
            Ingredient.CODEC.fieldOf("template").forGetter(recipe -> recipe.template),
            Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
            Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(fields, GildedRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, GildedRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.template,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.base,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.addition,
            ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
            GildedRecipe::new);

    private static final RecipeSerializer<GildedRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            Temper.id("gilded_upgrade"), new RecipeSerializer<>(CODEC, STREAM_CODEC));

    private final Ingredient template;
    private final Ingredient base;
    private final Ingredient addition;
    private final ItemStackTemplate result;

    private GildedRecipe(Recipe.CommonInfo commonInfo, Ingredient template, Ingredient base, Ingredient addition, ItemStackTemplate result) {
        super(commonInfo);
        this.template = template;
        this.base = base;
        this.addition = addition;
        this.result = result;
    }

    static void register() {
        // Loading the class registers the serializer.
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return GildedUpgrade.isOn() && super.matches(input, level);
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        ItemStack upgraded = TransmuteRecipe.createWithOriginalComponents(result, input.base());
        ItemProgress.refit(input.base(), upgraded);
        return upgraded;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.of(template);
    }

    @Override
    public Ingredient baseIngredient() {
        return base;
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.of(addition);
    }

    @Override
    public RecipeSerializer<GildedRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(List.of(template, base, addition));
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SmithingRecipeDisplay(template.display(), base.display(), addition.display(), new SlotDisplay.ItemStackSlotDisplay(result),
                new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)));
    }
}
