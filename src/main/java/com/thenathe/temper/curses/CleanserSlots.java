package com.thenathe.temper.curses;

import java.util.Optional;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;

/** Grindstone slots that know the curse cleanser and leave everything else to the slots they stand in for. */
public final class CleanserSlots {
    private CleanserSlots() {
    }

    public static Slot input(Slot original) {
        return new Input(original);
    }

    public static Slot result(Slot original, Container inputs, ContainerLevelAccess access) {
        return new Result(original, inputs, access);
    }

    private static class Input extends Slot {
        private final Slot original;

        Input(Slot original) {
            super(original.container, original.getContainerSlot(), original.x, original.y, original.getSection());
            this.original = original;
            index = original.index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return CurseCleanser.isOn() && CurseCleanser.isShard(stack) || original.mayPlace(stack);
        }
    }

    private static class Result extends Slot {
        private final Slot original;
        private final Container inputs;
        private final ContainerLevelAccess access;

        Result(Slot original, Container inputs, ContainerLevelAccess access) {
            super(original.container, original.getContainerSlot(), original.x, original.y, original.getSection());
            this.original = original;
            this.inputs = inputs;
            this.access = access;
            index = original.index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return original.mayPlace(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return original.mayPickup(player);
        }

        /** Goes by what lies in the slots, so a result that was shown before the setting was turned off is still paid for. */
        @Override
        public void onTake(Player player, ItemStack carried) {
            Optional<CurseCleanser.Match> match = CurseCleanser.find(inputs.getItem(0), inputs.getItem(1), player.registryAccess());
            if (match.isEmpty()) {
                original.onTake(player, carried);
                return;
            }
            CurseCleanser.payFor(match.get(), inputs, player);
            access.execute((level, pos) -> level.levelEvent(LevelEvent.SOUND_GRINDSTONE_USED, pos, 0));
        }
    }
}
