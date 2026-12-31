package com.thenathe.temper.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The settings in use. A server (or single-player world) uses its own {@code config/temper.json}; a client on
 * someone else's server uses what that server sent.
 *
 * <p>{@code saved} is what the file says. {@code running} is the same, except that settings the game only reads
 * while a world loads keep the value the loaded world was built with.
 */
public final class TemperConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("temper");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = "temper.json";

    private static SettingValues saved = SettingValues.DEFAULTS;
    private static volatile SettingValues running = SettingValues.DEFAULTS;
    private static volatile @Nullable SettingValues fromServer;
    /** What was wrong with the file when it was last read. */
    private static List<String> problems = List.of();

    private TemperConfig() {
    }

    public static <T> T get(Setting<T> setting) {
        return values().get(setting);
    }

    public static SettingValues values() {
        SettingValues remote = fromServer;
        return remote != null ? remote : running;
    }

    public static SettingValues saved() {
        return saved;
    }

    /** Reads the file with no world loaded, so every setting applies at once. */
    public static void loadBetweenWorlds() {
        readFile();
        running = saved;
    }

    /** Reads the file again while a world is running; false, with nothing changed, if it couldn't be read. */
    public static boolean reload() {
        if (!readFile()) {
            return false;
        }
        running = saved.keepingLoadedFrom(running);
        return true;
    }

    /** What was wrong in the file when it was last read, as sentences for whoever looks after the server. */
    public static List<String> problems() {
        return problems;
    }

    /** @throws JsonParseException with the reason, and nothing changed, if the value doesn't go with the other settings */
    public static <T> void change(Setting<T> setting, T value) {
        changeAll(saved.with(setting, value), List.of(setting));
    }

    /**
     * Takes these settings from {@code changed}.
     *
     * @throws JsonParseException with the reason, and nothing changed, if the values don't go together
     */
    public static void changeAll(SettingValues changed, Collection<Setting<?>> settings) {
        String contradiction = SettingRules.contradiction(changed);
        if (contradiction != null) {
            throw new JsonParseException(contradiction);
        }
        saved = changed;
        running = saved.keepingLoadedFrom(running);
        save(settings);
    }

    /** True if the file holds a value the running world hasn't taken up yet. */
    public static boolean isWaiting(Setting<?> setting) {
        return !saved.get(setting).equals(running.get(setting));
    }

    /** Uses {@code values} without touching the file, for tests. */
    public static void use(SettingValues values) {
        saved = values;
        running = values;
    }

    /** What the server the client joined says, or null once it has left. */
    public static void useFromServer(@Nullable SettingValues values) {
        fromServer = values;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static boolean readFile() {
        try {
            JsonObject file = Files.isRegularFile(file()) ? parse(Files.readString(file())) : new JsonObject();
            boolean outdated = FormerKeys.anyIn(file);
            JsonObject json = FormerKeys.renamed(file);
            List<String> found = new ArrayList<>();
            saved = SettingValues.read(json, found);
            found.forEach(problem -> LOGGER.warn("{}: {}", file(), problem));
            file.keySet().stream().filter(key -> !FormerKeys.current(key).equals(key))
                    .forEach(key -> LOGGER.info("{}: {} is called {} now", file(), key, FormerKeys.current(key)));
            problems = List.copyOf(found);
            boolean complete = Settings.ALL.stream().allMatch(setting -> json.has(setting.key()));
            // A file with a mistake in it is left alone, so nobody's typing is overwritten.
            if ((!complete || outdated) && problems.isEmpty()) {
                write(saved.writeInto(json));
            }
            return true;
        } catch (IOException | JsonParseException failure) {
            LOGGER.warn("Couldn't read {}; leaving it untouched", file(), failure);
            return false;
        }
    }

    public static JsonObject parse(String text) {
        if (JsonParser.parseString(text) instanceof JsonObject object) {
            return object;
        }
        throw new JsonParseException("the file isn't a JSON object");
    }

    /** The same with no world loaded, for the settings with these keys. All of them apply at once. */
    public static void changeBetweenWorlds(SettingValues changed, Collection<String> keys) {
        List<Setting<?>> settings = Settings.ALL.stream().filter(setting -> keys.contains(setting.key())).toList();
        changeAll(changed, settings);
        running = saved;
    }

    /** Only the changed settings are written, so a mistake elsewhere in the file stays there to be put right. */
    private static void save(Collection<Setting<?>> changed) {
        JsonObject json = new JsonObject();
        try {
            if (Files.isRegularFile(file())) {
                json = FormerKeys.renamed(parse(Files.readString(file())));
            }
        } catch (IOException | JsonParseException failure) {
            LOGGER.warn("Couldn't read {} before saving; not saving over it", file(), failure);
            return;
        }
        for (Setting<?> setting : changed) {
            saved.writeOne(setting, json);
        }
        write(json);
    }

    private static void write(JsonObject json) {
        Path temporary = file().resolveSibling(FILE_NAME + ".tmp");
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(temporary, GSON.toJson(json) + "\n");
            Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            LOGGER.warn("Couldn't save {}", file(), failure);
        }
    }
}
