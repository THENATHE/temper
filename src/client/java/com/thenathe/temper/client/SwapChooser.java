package com.thenathe.temper.client;

import com.google.gson.annotations.SerializedName;

/** What the swap key opens. Scrolling turns the wheel into the strip either way. */
enum SwapChooser {
    @SerializedName("wheel")
    WHEEL,
    @SerializedName("strip")
    STRIP
}
