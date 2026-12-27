package com.thenathe.temper.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.thenathe.temper.client.settings.KitSettingsScreen;
import com.thenathe.temper.client.settings.NumberSetting;
import com.thenathe.temper.client.settings.PageRow;
import com.thenathe.temper.client.settings.RowRules;
import com.thenathe.temper.client.settings.RowText;
import com.thenathe.temper.client.settings.SettingRow;
import com.thenathe.temper.client.settings.SettingsPage;
import com.thenathe.temper.client.settings.TextListSetting;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.SettingsDraft;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.network.TemperNetworking.ChangeSettingsPayload;
import com.thenathe.temper.repair.RepairOverride;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The settings screen: the world's settings, which everyone can see and those who may use the command can change, and
 * this player's own choices. It opens from a key and from Mod Menu.
 */
public final class TemperSettings {
    private static final Gson GSON = new Gson();
    /** A slider with more steps than this is too fiddly to set, so such a number is typed in. */
    private static final int MOST_SLIDER_STEPS = 100;

    /** Whose settings the screen shows. */
    private enum Source {
        /** No world is open: the file that the next single-player world uses. */
        FILE,
        /** A world that the player may change settings in. */
        WORLD,
        WORLD_READ_ONLY,
        /** A server without Temper, or with an older version. */
        NONE
    }

    private final Source source;
    private final SettingsDraft draft;

    private TemperSettings(Source source) {
        this.source = source;
        ServerSettings server = ServerSettings.current();
        this.draft = new SettingsDraft(source == Source.FILE || server == null ? TemperConfig.saved() : server.values());
    }

    public static Screen create(@Nullable Screen parent) {
        TemperSettings settings = new TemperSettings(findSource());
        return new KitSettingsScreen(Component.translatable("temper.settings.title"), parent, settings.pages(), ClientSettings.get(), settings::save);
    }

    private static Source findSource() {
        if (Minecraft.getInstance().getConnection() == null) {
            return Source.FILE;
        }
        if (ServerSettings.current() == null) {
            return Source.NONE;
        }
        return ServerSettings.mayChange() ? Source.WORLD : Source.WORLD_READ_ONLY;
    }

    private void save() {
        ClientSettings.get().save();
        JsonObject changes = draft.handOver();
        if (changes.isEmpty()) {
            return;
        }
        if (source == Source.FILE) {
            TemperConfig.changeBetweenWorlds(draft.values(), changes.keySet());
        } else if (source == Source.WORLD && Minecraft.getInstance().getConnection() != null
                && ClientPlayNetworking.canSend(ChangeSettingsPayload.TYPE)) {
            ClientPlayNetworking.send(new ChangeSettingsPayload(GSON.toJson(changes)));
        }
    }

    private List<SettingsPage> pages() {
        List<SettingsPage> pages = new ArrayList<>();
        for (SettingPages page : SettingPages.values()) {
            pages.add(worldPage(page));
        }
        pages.add(ownPage(ClientSettings.get()));
        pages.add(helpPage());
        return pages;
    }

    private static SettingsPage page(String name) {
        return new SettingsPage(Component.translatable("temper.settings.page." + name));
    }

    private static Component note(String name, Object... values) {
        return Component.translatable("temper.settings.note." + name, values);
    }

    // The world's settings

    private SettingsPage worldPage(SettingPages page) {
        SettingsPage result = page(page.name().toLowerCase(Locale.ROOT));
        if (source == Source.NONE) {
            return result.note(note("server_without_temper"));
        }
        if (source == Source.WORLD_READ_ONLY) {
            result.note(note(Minecraft.getInstance().hasSingleplayerServer() ? "no_cheats" : "read_only"));
        }
        for (SettingPages.Group group : page.groups()) {
            List<Setting<?>> known = group.settings().stream().filter(this::isKnown).toList();
            if (known.isEmpty()) {
                continue;
            }
            if (group.folded()) {
                result.foldedCaption(group.name());
            } else {
                result.caption(group.name());
            }
            known.forEach(setting -> result.add(row(setting)));
        }
        return result;
    }

