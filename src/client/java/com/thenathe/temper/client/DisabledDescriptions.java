package com.thenathe.temper.client;

import com.google.gson.annotations.SerializedName;

/** Whether tooltips explain enchantments that are switched off or at rest, while they explain the others. */
enum DisabledDescriptions {
    @SerializedName("all")
    ALL,
    @SerializedName("hide")
    HIDE;

    /**
     * @param showing whether descriptions show at all, because of the key or the player's settings
     * @param working false for an enchantment that is switched off or at rest
     */
    boolean explains(boolean showing, boolean working) {
        return showing && (working || this == ALL);
    }
}
