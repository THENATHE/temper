package com.thenathe.temper.pinnacle;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.Temper;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.level.Level;

/** The smithing recipe behind pinnacle upgrades. It only matches items that are ready for one. */
public final class PinnacleRecipe extends SimpleSmithingRecipe {
    private static final MapCodec<PinnacleRecipe> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
            Ingredient.CODEC.fieldOf("template").forGetter(recipe -> recipe.template),
            Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
            Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition)
    ).apply(fields, PinnacleRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, PinnacleRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.template,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.base,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.addition,
            PinnacleRecipe::new);

    public static final RecipeSerializer<PinnacleRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            Temper.id("pinnacle_upgrade"), new RecipeSerializer<>(CODEC, STREAM_CODEC));

    private final Ingredient template;
    private final Ingredient base;
    private final Ingredient addition;

    private PinnacleRecipe(Recipe.CommonInfo commonInfo, Ingredient template, Ingredient base, Ingredient addition) {
        super(commonInfo);
        this.template = template;
        this.base = base;
        this.addition = addition;
    }

    public static void register() {
        // Loading the class registers the serializer.
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return super.matches(input, level) && Pinnacle.isReady(input.base(), level.registryAccess());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        return Pinnacle.preview(input.base());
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
    public RecipeSerializer<PinnacleRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(List.of(template, base, addition));
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SmithingRecipeDisplay(template.display(), base.display(), addition.display(), base.display(),
                new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)));
    }
}
