package com.thenathe.temper.station;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;

/** Slots that also know Temper's uses of a workplace and leave everything else to the slots they stand in for. */
public final class StationSlots {
    private StationSlots() {
    }

    /** Takes what the original takes, and whatever {@code accepted} says. */
    public static Slot input(Slot original, Predicate<ItemStack> accepted) {
        return new Input(original, accepted);
    }

    public static Slot grindstoneInput(Slot original) {
        return input(original, GrindstoneJob::usesUp);
    }

    public static Slot grindstoneResult(Slot original, Container inputs, ContainerLevelAccess access) {
        return new GrindstoneResult(original, inputs, access);
    }

    private static class Input extends Slot {
        private final Slot original;
        private final Predicate<ItemStack> accepted;

        Input(Slot original, Predicate<ItemStack> accepted) {
            super(original.container, original.getContainerSlot(), original.x, original.y, original.getSection());
            this.original = original;
            this.accepted = accepted;
            index = original.index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return accepted.test(stack) || original.mayPlace(stack);
        }
    }

    private static class GrindstoneResult extends Slot {
        private final Slot original;
        private final Container inputs;
        private final ContainerLevelAccess access;

        GrindstoneResult(Slot original, Container inputs, ContainerLevelAccess access) {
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

        /** Goes by what lies in the slots, so a result that was shown before a setting was turned off is still paid for. */
        @Override
        public void onTake(Player player, ItemStack carried) {
            Optional<GrindstoneJob> job = GrindstoneJob.find(inputs.getItem(0), inputs.getItem(1), player.registryAccess());
            if (job.isEmpty()) {
                original.onTake(player, carried);
                return;
            }
            job.get().payFor(inputs, player);
            access.execute((level, pos) -> level.levelEvent(LevelEvent.SOUND_GRINDSTONE_USED, pos, 0));
        }
    }
}
