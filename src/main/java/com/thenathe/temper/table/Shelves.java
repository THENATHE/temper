package com.thenathe.temper.table;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Which blocks around an enchanting table count, and for how many books. */
public final class Shelves {
    private static final int BOOKS_PER_SHELF = 3;
    private static final int BOOKS_PER_LECTERN = 3;

    /** Three blocks out in every direction and two up and down, but not the table's own space and the block above it. */
    private static final List<BlockPos> WIDE_AREA = BlockPos.betweenClosedStream(-3, -2, -3, 3, 2, 3)
            .filter(pos -> !isTableSpace(pos))
            .map(BlockPos::immutable)
            .toList();

    private Shelves() {
    }

    private static boolean isTableSpace(BlockPos offset) {
        boolean besideTable = Math.abs(offset.getX()) <= 1 && Math.abs(offset.getZ()) <= 1;
        return besideTable && (offset.getY() == 0 || offset.getY() == 1);
    }

    public static List<BlockPos> offsets(List<BlockPos> vanilla) {
        return TemperConfig.get(Settings.DISTANT_SHELVES_COUNT) ? WIDE_AREA : vanilla;
    }

    /** Whether the block counts as one bookshelf for the vanilla table and gives off glyphs, under the wider rules. */
    public static boolean givesPower(Level level, BlockPos pos) {
        return books(level.getBlockState(pos)) > 0;
    }

    private static int books(BlockState state) {
        if (!state.is(TemperTags.TABLE_BOOKS) && !state.is(BlockTags.ENCHANTMENT_POWER_PROVIDER)) {
            return 0;
        }
        if (state.getBlock() instanceof ChiseledBookShelfBlock) {
            return booksInside(state);
        }
        if (state.getBlock() instanceof LecternBlock) {
            return BOOKS_PER_LECTERN + (state.getValue(LecternBlock.HAS_BOOK) ? 1 : 0);
        }
        return BOOKS_PER_SHELF;
    }

    private static int booksInside(BlockState chiseledShelf) {
        int books = 0;
        for (BooleanProperty slotOccupied : ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES) {
            if (chiseledShelf.getValue(slotOccupied)) {
                books++;
            }
        }
        return books;
    }

    public static TableSurroundings survey(Level level, BlockPos table) {
        boolean wide = TemperConfig.get(Settings.DISTANT_SHELVES_COUNT);
        int books = 0;
        boolean canMove = false;
        Set<ResourceKey<Enchantment>> shelved = new HashSet<>();
        for (BlockPos offset : offsets(EnchantingTableBlock.BOOKSHELF_OFFSETS)) {
            BlockPos pos = table.offset(offset);
            BlockState state = level.getBlockState(pos);
            if (wide) {
                books += books(state);
            } else if (EnchantingTableBlock.isValidBookShelf(level, table, offset)) {
                books += BOOKS_PER_SHELF;
            }
            canMove |= state.is(TemperTags.MOVES_ENCHANTMENTS);
            if (level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf) {
                shelf.getItems().forEach(book -> addEnchantments(book, shelved));
            }
        }
        return new TableSurroundings(books, shelved, canMove);
    }

    private static void addEnchantments(ItemStack book, Set<ResourceKey<Enchantment>> shelved) {
        for (Holder<Enchantment> enchantment : EnchantmentHelper.getEnchantmentsForCrafting(book).keySet()) {
            enchantment.unwrapKey().ifPresent(shelved::add);
        }
    }
}
