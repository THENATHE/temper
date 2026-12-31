package com.thenathe.temper.gametest;

import com.thenathe.temper.command.TemperCommand;
import com.thenathe.temper.config.SettingChanges;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.network.TemperNetworking;
import com.thenathe.temper.network.TemperNetworking.ChangeSettingsPayload;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.NameAndId;

/** Changes that a player's settings screen asks the server for. */
public class SettingChangeGameTests {
    private static void ask(Bench bench, String json) {
        TemperNetworking.changeSettings(bench.player, new ChangeSettingsPayload(json));
    }

    /** What these settings were goes back into the file as well. */
    private static void restore(SettingValues before) {
        TemperConfig.changeAll(before, List.of(Settings.SALVAGE, Settings.ENCHANTMENTS_HAVE_PLACES));
        TemperConfig.use(before);
    }

    @GameTest
    public void onlyThoseWhoMayUseTheCommandChangeSettings(GameTestHelper helper) {
        SettingValues before = TemperConfig.values();
        try (Bench bench = new Bench(helper)) {
            var players = helper.getLevel().getServer().getPlayerList();
            var profile = new NameAndId(bench.player.getGameProfile());
            players.deop(profile);
            bench.isTrue(!SettingChanges.mayChange(bench.player), "a guest shouldn't be allowed to");
            ask(bench, "{\"salvage\": false}");
            bench.isTrue(TemperConfig.get(Settings.SALVAGE), "a guest's change shouldn't count");

            players.op(profile, Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
            bench.isTrue(SettingChanges.mayChange(bench.player), "an operator should be allowed to");
            bench.isTrue(TemperCommand.REQUIREMENT.test(bench.player.createCommandSourceStack()), "and to use the command");
            ask(bench, "{\"salvage\": false, \"from_a_newer_version\": 3}");
            bench.isTrue(!TemperConfig.get(Settings.SALVAGE), "an operator's change should count at once");
            players.deop(profile);
        } finally {
            restore(before);
        }
        helper.succeed();
    }

    @GameTest
    public void changesAreSavedAllOrNone(GameTestHelper helper) throws IOException {
        SettingValues before = TemperConfig.values();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("temper.json");
        try (Bench bench = new Bench(helper)) {
            var players = helper.getLevel().getServer().getPlayerList();
            var profile = new NameAndId(bench.player.getGameProfile());
            players.op(profile, Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
            ask(bench, "{\"salvage\": false, \"enchantments_have_places\": \"maybe\"}");
            ask(bench, "not even an object");
            bench.isTrue(TemperConfig.get(Settings.SALVAGE), "nothing should change if one of the values makes no sense");

            ask(bench, "{\"salvage\": false, \"enchantments_have_places\": false}");
            String saved = Files.readString(file);
            bench.isTrue(saved.contains("\"salvage\": false") && saved.contains("\"enchantments_have_places\": false"), "both should be in the file");
            bench.isTrue(TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES) && TemperConfig.isWaiting(Settings.ENCHANTMENTS_HAVE_PLACES),
                    "loot should wait for the next time the world loads");
            players.deop(profile);
        } finally {
            restore(before);
        }
        helper.succeed();
    }
}
