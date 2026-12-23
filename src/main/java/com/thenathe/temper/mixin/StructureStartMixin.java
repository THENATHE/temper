package com.thenathe.temper.mixin;

import com.thenathe.temper.loot.StructureShelves;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureStart.class)
public abstract class StructureStartMixin {
    /** {@code /place structure} builds in a world where players' own shelves may stand, so only new chunks count. */
    @Inject(method = "placeInChunk", at = @At("TAIL"))
    private void temper$putBooksInShelves(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox chunkBox, ChunkPos chunkPos, CallbackInfo info) {
        if (level instanceof WorldGenRegion) {
            StructureShelves.afterPlacing((StructureStart) (Object) this, level, chunkPos);
        }
    }
}
