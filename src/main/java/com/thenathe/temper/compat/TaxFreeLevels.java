package com.thenathe.temper.compat;

import com.thenathe.temper.Temper;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Pays level costs the way the Tax Free Levels mod wants them paid, when it is installed. Its helpers are looked up
 * by name, so Temper runs without the mod, and falls back to vanilla's payment should they ever change.
 */
public final class TaxFreeLevels {
    private static final String MOD_ID = "taxfreelevels";
    private static final String HELPER_CLASS = "io.github.fourmisain.taxfreelevels.TaxFreeLevels";

    private static final class Helpers {
        static final @Nullable MethodHandle PAY = find("applyFlattenedXpCost", 2);
        static final @Nullable MethodHandle RESET_REQUIREMENT = find("resetLevelRequirement", 0);

        private static @Nullable MethodHandle find(String name, int parameters) {
            try {
                for (Method method : Class.forName(HELPER_CLASS).getMethods()) {
                    if (method.getName().equals(name) && method.getParameterCount() == parameters) {
                        return MethodHandles.publicLookup().unreflect(method);
                    }
                }
                Temper.LOGGER.warn("Tax Free Levels no longer has {}; paying the vanilla way", name);
            } catch (ReflectiveOperationException | LinkageError failure) {
                Temper.LOGGER.warn("Couldn't use Tax Free Levels' {}; paying the vanilla way", name, failure);
            }
            return null;
        }
    }

    private TaxFreeLevels() {
    }

    private static boolean isInstalled() {
        return FabricLoader.getInstance().isModLoaded(MOD_ID);
    }

    /** Takes {@code levels} levels from the player, exactly once. The caller has checked they are there. */
    public static void pay(ServerPlayer player, int levels) {
        if (levels <= 0) {
            return;
        }
        if (isInstalled() && Helpers.PAY != null) {
            forgetLevelRequirement();
            invoke(Helpers.PAY, player, levels);
        } else {
            player.giveExperienceLevels(-levels);
        }
    }

    /**
     * A refused click on an ordinary enchanting table can leave that mod remembering its level requirement, which
     * would make the next payment dearer. Called before Temper's own payments.
     */
    public static void forgetLevelRequirement() {
        if (isInstalled() && Helpers.RESET_REQUIREMENT != null) {
            invoke(Helpers.RESET_REQUIREMENT);
        }
    }

    private static void invoke(MethodHandle helper, Object... arguments) {
        try {
            helper.invokeWithArguments(arguments);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException(failure);
        }
    }
}
