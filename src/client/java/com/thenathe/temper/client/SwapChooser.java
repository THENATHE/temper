package com.thenathe.temper.client;

import com.google.gson.annotations.SerializedName;

/** What the swap key opens. */
enum SwapChooser {
    @SerializedName("wheel")
    WHEEL,
    /** 0.5.0 had a strip in its place. */
    @SerializedName(value = "menu", alternate = "strip")
    MENU
}