    private boolean isKnown(Setting<?> setting) {
        ServerSettings server = ServerSettings.current();
        return source == Source.FILE || server == null || server.keys().contains(setting.key());
    }

    @SuppressWarnings("unchecked")
    private PageRow row(Setting<?> setting) {
        RowText text = new RowText(Component.translatable(SettingWords.label(setting)), Component.translatable(SettingWords.description(setting)),
                List.of(Component.translatable("temper.settings.description.key", setting.key())));
        RowRules rules = new RowRules(() -> isEditable(setting), setting.whenWorldLoads(), () -> isWaiting(setting));
        return switch (setting.defaultValue()) {
            case Boolean on -> flag((Setting<Boolean>) setting, text, rules);
            case Enum<?> choice -> choice(setting, text, rules);
            case Integer number when setting.range() != null && setting.range().most() - setting.range().least() <= MOST_SLIDER_STEPS ->
                    slider((Setting<Integer>) setting, text, rules);
            case Number number -> number(setting, text, rules);
            default -> list(setting, text, rules);
        };
    }

    private boolean isEditable(Setting<?> setting) {
        boolean mayChange = source == Source.FILE || source == Source.WORLD;
        // Every item that Mending keeps would be kept anyway, so the two don't go together.
        boolean fits = setting != Settings.BROKEN_FOR_ALL || !draft.get(Settings.MENDING).keepsBroken();
        return mayChange && fits;
    }

    /** Whether the world still runs with another value than the one on the screen. */
    private boolean isWaiting(Setting<?> setting) {
        return source != Source.FILE && setting.whenWorldLoads() && !draft.get(setting).equals(TemperConfig.get(setting));
    }

    private SettingRow flag(Setting<Boolean> setting, RowText text, RowRules rules) {
        return SettingRow.toggle(text, rules, setting.defaultValue(), () -> draft.get(setting) ? 1 : 0, value -> draft.set(setting, value != 0));
    }

    private SettingRow slider(Setting<Integer> setting, RowText text, RowRules rules) {
        return SettingRow.slider(text, rules, setting.defaultValue(), (int) setting.range().least(), (int) setting.range().most(),
                value -> SettingWords.number(setting, String.valueOf(value)), () -> draft.get(setting), value -> draft.set(setting, value));
    }

    private <T> SettingRow choice(Setting<T> setting, RowText text, RowRules rules) {
        List<String> values = setting.examples();
        List<Component> names = values.stream().<Component>map(value -> Component.translatable(SettingWords.choice(setting, value))).toList();
        return SettingRow.choice(text, rules, values.indexOf(setting.describe(setting.defaultValue())), names,
                () -> values.indexOf(draft.values().describe(setting)), index -> {
                    T value = setting.parse(values.get(index));
                    if (value instanceof MendingMode mode && mode.keepsBroken()) {
                        draft.set(Settings.BROKEN_FOR_ALL, false);
                    }
                    draft.set(setting, value);
                });
    }

