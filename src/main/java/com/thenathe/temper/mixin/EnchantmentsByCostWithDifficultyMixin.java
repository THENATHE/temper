package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.providers.EnchantmentsByCostWithDifficulty;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** While enchantments have places, creatures' gear can be enchanted a little better on hard ground. */
@Mixin(EnchantmentsByCostWithDifficulty.class)
public abstract class EnchantmentsByCostWithDifficultyMixin {
    @Unique
    private static final int WIDER_SPAN = 25;

    @Shadow
    @Final
    private HolderSet<Enchantment> enchantments;

    @ModifyExpressionValue(method = "enchant", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/item/enchantment/providers/EnchantmentsByCostWithDifficulty;maxCostSpan:I"))
    private int temper$widenSpan(int span) {
        boolean forMobs = enchantments.unwrapKey().filter(EnchantmentTags.ON_MOB_SPAWN_EQUIPMENT::equals).isPresent();
        return forMobs && TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES) ? Math.max(span, WIDER_SPAN) : span;
    }
}
