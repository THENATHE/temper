package com.thenathe.temper.mixin;

import java.util.List;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Enchantment.Builder.class)
public interface EnchantmentBuilderAccessor {
    @Accessor("definition")
    Enchantment.EnchantmentDefinition temper$definition();

    @Mutable
    @Accessor("definition")
    void temper$setDefinition(Enchantment.EnchantmentDefinition definition);

    @Accessor("exclusiveSet")
    HolderSet<Enchantment> temper$exclusiveSet();

    /** The list of effects of one kind, which can be added to and emptied. */
    @Invoker("getEffectsList")
    <E> List<E> temper$effects(DataComponentType<List<E>> type);
}
