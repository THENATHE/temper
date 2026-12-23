package com.thenathe.temper.pinnacle.behaviour;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** Finds out what a creature leaves behind, items and experience alike, by watching what is added to the world meanwhile. */
public final class KillDrops {
    private static @Nullable List<Entity> watched;

    private KillDrops() {
    }

    /** Everything that {@code dropping} adds to the world. */
    public static List<Entity> collect(Runnable dropping) {
        List<Entity> outer = watched;
        List<Entity> own = new ArrayList<>();
        watched = own;
        try {
            dropping.run();
        } finally {
            watched = outer;
        }
        if (outer != null) {
            outer.addAll(own);
        }
        return own;
    }

    public static void onAdded(Entity entity) {
        if (watched != null) {
            watched.add(entity);
        }
    }
}
