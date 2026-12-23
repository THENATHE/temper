package com.thenathe.temper.loot;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Puts an enchanted book in a few bookshelves of a structure while the world generates. It goes by the blocks that
 * are there once the structure is placed, so it doesn't matter which mod or data pack built it.
 *
 * <p>A plain bookshelf can't hold a book, so it becomes a chiseled one with the three books it was made of, one of
 * them enchanted. Chiseled bookshelves that a structure already has keep what its author put in them.
 */
public final class StructureShelves {
    private static final int BOOKS_PER_SHELF = 3;
    /** Sets these rolls apart from those of the game's own features in the same chunk. */
    private static final int RANDOM_INDEX = 7919;

    private StructureShelves() {
    }

    /** Called when a structure has placed everything it has in one new chunk. */
    public static void afterPlacing(StructureStart start, WorldGenLevel level, ChunkPos chunkPos) {
        if (!TemperConfig.get(Settings.STRUCTURE_SHELF_BOOKS) || !hasBooks(level, start.getStructure())) {
            return;
        }
        // The game's random is left alone, so that the rest of the world generates as it would without Temper.
        WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0));
        long seed = random.setDecorationSeed(level.getSeed(), chunkPos.getMinBlockX(), chunkPos.getMinBlockZ());
        random.setFeatureSeed(seed, RANDOM_INDEX, 0);
        List<BoundingBox> area = start.getPieces().stream().map(StructurePiece::getBoundingBox).toList();
        fill(level, level.getChunk(chunkPos.x(), chunkPos.z()), area, TemperConfig.get(Settings.STRUCTURE_SHELF_BOOKS_PERCENT), random);
    }

    /** The game's own structures have to be listed. Those of other mods count unless they are ruled out. */
    public static boolean hasBooks(WorldGenLevel level, Structure structure) {
        Holder<Structure> holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(structure);
        if (holder.is(TemperTags.NO_SHELF_BOOKS)) {
            return false;
        }
        boolean fromAnotherMod = holder.unwrapKey()
                .filter(key -> !key.identifier().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)).isPresent();
        return fromAnotherMod || holder.is(TemperTags.SHELF_BOOKS);
    }

    /**
     * Gives shelves in one chunk an enchanted book.
     *
     * @param area the boxes the structure's pieces take up
     * @param percent the chance for each shelf that can be reached from a side
     */
    public static void fill(WorldGenLevel level, ChunkAccess chunk, List<BoundingBox> area, double percent, RandomSource random) {
        for (BlockPos shelf : findShelves(chunk, area)) {
            List<Direction> sides = openSides(chunk, area, shelf);
            if (!sides.isEmpty() && random.nextDouble() * 100 < percent) {
                EnchantmentBooks.random(level.registryAccess(), random, enchantment -> true)
                        .ifPresent(book -> replace(level, shelf, Util.getRandom(sides, random), book, random));
            }
        }
    }

    private static List<BlockPos> findShelves(ChunkAccess chunk, List<BoundingBox> area) {
        List<BlockPos> shelves = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int index = 0; index < sections.length; index++) {
            if (!sections[index].maybeHas(StructureShelves::isPlainShelf)) {
                continue;
            }
            BlockPos corner = SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(index)).origin();
            for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(15, 15, 15))) {
                if (isPlainShelf(chunk.getBlockState(pos)) && isIn(area, pos)) {
                    shelves.add(pos.immutable());
                }
            }
        }
        return shelves;
    }

    private static boolean isPlainShelf(BlockState state) {
        return state.is(TemperTags.SHELVES_FOR_BOOKS) && !state.hasBlockEntity();
    }

    private static boolean isIn(List<BoundingBox> area, BlockPos pos) {
        return area.stream().anyMatch(box -> box.isInside(pos));
    }

    /** Sides a player could take the book from. The next chunk may not have its part of the structure yet, so it doesn't count. */
    private static List<Direction> openSides(ChunkAccess chunk, List<BoundingBox> area, BlockPos shelf) {
        return Direction.Plane.HORIZONTAL.stream().filter(side -> {
            BlockPos beside = shelf.relative(side);
            return chunk.getPos().equals(ChunkPos.containing(beside)) && isIn(area, beside) && chunk.getBlockState(beside).isAir();
        }).toList();
    }

    private static void replace(WorldGenLevel level, BlockPos pos, Direction side, ItemStack enchantedBook, RandomSource random) {
        List<Integer> slots = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        for (int i = slots.size() - 1; i > 0; i--) {
            Collections.swap(slots, i, random.nextInt(i + 1));
        }
        List<Integer> filled = slots.subList(0, BOOKS_PER_SHELF);
        BlockState state = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(ChiseledBookShelfBlock.FACING, side);
        for (int slot : filled) {
            state = state.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot), true);
        }
        if (level.setBlock(pos, state, Block.UPDATE_CLIENTS) && level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf) {
            // Not setItem, which updates the block in the world and needs one that is already running.
            filled.forEach(slot -> shelf.getItems().set(slot, new ItemStack(Items.BOOK)));
            shelf.getItems().set(filled.getFirst(), enchantedBook);
            shelf.setChanged();
        }
    }
}
