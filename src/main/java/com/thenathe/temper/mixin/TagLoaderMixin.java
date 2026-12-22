package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.loot.EnchantmentTagRules;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TagLoader.class)
public abstract class TagLoaderMixin<T> {
    @Shadow
    @Final
    private String directory;

    @ModifyReturnValue(method = "build", at = @At("RETURN"))
    private Map<Identifier, List<T>> temper$rearrangeEnchantments(Map<Identifier, List<T>> tags) {
        return directory.equals(Registries.tagsDirPath(Registries.ENCHANTMENT)) ? EnchantmentTagRules.apply(tags) : tags;
    }
}
