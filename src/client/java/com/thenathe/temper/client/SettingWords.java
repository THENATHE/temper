package com.thenathe.temper.client;

import com.thenathe.temper.config.Setting;
import java.util.Set;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Translation keys for the names, explanations and values of the world's settings. */
final class SettingWords {
    private static final String ENCHANTMENT = "enchantment.";
    private static final String PINNACLE = "pinnacle.";
    /** Behaviours with a name of their own; the others go by their enchantment's. */
    private static final Set<String> NAMED_BEHAVIOURS = Set.of("butcher", "beheading");

    private SettingWords() {
    }

    static String label(Setting<?> setting) {
        String key = setting.key();
        if (key.startsWith(ENCHANTMENT)) {
            return "enchantment.temper." + key.substring(ENCHANTMENT.length());
        }
        if (key.startsWith(PINNACLE)) {
            String name = key.substring(PINNACLE.length());
            return NAMED_BEHAVIOURS.contains(name) ? "temper.pinnacle." + name : "enchantment.minecraft." + name;
        }
        return "temper.settings.setting." + key;
    }

    static String description(Setting<?> setting) {
        String key = setting.key();
        if (key.startsWith(ENCHANTMENT)) {
            return label(setting) + ".desc";
        }
        return key.startsWith(PINNACLE) ? "temper." + key + ".desc" : label(setting) + ".description";
    }

    /** One of a few named choices. */
    static String choice(Setting<?> setting, String value) {
        return "temper.settings.value." + setting.key() + "." + value;
    }

    /** A number with its unit, or what it stands for if that is something special. */
    static Component number(Setting<?> setting, String value) {
        String special = choice(setting, value);
        if (Language.getInstance().has(special)) {
            return Component.translatable(special);
        }
        if (setting.key().endsWith("_percent")) {
            return Component.translatable("temper.settings.value.percent", value);
        }
        boolean isTime = setting.key().endsWith("_seconds") || setting.key().endsWith("_cooldown");
        return isTime ? Component.translatable("temper.settings.value.seconds", value) : Component.literal(value);
    }
}
