package com.thenathe.temper.mixin;

import java.util.Set;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerAdvancements.class)
public interface PlayerAdvancementsAccessor {
    @Accessor("rootsToUpdate")
    Set<AdvancementNode> temper$rootsToUpdate();
}
