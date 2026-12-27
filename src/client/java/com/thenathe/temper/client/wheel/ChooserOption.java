package com.thenathe.temper.client.wheel;

import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;

/**
 * One thing to choose.
 *
 * @param effect what choosing it does, or why it can't be chosen
 * @param description what the thing itself does
 * @param rivals the places in the list of those that can't be on together with it
 */
public record ChooserOption(Component name, Mark mark, Component effect, List<Component> description, boolean canChoose, Set<Integer> rivals) {
    public enum Mark { ON, OFF, RESTING }
}
