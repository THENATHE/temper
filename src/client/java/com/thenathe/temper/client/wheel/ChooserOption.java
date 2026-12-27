package com.thenathe.temper.client.wheel;

import net.minecraft.network.chat.Component;

/**
 * One thing to choose.
 *
 * @param effect what choosing it does, or why it can't be chosen
 */
public record ChooserOption(Component name, Mark mark, Component effect, boolean canChoose) {
    public enum Mark { ON, OFF, RESTING }
}
