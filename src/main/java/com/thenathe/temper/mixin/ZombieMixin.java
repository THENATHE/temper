package com.thenathe.temper.mixin;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Zombie.class)
public abstract class ZombieMixin {
    @Unique
    private static final int SHOVELS_PER_PICKAXE = 4;

    @Inject(method = "populateDefaultEquipmentSlots", at = @At("TAIL"))
    private void temper$sometimesPickaxe(RandomSource random, DifficultyInstance difficulty, CallbackInfo callback) {
        Zombie zombie = (Zombie) (Object) this;
        if (TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES) && zombie.getMainHandItem().is(Items.IRON_SHOVEL) && random.nextInt(SHOVELS_PER_PICKAXE) == 0) {
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
        }
    }
}
