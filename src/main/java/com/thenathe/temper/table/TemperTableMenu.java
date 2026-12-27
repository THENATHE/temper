package com.thenathe.temper.table;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.advancement.Milestones;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.compat.TaxFreeLevels;
import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.loot.LootEnchantments;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/** The enchanting table where the player picks the enchantment, or moves one onto a book. */
public final class TemperTableMenu extends AbstractContainerMenu {
    public static final MenuType<TemperTableMenu> TYPE = Registry.register(BuiltInRegistries.MENU, Temper.id("enchanting_table"),
            new ExtendedMenuType<>(TemperTableMenu::new, TableSurroundings.STREAM_CODEC));

    public static final int ITEM_SLOT = 0;
    public static final int INGREDIENT_SLOT = 1;
    public static final int BARGAIN_BUTTON = 0;
    private static final int INVENTORY_START = 2;
    private static final int INVENTORY_END = 38;
    /** Where the slots lie in the screen. */
    public static final int ITEM_X = 17;
    public static final int INGREDIENT_X = 39;
    public static final int INPUT_Y = 60;
    public static final int INVENTORY_X = 24;
    public static final int INVENTORY_Y = 103;

    private static final Identifier LAPIS_ICON = Identifier.withDefaultNamespace("container/slot/lapis_lazuli");

    private final Container table = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final ContainerLevelAccess access;
    private final Player player;
    private final TableSurroundings surroundings;
    /** Not 0 while the player wants what they buy next cheaper and cursed. */
    private final DataSlot bargain = DataSlot.standalone();

    private TemperTableMenu(int containerId, Inventory inventory, TableSurroundings surroundings) {
        this(containerId, inventory, surroundings, ContainerLevelAccess.NULL);
    }