    private <T> NumberSetting number(Setting<T> setting, RowText text, RowRules rules) {
        Component range = Component.translatable("temper.settings.description.range", number(setting.range().least()), number(setting.range().most()));
        RowText withRange = new RowText(text.label(), text.description(), List.of(range, text.details().getFirst()));
        return new NumberSetting(withRange, rules, setting.describe(setting.defaultValue()), value -> SettingWords.number(setting, value),
                () -> draft.values().describe(setting), typed -> take(setting, typed));
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private <T> TextListSetting list(Setting<T> setting, RowText text, RowRules rules) {
        Component example = Component.translatable("temper.settings.setting." + setting.key() + ".placeholder");
        return new TextListSetting(text, rules, example, lines(setting, setting.defaultValue()), () -> lines(setting, draft.get(setting)),
                lines -> take(setting, fromLines(setting, lines)));
    }

    /** False, with nothing changed, if the setting can't have this value. */
    private <T> boolean take(Setting<T> setting, String json) {
        try {
            draft.set(setting, setting.parse(json));
            return true;
        } catch (JsonParseException problem) {
            return false;
        }
    }

    private static <T> List<String> lines(Setting<T> setting, T value) {
        if (setting == Settings.REPAIR_OVERRIDES) {
            return RepairOverride.readList(setting.writer().apply(value), new ArrayList<>()).stream().map(RepairOverride::toText).toList();
        }
        return setting.writer().apply(value).getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList();
    }

    /** A line that isn't a repair rule goes in as it is, for the setting to turn it away. */
    private static String fromLines(Setting<?> setting, List<String> lines) {
        JsonArray array = new JsonArray();
        for (String line : lines) {
            RepairOverride override = setting == Settings.REPAIR_OVERRIDES ? RepairOverride.fromText(line) : null;
            array.add(override != null ? RepairOverride.writeList(List.of(override)).getAsJsonArray().get(0) : new JsonPrimitive(line));
        }
        return array.toString();
    }

    // This player's own

    private static SettingsPage ownPage(ClientSettings own) {
        return page("own")
                .caption("own_tooltips")
                .add(ownFlag("always_show_descriptions", false, () -> own.alwaysShowDescriptions, value -> own.alwaysShowDescriptions = value))
                .add(ownChoice("disabled_descriptions", DisabledDescriptions.class, own::disabledDescriptions, own::setDisabledDescriptions))
                .add(ownFlag("own_progress", false, () -> own.alwaysShowProgress, value -> own.alwaysShowProgress = value))
                .add(SettingRow.slider(RowText.of("progress_bar_width"), RowRules.FREE, new ClientSettings().progressBarWidth(),
                        ClientSettings.NARROWEST_BAR, ClientSettings.WIDEST_BAR, value -> Component.translatable("temper.settings.value.pixels", value),
                        own::progressBarWidth, own::setProgressBarWidth))
                .add(ownFlag("maximum_stars", true, () -> own.maximumStars, value -> own.maximumStars = value))
                .add(ownFlag("show_key_hint", true, () -> own.showKeyHint, value -> own.showKeyHint = value))
                .caption("own_messages")
                .add(ownFlag("level_up_notice", true, () -> own.levelUpNotice, value -> own.levelUpNotice = value))
                .add(ownFlag("sounds", true, () -> own.sounds, value -> own.sounds = value))
                .add(ownFlag("particles", true, () -> own.particles, value -> own.particles = value))
                .caption("own_screens")
                .add(ownChoice("swap_chooser", SwapChooser.class, own::swapChooser, own::setSwapChooser))
                .add(ownFlag("show_prior_work", true, () -> own.showPriorWork, value -> own.showPriorWork = value));
    }

    private static SettingRow ownFlag(String key, boolean defaultValue, BooleanSupplier getter, Consumer<Boolean> setter) {
        return SettingRow.toggle(RowText.of(key), RowRules.FREE, defaultValue, () -> getter.getAsBoolean() ? 1 : 0, value -> setter.accept(value != 0));
    }

    /** The first of the choices is the default. */
    private static <T extends Enum<T>> SettingRow ownChoice(String key, Class<T> type, Supplier<T> getter, Consumer<T> setter) {
        T[] choices = type.getEnumConstants();
        List<Component> names = Arrays.stream(choices).<Component>map(choice ->
                Component.translatable("temper.settings.value." + key + "." + choice.name().toLowerCase(Locale.ROOT))).toList();
        return SettingRow.choice(RowText.of(key), RowRules.FREE, 0, names, () -> getter.get().ordinal(), index -> setter.accept(choices[index]));
    }

    private SettingsPage helpPage() {
        SettingsPage page = page("help").caption("help_keys");
        TemperKeys.all().forEach(key -> page.note(note("key", Component.translatable(key.getName()), key.getTranslatedKeyMessage())));
        page.note(note("keys"))
                .caption("help_settings")
                .note(note("who"))
                .note(note("clock"))
                .note(note("file"));
        ServerSettings server = ServerSettings.current();
        if (source != Source.FILE && server != null && server.unknown() > 0) {
            page.note(note("newer_server", server.unknown()));
        }
        return page;
    }
}
