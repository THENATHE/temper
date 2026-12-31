package com.thenathe.temper.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.thenathe.temper.TestResources;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.loot.AddedRolls.Danger;
import com.thenathe.temper.loot.AddedRolls.Home;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** Applies the rule in docs/DESIGN.md to every enchantment there is, and checks that the tiers and homes are what it gives. */
class TierRuleTest {
    private static final Set<String> WITHOUT_TIER = Set.of("minecraft:mending");
    /** Those that the game itself puts in the chests of one structure. */
    private static final Set<String> HOME_IN_THE_GAME = Set.of("minecraft:soul_speed", "minecraft:swift_sneak", "minecraft:wind_burst");

    /** What Temper and the game together put in a tag that both have a file for. */
    private static Set<String> members(String tag) {
        Set<String> members = new HashSet<>();
        try {
            for (URL file : Collections.list(TierRuleTest.class.getClassLoader().getResources("data/" + tag + ".json"))) {
                try (InputStreamReader reader = new InputStreamReader(file.openStream(), StandardCharsets.UTF_8)) {
                    for (JsonElement member : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values")) {
                        members.add(member.getAsString());
                    }
                }
            }
        } catch (IOException problem) {
            throw new AssertionError(problem);
        }
        return members;
    }

    private static String tier(String enchantment, Set<String> treasure) {
        Identifier id = Identifier.parse(enchantment);
        JsonObject definition = TestResources.read("/data/" + id.getNamespace() + "/enchantment/" + id.getPath() + ".json");
        int weight = definition.get("weight").getAsInt();
        if (treasure.contains(enchantment) || weight < 2) {
            return "unique";
        }
        return weight >= 5 ? "common" : "rare";
    }

    @Test
    void everyEnchantmentHasTheTierTheRuleGives() {
        Set<String> treasure = members("minecraft/tags/enchantment/treasure");
        Map<String, Set<String>> expected = new TreeMap<>(Map.of("common", new TreeSet<>(), "rare", new TreeSet<>(), "unique", new TreeSet<>()));
        Set<String> all = members("minecraft/tags/enchantment/tooltip_order");
        assertEquals(43 + CustomEnchantments.settings().size(), all.size());
        all.removeAll(members("minecraft/tags/enchantment/curse"));
        all.removeAll(WITHOUT_TIER);
        all.forEach(enchantment -> expected.get(tier(enchantment, treasure)).add(enchantment));
        expected.forEach((tier, enchantments) ->
                assertEquals(enchantments, new TreeSet<>(members("temper/tags/enchantment/loot/" + tier)), tier));
    }

    @Test
    void everyUniqueEnchantmentHasAnEarlyAndADangerousHome() {
        Set<String> homeless = members("temper/tags/enchantment/loot/unique");
        homeless.removeAll(HOME_IN_THE_GAME);
        for (Danger danger : Danger.values()) {
            List<String> housed = AddedRolls.HOMES.stream().filter(home -> home.danger() == danger)
                    .flatMap(home -> home.enchantments().stream()).map(key -> key.identifier().toString()).sorted().toList();
            assertEquals(List.copyOf(new TreeSet<>(homeless)), housed, danger.name());
        }
    }

    @Test
    void homesAreChestsOfTheGameAndNeverPromiseTooMuch() {
        for (Home home : AddedRolls.HOMES) {
            TestResources.read("/data/minecraft/loot_table/" + home.table() + ".json");
            assertEquals(true, home.enchantments().size() <= home.outOf(), home.table());
        }
    }

    /** Smite stands in for the two that had no place in the advancement before, so that whoever has it keeps it. */
    @Test
    void theCatalogueListsWhatHasToBeFound() {
        Set<String> found = members("temper/tags/enchantment/loot/rare");
        found.addAll(members("temper/tags/enchantment/loot/unique"));
        Set<String> names = found.stream().map(Identifier::parse).filter(id -> id.getNamespace().equals("minecraft"))
                .map(Identifier::getPath).collect(Collectors.toCollection(TreeSet::new));
        JsonObject advancement = TestResources.read("/data/temper/advancement/collect_books.json");
        Set<String> required = new TreeSet<>();
        for (JsonElement group : advancement.getAsJsonArray("requirements")) {
            required.add(group.getAsJsonArray().get(0).getAsString());
        }
        assertEquals(names, required);
        names.add("smite");
        assertEquals(names, new TreeSet<>(advancement.getAsJsonObject("criteria").keySet()));
    }
}
