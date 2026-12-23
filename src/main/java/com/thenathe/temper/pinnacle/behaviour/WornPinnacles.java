package com.thenathe.temper.pinnacle.behaviour;

/** The behaviours of worn items that have something to register when the game starts. */
public final class WornPinnacles {
    private WornPinnacles() {
    }

    public static void register() {
        LavaCrustBlock.register();
        FireProtectionPinnacle.register();
        RespirationPinnacle.register();
    }
}
