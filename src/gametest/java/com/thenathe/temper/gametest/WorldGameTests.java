package com.thenathe.temper.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistrySynchronization;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagNetworkSerialization;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** What a world has once it is loaded: data files, enchantment lists, chest loot and the command. */
public class WorldGameTests {
    @GameTest
    public void dataFilesLoad(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (String advancement : List.of("shelve_enchantment", "move_enchantment", "many_books", "too_many_books", "collect_books",
                "pinnacle", "pinnacle_again", "pinnacle_set")) {
            boolean found = server.getAdvancements().getAllAdvancements().stream()
                    .anyMatch(holder -> holder.id().getNamespace().equals("temper") && holder.id().getPath().endsWith(advancement));
            helper.assertTrue(found, "missing advancement " + advancement);
        }
        long recipes = server.getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.id().identifier().getNamespace().equals("temper")).count();
        helper.assertValueEqual(recipes, 16L, "recipes");
        helper.succeed();
    }

    private static boolean isIn(GameTestHelper helper, ResourceKey<Enchantment> key, net.minecraft.tags.TagKey<Enchantment> tag) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key).is(tag);
    }

    @GameTest
    public void categoriesDecideWhereEnchantmentsAreFound(GameTestHelper helper) {
        helper.assertTrue(isIn(helper, Enchantments.SHARPNESS, EnchantmentTags.IN_ENCHANTING_TABLE), "Sharpness should start in the table");
        helper.assertTrue(isIn(helper, Enchantments.SMITE, EnchantmentTags.IN_ENCHANTING_TABLE), "and so should Smite");
        helper.assertTrue(!isIn(helper, Enchantments.FORTUNE, EnchantmentTags.IN_ENCHANTING_TABLE), "Fortune should need its book");
        helper.assertTrue(isIn(helper, Enchantments.FORTUNE, EnchantmentTags.TRADEABLE), "librarians should have Fortune");
        helper.assertTrue(!isIn(helper, Enchantments.SMITE, EnchantmentTags.TRADEABLE), "librarians shouldn't have what the table knows");
        helper.assertTrue(!isIn(helper, Enchantments.SWIFT_SNEAK, EnchantmentTags.TRADEABLE), "librarians shouldn't have Swift Sneak");
        boolean mendingTraded = isIn(helper, Enchantments.MENDING, EnchantmentTags.TRADEABLE);
        helper.assertTrue(mendingTraded == (TemperConfig.get(Settings.MENDING) != MendingMode.OFF), "Mending should be traded unless it is off");
        Enchantment unbreaking = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING).value();
        helper.assertValueEqual(unbreaking.getMaxLevel(), 5, "maximum of Unbreaking");
        helper.succeed();
    }

    private static Set<String> enchantmentsIn(GameTestHelper helper, ResourceKey<LootTable> key, int chests) {
        Set<String> found = new TreeSet<>();
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for (int i = 0; i < chests; i++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                for (Holder<Enchantment> enchantment : EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet()) {
                    int level = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
                    // Books that another mod puts in chests keep the level that mod chose.
                    if (stack.is(Items.ENCHANTED_BOOK) && enchantment.getRegisteredName().startsWith("minecraft:")) {
                        helper.assertValueEqual(level, 1, "level of " + enchantment.getRegisteredName() + " on a found book");
                    }
                    found.add(enchantment.getRegisteredName());
                }
            }
        }
        return found;
    }

    @GameTest
    public void chestsHoldTheirSpecialEnchantments(GameTestHelper helper) {
        for (ResourceKey<LootTable> key : List.of(BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.STRONGHOLD_LIBRARY,
                BuiltInLootTables.END_CITY_TREASURE, BuiltInLootTables.NETHER_BRIDGE, BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS)) {
            Temper.LOGGER.info("Enchantments in 300 of {}: {}", key.identifier(), enchantmentsIn(helper, key, 300));
        }
        helper.assertTrue(enchantmentsIn(helper, BuiltInLootTables.ANCIENT_CITY, 300).contains("minecraft:swift_sneak"),
                "ancient cities should hold Swift Sneak");
        helper.succeed();
    }

    /** In how many of 1000 chests a book of the enchantment lies. */
    private static int booksOf(GameTestHelper helper, String table, String enchantment) {
        LootTable chest = helper.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(table)));
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        int found = 0;
        for (int i = 0; i < 1000; i++) {
            if (chest.getRandomItems(params).stream().filter(stack -> stack.is(Items.ENCHANTED_BOOK))
                    .flatMap(stack -> EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream())
                    .anyMatch(holder -> holder.getRegisteredName().equals(enchantment))) {
                found++;
            }
        }
        return found;
    }

    @GameTest
    public void uniqueEnchantmentsAreAtHome(GameTestHelper helper) {
        record Expected(String table, String enchantment, int books) {
        }
        for (Expected expected : List.of(
                new Expected("chests/village/village_tannery", "minecraft:silk_touch", 250),
                new Expected("chests/village/village_snowy_house", "minecraft:frost_walker", 250),
                new Expected("chests/ancient_city_ice_box", "minecraft:silk_touch", 500),
                new Expected("chests/ancient_city_ice_box", "minecraft:frost_walker", 500),
                new Expected("chests/pillager_outpost", "minecraft:infinity", 250),
                new Expected("chests/end_city_treasure", "minecraft:infinity", 125),
                new Expected("chests/shipwreck_supply", "minecraft:channeling", 250),
                new Expected("chests/trial_chambers/intersection", "minecraft:channeling", 500),
                new Expected("chests/jungle_temple", "minecraft:thorns", 125),
                new Expected("chests/bastion_hoglin_stable", "minecraft:thorns", 500),
                new Expected("chests/village/village_weaponsmith", "temper:auto_smelt", 250),
                new Expected("chests/bastion_treasure", "temper:auto_smelt", 500),
                new Expected("chests/simple_dungeon", "minecraft:silk_touch", 0),
                new Expected("chests/stronghold_library", "minecraft:infinity", 0),
                new Expected("chests/desert_pyramid", "minecraft:thorns", 0))) {
            int found = booksOf(helper, expected.table(), expected.enchantment());
            helper.assertTrue(Math.abs(found - expected.books()) <= expected.books() * 3 / 10,
                    expected.enchantment() + " in 1000 of " + expected.table() + " should be about " + expected.books() + ", was " + found);
        }
        helper.succeed();
    }

    @GameTest
    public void aFileWithFormerNamesIsBroughtUpToDate(GameTestHelper helper) throws IOException {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("temper.json");
        String before = Files.readString(file);
        var server = helper.getLevel().getServer();
        try {
            JsonObject old = TemperConfig.parse(before);
            old.remove("anvils_refuse_books");
            old.addProperty("no_anvil_books", false);
            Files.writeString(file, old.toString());
            TemperConfig.reload();
            JsonObject after = TemperConfig.parse(Files.readString(file));
            helper.assertTrue(!TemperConfig.get(Settings.ANVILS_REFUSE_BOOKS), "the value under the former name should count");
            helper.assertTrue(!after.has("no_anvil_books") && !after.get("anvils_refuse_books").getAsBoolean(), "the file should have today's name");

            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "temper settings no_anvil_books true");
            after = TemperConfig.parse(Files.readString(file));
            helper.assertTrue(TemperConfig.get(Settings.ANVILS_REFUSE_BOOKS), "the command should take the former name");
            helper.assertTrue(!after.has("no_anvil_books") && after.get("anvils_refuse_books").getAsBoolean(), "and save under today's");
        } finally {
            Files.writeString(file, before);
            TemperConfig.reload();
        }
        helper.succeed();
    }

    @GameTest
    public void commandChangesASetting(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack();
        server.getCommands().performPrefixedCommand(source, "temper settings free_renames false");
        boolean changed = !TemperConfig.get(Settings.FREE_RENAMES);
        server.getCommands().performPrefixedCommand(source, "temper settings free_renames true");
        helper.assertTrue(changed && TemperConfig.get(Settings.FREE_RENAMES), "the command should switch the setting off and on");
        helper.succeed();
    }

    private static int unbreakingMaximumOnClient(GameTestHelper helper, Optional<Tag> sent) {
        var server = helper.getLevel().getServer();
        var entry = new RegistrySynchronization.PackedRegistryEntry(Enchantments.UNBREAKING.identifier(), sent);
        var data = new RegistryDataLoader.NetworkedRegistryData(List.of(entry), TagNetworkSerialization.NetworkPayload.EMPTY);
        List<HolderLookup.RegistryLookup<?>> context = server.registries().compositeAccess().registries()
                .filter(registry -> !registry.key().equals(Registries.ENCHANTMENT))
                .<HolderLookup.RegistryLookup<?>>map(RegistryAccess.RegistryEntry::value).toList();
        List<RegistryDataLoader.RegistryData<?>> wanted = RegistryDataLoader.SYNCHRONIZED_REGISTRIES.stream()
                .filter(registry -> registry.key().equals(Registries.ENCHANTMENT)).toList();
        return RegistryDataLoader.load(Map.of(Registries.ENCHANTMENT, data), server.getResourceManager(), context, wanted, Runnable::run).join()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING).value().getMaxLevel();
    }

    /** Clients read what they can from their own files, where they would find the game's own Unbreaking. */
    @GameTest
    public void clientsUseTheServersUnbreaking(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var known = server.getResourceManager().listPacks().flatMap(pack -> pack.knownPackInfo().stream()).collect(Collectors.toSet());
        Map<Identifier, Optional<Tag>> sent = new HashMap<>();
        RegistrySynchronization.packRegistries(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), server.registryAccess(), known,
                (registry, entries) -> {
                    if (registry.equals(Registries.ENCHANTMENT)) {
                        entries.forEach(entry -> sent.put(entry.id(), entry.data()));
                    }
                });
        helper.assertTrue(sent.get(Enchantments.SHARPNESS.identifier()).isEmpty(), "clients should read Sharpness from their own files");
        Optional<Tag> unbreaking = sent.get(Enchantments.UNBREAKING.identifier());
        helper.assertTrue(unbreaking.isPresent(), "clients should be sent the changed Unbreaking");
        boolean mendingChanged = sent.get(Enchantments.MENDING.identifier()).isPresent();
        helper.assertValueEqual(mendingChanged, TemperConfig.get(Settings.MENDING) == MendingMode.GROWS, "clients are sent a changed Mending");
        helper.assertValueEqual(unbreakingMaximumOnClient(helper, unbreaking), 5, "maximum of Unbreaking on a client");
        helper.assertValueEqual(unbreakingMaximumOnClient(helper, Optional.empty()), 3, "maximum on a client of a server that leaves it alone");
        helper.succeed();
    }

    @GameTest
    public void commandLeavesTheRestOfTheFileAlone(GameTestHelper helper) throws IOException {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("temper.json");
        String before = Files.readString(file);
        var server = helper.getLevel().getServer();
        try {
            JsonObject edited = TemperConfig.parse(before);
            JsonElement rules = JsonParser.parseString("[{\"item\": \"minecraft:mace\", \"material\": \"minecraft:stick\", \"units\": 900}]");
            edited.add("repair_overrides", rules);
            Files.writeString(file, edited.toString());
            TemperConfig.reload();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "temper settings pinnacle_base_cost 31");
            JsonObject after = TemperConfig.parse(Files.readString(file));
            helper.assertValueEqual(after.get("pinnacle_base_cost").getAsInt(), 31, "the changed setting in the file");
            helper.assertValueEqual(after.get("repair_overrides"), rules, "a list with a mistake in it");
        } finally {
            Files.writeString(file, before);
            TemperConfig.reload();
        }
        helper.succeed();
    }

    @GameTest
    public void noChestGivesAnEmptyEnchantedBook(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        var anyEnchantment = EnchantRandomlyFunction.randomEnchantment().build();
        Bench.with(Settings.MENDING, MendingMode.OFF, () -> {
            for (int i = 0; i < 1000; i++) {
                ItemStack book = anyEnchantment.apply(new ItemStack(Items.BOOK), new LootContext.Builder(params).create(Optional.empty()));
                helper.assertTrue(!EnchantmentHelper.getEnchantmentsForCrafting(book).isEmpty(), "found an enchanted book with nothing in it");
            }
        });
        helper.succeed();
    }
}
