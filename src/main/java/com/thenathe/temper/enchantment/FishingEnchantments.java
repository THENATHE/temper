package com.thenathe.temper.enchantment;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmokingRecipe;

/** Double Catch, Long Cast and Sear on fishing rods. */
public final class FishingEnchantments {
    private static final float SECOND_CATCH_CHANCE_PER_LEVEL = 0.1F;
    private static final double CAST_SPEED_PER_LEVEL = 0.15;
    private static final double LINE_BLOCKS_PER_LEVEL = 8;

    private FishingEnchantments() {
    }

    /** Adds what a second fish on the hook brings, if there is one. */
    public static <L extends List<ItemStack>> L withSecondCatch(L caught, ItemStack rod, RandomSource random, Supplier<L> another) {
        if (random.nextFloat() < CustomEnchantments.level(rod, CustomEnchantments.DOUBLE_CATCH) * SECOND_CATCH_CHANCE_PER_LEVEL) {
            caught.addAll(another.get());
        }
        return caught;
    }

    public static void castFurther(Projectile hook, ItemStack rod) {
        int level = CustomEnchantments.level(rod, CustomEnchantments.LONG_CAST);
        if (level > 0) {
            hook.setDeltaMovement(hook.getDeltaMovement().scale(1 + level * CAST_SPEED_PER_LEVEL));
        }
    }

    /** The square of how far the hook can be from the player, who may hold the rod in either hand. */
    public static double lineLengthSquared(double lengthSquared, Player owner) {
        int level = Math.max(CustomEnchantments.level(owner.getMainHandItem(), CustomEnchantments.LONG_CAST),
                CustomEnchantments.level(owner.getOffhandItem(), CustomEnchantments.LONG_CAST));
        return level == 0 ? lengthSquared : Mth.square(Math.sqrt(lengthSquared) + level * LINE_BLOCKS_PER_LEVEL);
    }

    /** What a smoker would make of one thing on the hook, with its experience. Only food goes in a smoker. */
    public static ItemStack sear(ItemStack caught, ItemStack rod, FishingHook hook) {
        if (CustomEnchantments.level(rod, CustomEnchantments.SEAR) == 0 || !caught.getComponentsPatch().isEmpty()
                || !(hook.level() instanceof ServerLevel level) || !(hook.getOwner() instanceof Player owner)) {
            return caught;
        }
        SingleRecipeInput input = new SingleRecipeInput(caught);
        SmokingRecipe recipe = level.recipeAccess().getRecipeFor(RecipeType.SMOKING, input, level).map(holder -> holder.value()).orElse(null);
        if (recipe == null) {
            return caught;
        }
        float experience = recipe.experience() * caught.getCount();
        int points = Mth.floor(experience) + (level.getRandom().nextFloat() < Mth.frac(experience) ? 1 : 0);
        if (points > 0) {
            ExperienceOrb.award(level, owner.position(), points);
        }
        ItemStack cooked = recipe.assemble(input);
        return cooked.copyWithCount(cooked.getCount() * caught.getCount());
    }
}
