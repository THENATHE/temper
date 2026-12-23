package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.advancement.HiddenAdvancements;
import java.util.function.Predicate;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
    @WrapOperation(method = "updateTreeVisibility", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator;evaluateVisibility(Lnet/minecraft/advancements/AdvancementNode;Ljava/util/function/Predicate;Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator$Output;)V"))
    private void temper$hideUnreachable(AdvancementNode root, Predicate<AdvancementNode> isDone, AdvancementVisibilityEvaluator.Output output,
            Operation<Void> original) {
        AdvancementVisibilityEvaluator.Output reachable = (node, visible) ->
                output.accept(node, visible && !HiddenAdvancements.isHidden(node, isDone));
        original.call(root, isDone, reachable);
    }
}