    public TemperTableMenu(int containerId, Inventory inventory, TableSurroundings surroundings, ContainerLevelAccess access) {
        super(TYPE, containerId);
        this.access = access;
        this.player = inventory.player;
        this.surroundings = surroundings;
        addSlot(new Slot(table, ITEM_SLOT, ITEM_X, INPUT_Y, Slot.Section.INPUT) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            /** Nobody should curse an item because they wanted that for the one before it. */
            @Override
            public void setByPlayer(ItemStack stack, ItemStack previous) {
                endBargain();
                super.setByPlayer(stack, previous);
            }
        });
        addSlot(new Slot(table, INGREDIENT_SLOT, INGREDIENT_X, INPUT_Y, Slot.Section.SECOND_INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isIngredient(stack);
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return TableChoices.isBook(stack) ? 1 : super.getMaxStackSize(stack);
            }

            @Override
            public @Nullable Identifier getNoItemIcon() {
                return LAPIS_ICON;
            }
        });
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        addDataSlot(bargain);
    }

    public static void register() {
        // Loading the class registers the menu type.
    }

    public static ExtendedMenuProvider<TableSurroundings> provider(BlockPos pos, Component title) {
        return new ExtendedMenuProvider<>() {
            private @Nullable TableSurroundings surveyed;

            @Override
            public TableSurroundings getScreenOpeningData(ServerPlayer player) {
                return survey(player);
            }

            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                TableSurroundings surroundings = survey(player);
                if (player instanceof ServerPlayer serverPlayer) {
                    TemperTriggers.TABLE_BOOKS.trigger(serverPlayer, surroundings.books());
                    TemperTriggers.TABLE_UNLOCKS.trigger(serverPlayer, surroundings.shelved().size());
                }
                return new TemperTableMenu(containerId, inventory, surroundings, ContainerLevelAccess.create(player.level(), pos));
            }

            /** The menu and the client must work from the same survey, whichever of them asks first. */
            private TableSurroundings survey(Player player) {
                if (surveyed == null) {
                    surveyed = Shelves.survey(player.level(), pos);
                }
                return surveyed;
            }
        };
    }

    public TableSurroundings surroundings() {
        return surroundings;
    }

    public boolean canMove() {
        return TableChoices.canMove(surroundings, player);
    }

    public boolean isMoving() {
        return TableChoices.isMoving(table.getItem(INGREDIENT_SLOT), surroundings, player);
    }

    /** Whether the second slot holds another item that an enchantment can move onto. */
    public boolean isTransferring() {
        return EnchantmentTransfer.isTransferring(table.getItem(ITEM_SLOT), table.getItem(INGREDIENT_SLOT), surroundings, player);
    }

    public List<TableChoice> choices() {
        return TableChoices.list(player, table.getItem(ITEM_SLOT), table.getItem(INGREDIENT_SLOT), surroundings, isBargaining());
    }

    /** The curses one of which would come with a bargain; empty if the table makes none for this item. */
    public List<Holder<Enchantment>> possibleCurses() {
        return TableChoices.isBook(table.getItem(INGREDIENT_SLOT)) || isTransferring() ? List.of() : CurseBargain.possible(table.getItem(ITEM_SLOT), player.registryAccess());
    }

    public boolean isBargaining() {
        return bargain.get() != 0 && !possibleCurses().isEmpty();
    }

    private void endBargain() {
        bargain.set(0);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != BARGAIN_BUTTON || possibleCurses().isEmpty()) {
            return false;
        }
        bargain.set(isBargaining() ? 0 : 1);
        return true;
    }

    private boolean isIngredient(ItemStack stack) {
        return stack.is(TemperTags.TABLE_PAYMENT) || TableChoices.isBook(stack) && canMove() && hasSomethingToMove()
                || BookFeeding.isFood(table.getItem(ITEM_SLOT), stack)
                || EnchantmentTransfer.canReceive(stack) && canMove() && EnchantmentTransfer.canGive(table.getItem(ITEM_SLOT));
    }

    private boolean hasSomethingToMove() {
        ItemStack item = table.getItem(ITEM_SLOT);
        return item.isEmpty() || !EnchantmentHelper.getEnchantmentsForCrafting(item).isEmpty();
    }

    public void choose(ServerPlayer player, Holder<Enchantment> enchantment) {
        choose(player, enchantment, false);
    }

    /**
     * Does what the player asked for, if the screen could have offered it; anything else is ignored.
     *
     * @param cursed what the player was told, so that a click which crosses with a change never curses by surprise
     */
    public void choose(ServerPlayer player, Holder<Enchantment> enchantment, boolean cursed) {
        Optional<TableChoice> choice = TableChoices.find(choices(), enchantment).filter(TableChoice::isReady);
        if (!stillValid(player) || choice.isEmpty() || cursed != isBargaining()) {
            Temper.LOGGER.debug("{} asked an enchanting table for something it doesn't offer", player.getPlainTextName());
            return;
        }
        if (choice.get().status() == TableChoice.Status.FEEDS) {
            feed(player, enchantment);
        } else if (isMoving()) {
            move(player, enchantment);
        } else if (isTransferring()) {
            transfer(player, choice.get());
        } else {
            enchant(player, choice.get());
        }
        table.setChanged();
        broadcastChanges();
    }

    private void enchant(ServerPlayer player, TableChoice choice) {
        Holder<Enchantment> enchantment = choice.enchantment();
        ItemStack item = asEnchantable(table.getItem(ITEM_SLOT));
        ItemStack payment = table.getItem(INGREDIENT_SLOT);
        int levels = player.hasInfiniteMaterials() ? 0 : choice.levels();
        boolean cursed = isBargaining();
        boolean wasReady = Milestones.isReady(player, item);

        TaxFreeLevels.forgetLevelRequirement();
        // The vanilla way of paying a table, which other mods build on.
        player.onEnchantmentPerformed(item, levels);
        payment.consume(1, player);
        if (choice.conflicts().isEmpty()) {
            item.enchant(enchantment, 1);
        } else {
            int level = LootEnchantments.levelWhenApplied(item, enchantment, 1);
            enchantment.unwrapKey().ifPresent(key -> EnchantmentSwaps.rest(item, key, level));
        }
        if (cursed) {
            CurseBargain.seal(item, player.registryAccess(), player.getRandom());
            endBargain();
            TemperTriggers.BARGAINED.trigger(player, 1);
        }
        table.setItem(ITEM_SLOT, item);

        player.awardStat(Stats.ENCHANT_ITEM);
        CriteriaTriggers.ENCHANTED_ITEM.trigger(player, item, levels);
        boolean ominous = cursed || enchantment.is(EnchantmentTags.CURSE);
        playSound(SoundEvents.ENCHANTMENT_TABLE_USE, (ominous ? 0.5F : 0.9F) + player.getRandom().nextFloat() * 0.1F);
        Milestones.becameReady(player, item, wasReady);
    }

    private void move(ServerPlayer player, Holder<Enchantment> enchantment) {
        ItemStack item = table.getItem(ITEM_SLOT);
        ItemStack book = asEnchantable(table.getItem(INGREDIENT_SLOT));
        EnchantmentHelper.updateEnchantments(item, enchantments -> enchantments.set(enchantment, 0));
        EnchantmentSwaps.wake(item, player.registryAccess());
        if (item.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(item).isEmpty()) {
            item = item.transmuteCopy(Items.BOOK);
        }
        book.enchant(enchantment, 1);
        table.setItem(ITEM_SLOT, item);
        table.setItem(INGREDIENT_SLOT, book);

        TemperTriggers.MOVED_ENCHANTMENT.trigger(player, 1);
        playSound(SoundEvents.GRINDSTONE_USE, 1.0F);
    }

    private void transfer(ServerPlayer player, TableChoice choice) {
        ItemStack from = table.getItem(ITEM_SLOT);
        ItemStack to = table.getItem(INGREDIENT_SLOT);
        boolean wasReady = Milestones.isReady(player, to);
        TaxFreeLevels.forgetLevelRequirement();
        player.onEnchantmentPerformed(to, player.hasInfiniteMaterials() ? 0 : choice.levels());
        EnchantmentTransfer.move(from, to, choice.enchantment(), !choice.conflicts().isEmpty(), player.registryAccess());
        table.setItem(ITEM_SLOT, from);
        table.setItem(INGREDIENT_SLOT, to);
        TemperTriggers.MOVED_ENCHANTMENT.trigger(player, 1);
        playSound(SoundEvents.GRINDSTONE_USE, 1.0F);
        Milestones.becameReady(player, to, wasReady);
    }

    private void feed(ServerPlayer player, Holder<Enchantment> enchantment) {
        ItemStack item = table.getItem(ITEM_SLOT);
        table.setItem(INGREDIENT_SLOT, BookFeeding.feed(player, item, table.getItem(INGREDIENT_SLOT), enchantment));
        table.setItem(ITEM_SLOT, item);
        TemperTriggers.FED_BOOK.trigger(player, 1);
        playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F + player.getRandom().nextFloat() * 0.1F);
    }

    private static ItemStack asEnchantable(ItemStack stack) {
        return stack.is(Items.BOOK) ? stack.transmuteCopy(Items.ENCHANTED_BOOK) : stack;
    }

    private void playSound(SoundEvent sound, float pitch) {
        access.execute((level, pos) -> level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, pitch));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, Blocks.ENCHANTING_TABLE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, table));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!quickMove(stack, slotIndex)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    private boolean quickMove(ItemStack stack, int slotIndex) {
        if (slotIndex < INVENTORY_START) {
            return moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true);
        }
        boolean waitingToBeMoved = !table.getItem(ITEM_SLOT).isEmpty();
        if (stack.is(TemperTags.TABLE_PAYMENT) || waitingToBeMoved && isIngredient(stack)) {
            return moveItemStackTo(stack, INGREDIENT_SLOT, INGREDIENT_SLOT + 1, false);
        }
        return moveItemStackTo(stack, ITEM_SLOT, ITEM_SLOT + 1, false);
    }
}
