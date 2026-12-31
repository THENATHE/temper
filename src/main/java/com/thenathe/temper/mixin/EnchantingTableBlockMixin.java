package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.table.Shelves;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Opens Temper's table, and lets shelves stand in more places. */
@Mixin(EnchantingTableBlock.class)
public abstract class EnchantingTableBlockMixin {
    private static final String BOOKSHELF_OFFSETS = "Lnet/minecraft/world/level/block/EnchantingTableBlock;BOOKSHELF_OFFSETS:Ljava/util/List;";

    @ModifyReturnValue(method = "getMenuProvider", at = @At("RETURN"))
    private @Nullable MenuProvider temper$openTable(@Nullable MenuProvider vanilla, BlockState state, Level level, BlockPos pos) {
        return vanilla != null && TemperConfig.get(Settings.PICK_AT_TABLE) ? TemperTableMenu.provider(pos, vanilla.getDisplayName()) : vanilla;
    }

    @ModifyExpressionValue(method = "animateTick", at = @At(value = "FIELD", target = BOOKSHELF_OFFSETS))
    private List<BlockPos> temper$widerGlyphs(List<BlockPos> vanilla) {
        return Shelves.offsets(vanilla);
    }

    @Inject(method = "isValidBookShelf", at = @At("HEAD"), cancellable = true)
    private static void temper$countWiderShelves(Level level, BlockPos pos, BlockPos offset, CallbackInfoReturnable<Boolean> callback) {
        if (TemperConfig.get(Settings.DISTANT_SHELVES_COUNT)) {
            callback.setReturnValue(Shelves.givesPower(level, pos.offset(offset)));
        }
    }
}
