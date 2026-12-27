package com.thenathe.temper.client.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.thenathe.temper.client.wheel.ChooserOption.Mark;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class MenuSectionsTest {
    private static ChooserOption option(Mark mark, boolean canChoose, Integer... rivals) {
        return new ChooserOption(Component.empty(), mark, Component.empty(), List.of(), canChoose, Set.of(rivals));
    }

    @Test
    void whatIsAlwaysOnIsOnlyThereToBeSwapped() {
        // Sharpness, Smite, Fire Aspect, Frost, Knockback, Mending
        List<ChooserOption> sword = List.of(option(Mark.ON, false, 1), option(Mark.RESTING, true, 0), option(Mark.ON, true, 3),
                option(Mark.RESTING, true, 2), option(Mark.ON, true), option(Mark.ON, false));
        assertEquals(new MenuSections(List.of(0, 1, 2, 3), List.of(2, 4)), MenuSections.of(sword));
    }

    @Test
    void whatIsOffCanAlwaysGoOnAgain() {
        assertEquals(new MenuSections(List.of(), List.of(0, 1)), MenuSections.of(List.of(option(Mark.OFF, true), option(Mark.ON, true))));
        // Its rival can take its place, too.
        assertEquals(new MenuSections(List.of(0, 1), List.of(0)), MenuSections.of(List.of(option(Mark.OFF, true, 1), option(Mark.RESTING, true, 0))));
    }

    @Test
    void whatCannotBeSwappedIsLeftOut() {
        // With swapping off, and two curses that exclude each other.
        assertEquals(new MenuSections(List.of(), List.of(0)), MenuSections.of(List.of(option(Mark.ON, true, 1), option(Mark.RESTING, false, 0),
                option(Mark.ON, false, 3), option(Mark.ON, false, 2))));
    }
}
