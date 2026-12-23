package com.thenathe.temper.enchantment;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** A tool whose blocks drop what a furnace would make of them, with the furnace's experience. */
public final class AutoSmelt {
    private AutoSmelt() {
    }

    /**
     * What a block drops when it is broken with {@code tool}. One that comes back as itself, such as stone, gives no
     * experience, or placing and breaking it would never stop giving some.
     */
    public static List<ItemStack> smelt(List<ItemStack> drops, BlockState broken, ServerLevel level, BlockPos pos, ItemInstance tool) {
        if (!(tool instanceof ItemStack stack) || CustomEnchantments.level(stack, CustomEnchantments.AUTO_SMELT) == 0) {
            return drops;
        }
        List<ItemStack> result = new ArrayList<>();
        float experience = 0;
        for (ItemStack drop : drops) {
            Optional<SmeltingRecipe> recipe = recipeFor(drop, level);
            if (recipe.isPresent()) {
                ItemStack smelted = recipe.get().assemble(new SingleRecipeInput(drop));
                addSmelted(result, smelted, drop.getCount());
                if (!smelted.is(broken.getBlock().asItem())) {
                    experience += recipe.get().experience() * drop.getCount();
                }
            } else {
                result.add(drop);
            }
        }
        giveExperience(level, pos, experience);
        return result;
    }

    /** A drop that holds data of its own, such as a container's contents, would lose it in the fire and stays as it is. */
    private static Optional<SmeltingRecipe> recipeFor(ItemStack drop, ServerLevel level) {
        if (drop.isEmpty() || !drop.getComponentsPatch().isEmpty()) {
            return Optional.empty();
        }
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(drop), level).map(RecipeHolder::value);
    }

    private static void addSmelted(List<ItemStack> result, ItemStack smelted, int times) {
        int left = smelted.getCount() * times;
        while (left > 0) {
            ItemStack stack = smelted.copyWithCount(Math.min(left, smelted.getMaxStackSize()));
            left -= stack.getCount();
            result.add(stack);
        }
    }

    /** Fractions become a whole point with matching odds, as in a furnace. */
    private static void giveExperience(ServerLevel level, BlockPos pos, float experience) {
        int points = Mth.floor(experience) + (level.getRandom().nextFloat() < Mth.frac(experience) ? 1 : 0);
        if (points > 0 && level.getGameRules().get(GameRules.BLOCK_DROPS)) {
            ExperienceOrb.award(level, Vec3.atCenterOf(pos), points);
        }
    }
}
