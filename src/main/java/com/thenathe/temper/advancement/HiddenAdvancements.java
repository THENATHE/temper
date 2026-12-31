package com.thenathe.temper.advancement;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.mixin.PlayerAdvancementsAccessor;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

/**
 * Advancements for something the settings have switched off can't be reached, so players who don't have them don't see
 * them either. They stay loaded, because the game would otherwise drop them from the files of players who do.
 */
public final class HiddenAdvancements {
    private static final Predicate<SettingValues> TABLE = on(Settings.PICK_AT_TABLE);
    private static final Predicate<SettingValues> PINNACLE = on(Settings.PINNACLE);

    /** What each advancement needs. Those that aren't here can always be reached. */
    private static final Map<Identifier, Predicate<SettingValues>> NEEDS = Map.ofEntries(
            Map.entry(Temper.id("swap"), on(Settings.SWAPPABLE_ENCHANTMENTS)),
            Map.entry(Temper.id("gilded"), on(Settings.GILDED_UPGRADE)),
            Map.entry(Temper.id("animal_armor"), on(Settings.ANIMAL_ARMOR_ENCHANTMENTS)),
            Map.entry(Temper.id("ready"), PINNACLE),
            Map.entry(Temper.id("pinnacle"), PINNACLE),
            Map.entry(Temper.id("pinnacle_again"), PINNACLE),
            Map.entry(Temper.id("pinnacle_set"), PINNACLE),
            Map.entry(Temper.id("behaviour_pinnacle"), PINNACLE.and(HiddenAdvancements::hasBehaviours)),
            Map.entry(Temper.id("shelve_enchantment"), TABLE),
            Map.entry(Temper.id("collect_books"), TABLE),
            Map.entry(Temper.id("many_books"), TABLE),
            Map.entry(Temper.id("too_many_books"), TABLE),
            Map.entry(Temper.id("move_enchantment"), TABLE),
            Map.entry(Temper.id("feed_book"), TABLE.and(on(Settings.FEED_BOOKS))),
            Map.entry(Temper.id("bargain"), TABLE.and(on(Settings.CURSED_BARGAINS))),
            Map.entry(Temper.id("lift_curse"), on(Settings.CURSE_CLEANSER)),
            Map.entry(Temper.id("repair_broken"), values -> values.get(Settings.MENDING).keepsBroken() || values.get(Settings.BROKEN_FOR_ALL)),
            Map.entry(Temper.id("field_repair_kit"), on(Settings.FIELD_REPAIR_KIT)));

    private HiddenAdvancements() {
    }

    private static Predicate<SettingValues> on(Setting<Boolean> setting) {
        return values -> values.get(setting);
    }

    private static boolean hasBehaviours(SettingValues values) {
        return BehaviourPinnacles.settings().stream().anyMatch(setting -> values.get(setting).equals(true));
    }

    public static boolean isReachable(Identifier advancement, SettingValues values) {
        Predicate<SettingValues> needs = NEEDS.get(advancement);
        return needs == null || needs.test(values);
    }

    /** Whether to keep it from a player who would see it by the game's rules. What leads to one they have stays. */
    public static boolean isHidden(AdvancementNode node, Predicate<AdvancementNode> isDone) {
        return !isReachable(node.holder().id(), TemperConfig.values()) && !leadsToDone(node, isDone);
    }

    private static boolean leadsToDone(AdvancementNode node, Predicate<AdvancementNode> isDone) {
        if (isDone.test(node)) {
            return true;
        }
        for (AdvancementNode child : node.children()) {
            if (leadsToDone(child, isDone)) {
                return true;
            }
        }
        return false;
    }

    /** Has every player's list looked over again after the settings changed. */
    public static void refresh(MinecraftServer server) {
        AdvancementNode root = server.getAdvancements().tree().get(Temper.id("root"));
        if (root != null) {
            server.getPlayerList().getPlayers()
                    .forEach(player -> ((PlayerAdvancementsAccessor) player.getAdvancements()).temper$rootsToUpdate().add(root));
        }
    }
}
