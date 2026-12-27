package com.thenathe.temper.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import com.thenathe.temper.Temper;
import com.thenathe.temper.client.settings.Accent;
import com.thenathe.temper.client.settings.LookPreferences;
import com.thenathe.temper.client.settings.SettingsStyle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** This player's own choices, in {@code config/temper-client.json}. */
final class ClientSettings implements LookPreferences {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final int NARROWEST_BAR = 4;
    static final int WIDEST_BAR = 128;
    private static ClientSettings current;

    @SerializedName("always_show_progress")
    boolean alwaysShowProgress = true;
    @SerializedName("show_key_hint")
    boolean showKeyHint = true;
    @SerializedName("progress_bar_width")
    private int progressBarWidth = 32;
    @SerializedName("level_up_notice")
    boolean levelUpNotice = true;
    @SerializedName("show_prior_work")
    boolean showPriorWork = true;
    /** The key then hides the descriptions instead of showing them. */
    @SerializedName("always_show_descriptions")
    boolean alwaysShowDescriptions = false;
    @SerializedName("disabled_descriptions")
    private DisabledDescriptions disabledDescriptions = DisabledDescriptions.ALL;
    @SerializedName("swap_chooser")
    private SwapChooser swapChooser = SwapChooser.WHEEL;
    @SerializedName("maximum_stars")
    boolean maximumStars = true;
    @SerializedName("sounds")
    boolean sounds = true;
    @SerializedName("particles")
    boolean particles = true;
    @SerializedName("settings_look")
    private SettingsStyle settingsLook = SettingsStyle.HOUSE;
    @SerializedName("settings_light")
    private boolean settingsLight = false;
    @SerializedName("settings_accent")
    private Accent settingsAccent = Accent.BLUE;

    static ClientSettings get() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    /** Changes and saves the choice, and says what it is now. */
    boolean toggleAlwaysShowProgress() {
        alwaysShowProgress = !alwaysShowProgress;
        save();
        return alwaysShowProgress;
    }

    boolean toggleAlwaysShowDescriptions() {
        alwaysShowDescriptions = !alwaysShowDescriptions;
        save();
        return alwaysShowDescriptions;
    }

    int progressBarWidth() {
        return Math.clamp(progressBarWidth, NARROWEST_BAR, WIDEST_BAR);
    }

    void setProgressBarWidth(int width) {
        progressBarWidth = width;
    }

    /** Here and below, a name in the file that means nothing is read as null. */
    DisabledDescriptions disabledDescriptions() {
        return disabledDescriptions != null ? disabledDescriptions : DisabledDescriptions.ALL;
    }

    void setDisabledDescriptions(DisabledDescriptions choice) {
        disabledDescriptions = choice;
    }

    SwapChooser swapChooser() {
        return swapChooser != null ? swapChooser : SwapChooser.WHEEL;
    }

    void setSwapChooser(SwapChooser chooser) {
        swapChooser = chooser;
    }

    @Override
    public SettingsStyle style() {
        return settingsLook != null ? settingsLook : SettingsStyle.HOUSE;
    }

    @Override
    public void setStyle(SettingsStyle style) {
        settingsLook = style;
    }

    @Override
    public boolean light() {
        return settingsLight;
    }

    @Override
    public void setLight(boolean light) {
        settingsLight = light;
    }

    @Override
    public Accent accent() {
        return settingsAccent != null ? settingsAccent : Accent.BLUE;
    }

    @Override
    public void setAccent(Accent accent) {
        settingsAccent = accent;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("temper-client.json");
    }

    private static ClientSettings load() {
        ClientSettings settings = new ClientSettings();
        if (Files.isRegularFile(file())) {
            try {
                ClientSettings read = GSON.fromJson(Files.readString(file()), ClientSettings.class);
                return read != null ? read : settings;
            } catch (IOException | JsonParseException failure) {
                Temper.LOGGER.warn("Couldn't read {}; using the defaults", file(), failure);
                return settings;
            }
        }
        settings.save();
        return settings;
    }

    void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(this) + "\n");
        } catch (IOException failure) {
            Temper.LOGGER.warn("Couldn't save {}", file(), failure);
        }
    }
}
