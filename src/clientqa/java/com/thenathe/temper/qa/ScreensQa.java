package com.thenathe.temper.qa;

import com.mojang.blaze3d.platform.InputConstants;
import com.terraformersmc.modmenu.ModMenu;
import com.thenathe.temper.client.TemperSettings;
import com.thenathe.temper.client.settings.ValueSlider;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.network.TemperNetworking;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;

/** Descriptions, stars, the settings screen and the advancements. */
final class ScreensQa {
    private static final List<String> PAGES = List.of("Enchanting Table", "Levelling", "Durability", "Repairs", "Pinnacle", "New Behaviors",
            "New Enchantments", "Curses", "What Goes on What", "Loot and Trading", "Just for You", "Help");

    private final TemperQa qa;
    private final ClientGameTestContext context;

    ScreensQa(TemperQa qa, ClientGameTestContext context) {
        this.qa = qa;
        this.context = context;
    }

    private void size(int width, int height, int guiScale) {
        context.getInput().resizeWindow(width, height);
        context.runOnClient(client -> {
            client.options.guiScale().set(guiScale);
            client.resizeGui();
        });
        context.waitTicks(5);
    }

    private void openInventory() {
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
    }

    void lookInWorld() {
        qa.command("gamemode survival @a");
        qa.command("difficulty peaceful");
        qa.command("time set noon");
        tooltips();
        table();
        clearSight();
        advancements();
        settings();
        settingsKey();
        stars();
        particles();
    }

    private void tooltips() {
        String progress = "temper:progress={points:{\"minecraft:sharpness\":300,\"minecraft:unbreaking\":500}}";
        qa.give("hotbar.0", "diamond_sword[enchantments={sharpness:3,looting:3,unbreaking:2,mending:1}," + progress + "]");
        qa.give("hotbar.1", "netherite_sword[enchantments={sharpness:6,looting:4,sweeping_edge:3,unbreaking:5}]");
        qa.give("hotbar.2", "mace[enchantments={sharpness:5,wind_burst:3,unbreaking:3}]");
        qa.give("hotbar.3", "diamond_chestplate[enchantments={protection:4,thorns:3,\"temper:weight\":1,binding_curse:1}]");
        qa.give("hotbar.4", "enchanted_book[stored_enchantments={frost_walker:1}]");
        qa.give("hotbar.5", "bow[enchantments={infinity:2,flame:1,punch:2,multishot:1}]");
        qa.give("hotbar.6", "elytra[enchantments={\"temper:swiftness\":2,\"temper:cushion\":1}]");
        String[] names = {"sword", "butcher", "mace", "chestplate", "book", "bow", "elytra"};
        openInventory();
        for (int i = 0; i < names.length; i++) {
            qa.hover(qa.slotOf(i), 176, 166);
            List<String> hidden = qa.tooltip(qa.slotOf(i));
            qa.shot("s1-" + names[i] + "-plain");
            context.getInput().holdKey(InputConstants.KEY_LALT);
            context.waitTicks(2);
            List<String> shown = qa.tooltip(qa.slotOf(i));
            qa.shot("s1-" + names[i] + "-described");
            context.getInput().releaseKey(InputConstants.KEY_LALT);
            qa.check("the key shows descriptions on the " + names[i], shown.size() > hidden.size() || names[i].equals("book"), shown);
            if (names[i].equals("mace") || names[i].equals("butcher")) {
                qa.check("the " + names[i] + " says its real name with the description only",
                        hidden.stream().noneMatch(line -> line.contains("(Sharpness V)"))
                                && shown.stream().filter(line -> line.contains("(Sharpness V)")).count() == 1, shown);
            }
        }
        context.getInput().holdKey(InputConstants.KEY_LALT);
        context.getInput().holdKey(InputConstants.KEY_LCONTROL);
        qa.hover(qa.slotOf(0), 176, 166);
        qa.shot("s1-sword-both-keys");
        size(640, 480, 2);
        for (int i : new int[] {0, 1, 5}) {
            qa.hover(qa.slotOf(i), 176, 166);
            qa.shot("s1-small-" + names[i]);
        }
        size(1000, 640, 1);
        qa.hover(qa.slotOf(1), 176, 166);
        qa.shot("s1-scale1-butcher");
        size(1000, 640, 2);
        context.getInput().releaseKey(InputConstants.KEY_LALT);
        context.getInput().releaseKey(InputConstants.KEY_LCONTROL);
        qa.close();
    }

    private void table() {
        BlockPos table = context.computeOnClient(client -> client.player.blockPosition()).offset(0, 0, 2);
        qa.command("setblock " + TemperQa.at(table) + " enchanting_table");
        qa.give("hotbar.0", "mace[enchantments={density:5}]");
        qa.give("hotbar.1", "lapis_lazuli 5");
        qa.use(table);
        qa.move(0, 0);
        qa.move(1, 1);
        qa.pointAt("Density");
        qa.shot("s2-table-plain");
        context.getInput().holdKey(InputConstants.KEY_LALT);
        context.waitTicks(3);
        qa.shot("s2-table-described");
        context.getInput().releaseKey(InputConstants.KEY_LALT);
        qa.close();
        qa.give("hotbar.0", "mace");
        qa.use(table);
        qa.move(0, 0);
        qa.pointAt("Blunted");
        qa.shot("s2-table-blunted");
        qa.close();
        qa.command("setblock " + TemperQa.at(table) + " air");
    }

    private void clearSight() {
        BlockPos feet = context.computeOnClient(client -> client.player.blockPosition());
        qa.give("armor.head", "netherite_helmet[enchantments={respiration:4}]");
        qa.command("fill " + TemperQa.at(feet.offset(-1, 0, -1)) + " " + TemperQa.at(feet.offset(1, 2, 1)) + " glass");
        qa.command("fill " + TemperQa.at(feet) + " " + TemperQa.at(feet.above()) + " water");
        context.waitTicks(30);
        openInventory();
        boolean sees = context.computeOnClient(client -> client.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION));
        qa.check("Respiration gives sight under water", sees, sees);
        qa.shot("s3-clear-sight-hidden");
        qa.command("effect give @p night_vision 60");
        context.waitTicks(5);
        qa.shot("s3-potion-shown");
        qa.close();
        qa.command("effect clear @p");
        qa.command("fill " + TemperQa.at(feet.offset(-1, 0, -1)) + " " + TemperQa.at(feet.offset(1, 2, 1)) + " air");
        qa.give("armor.head", "air");
    }

    private void advancements() {
        context.runOnClient(client -> client.gui.setScreen(new AdvancementsScreen(client.player.connection.getAdvancements(), null)));
        context.waitTicks(5);
        openTab();
        qa.shot("s4-advancements-start");
        qa.command("advancement grant @p from temper:root");
        openTab();
        qa.shot("s4-advancements-all");
        for (int i = 1; i <= 3; i++) {
            scroll(0, -6);
            qa.shot("s4-advancements-down-" + i);
        }
        scroll(-6, 0);
        qa.shot("s4-advancements-right");
        qa.command("advancement revoke @p from temper:root");
        qa.close();
    }

    private void scroll(double sideways, double down) {
        context.runOnClient(client -> client.gui.screen().mouseScrolled(client.gui.screen().width / 2.0, client.gui.screen().height / 2.0, sideways, down));
        context.waitTicks(5);
    }

    private void openTab() {
        context.runOnClient(client -> client.player.connection.getAdvancements().setSelectedTab(client.player.connection.getAdvancements()
                .get(net.minecraft.resources.Identifier.fromNamespaceAndPath("temper", "root")), true));
        context.waitTicks(10);
    }

    private void openSettings() {
        context.runOnClient(client -> client.gui.setScreen(TemperSettings.create(null)));
        context.waitTicks(5);
    }

    private AbstractWidget widget(String label) {
        return context.computeOnClient(client -> client.gui.screen().children().stream()
                .filter(child -> child instanceof AbstractWidget widget && widget.isVisible() && widget.getMessage().getString().equals(label))
                .map(AbstractWidget.class::cast).findFirst().orElseThrow(() -> new AssertionError("nothing says " + label)));
    }

    private void point(String label) {
        AbstractWidget widget = widget(label);
        double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
        context.getInput().setCursorPos((widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale);
        context.waitTicks(3);
    }

    private void click(String label) {
        point(label);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    /** Searches for a setting, so that its row is the first one. */
    private AbstractWidget find(String setting) {
        search(setting);
        return widget(setting);
    }

    private void search(String setting) {
        context.runOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .findFirst().orElseThrow().setValue(setting));
        context.waitTicks(3);
    }

    private void toggle(String setting) {
        find(setting);
        click(setting);
    }

    private void pages(String prefix, List<String> pages) {
        for (int i = 0; i < pages.size(); i++) {
            showPageButton(pages.get(i));
            click(pages.get(i));
            // Onto the first row, so that the description has something to say.
            context.runOnClient(client -> client.gui.screen().setFocused(null));
            context.getInput().setCursorPos(context.computeOnClient(client -> client.getWindow().getScreenWidth()) * 0.45, 150);
            context.waitTicks(2);
            qa.shot(prefix + "-" + (i + 1));
        }
    }

    private boolean isShown(String label) {
        return context.computeOnClient(client -> client.gui.screen().children().stream()
                .anyMatch(child -> child instanceof AbstractWidget widget && widget.isVisible() && widget.getMessage().getString().equals(label)));
    }

    /** On a small screen the list of pages scrolls. */
    private void showPageButton(String page) {
        for (int direction : new int[] {1, -1}) {
            for (int turn = 0; turn < PAGES.size() && !isShown(page); turn++) {
                context.runOnClient(client -> client.gui.screen().mouseScrolled(30, 80, 0, direction));
                context.waitTicks(1);
            }
        }
    }

    private void settings() {
        openSettings();
        pages("s5-house", PAGES);
        toggle("Salvage in a Stonecutter");
        qa.check("nothing changes before the screen closes", TemperConfig.get(Settings.SALVAGE), "");
        click("Done");
        context.waitTicks(10);
        qa.check("the screen changes a setting", !TemperConfig.get(Settings.SALVAGE), TemperConfig.saved().describe(Settings.SALVAGE));
        qa.shot("s5-chat");
        openSettings();
        toggle("Unbreaking up to V");
        qa.shot("s5-waiting");
        toggle("Unbreaking up to V");
        size(640, 480, 2);
        pages("s6-small", PAGES);
        search("Loyalty Returns from the Void");
        context.getInput().setCursorPos(260, 110);
        context.waitTicks(3);
        qa.shot("s6-small-long-name");
        search("Fire Protection: Safe in Lava");
        context.waitTicks(3);
        qa.shot("s6-small-longest-name");
        showPageButton("Enchanting Table");
        click("Enchanting Table");
        qa.shot("s6-small-page-name");
        size(1000, 640, 1);
        pages("s6-scale1", List.of("Pinnacle", "Just for You"));
        size(1000, 640, 2);
        click("Look: House");
        pages("s7-minecraft", List.of("Enchanting Table", "Durability", "Pinnacle", "Just for You"));
        size(640, 480, 2);
        pages("s7-minecraft-small", List.of("Durability"));
        size(1000, 640, 2);
        click("Look: Minecraft");
        click("Done");
        qa.command("temper settings salvage true");
    }

    private void bindSettingsKey() {
        context.runOnClient(client -> {
            for (KeyMapping key : client.options.keyMappings) {
                if (key.getName().equals("key.temper.settings")) {
                    key.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_SEMICOLON));
                }
            }
            KeyMapping.resetMapping();
        });
    }

    private void settingsKey() {
        bindSettingsKey();
        context.getInput().pressKey(InputConstants.KEY_SEMICOLON);
        context.waitTicks(5);
        qa.check("the key opens the settings in a world", qa.screenName().equals("KitSettingsScreen"), qa.screenName());
        search("How Well It Repairs");
        ValueSlider slider = context.computeOnClient(client -> client.gui.screen().children().stream().filter(ValueSlider.class::isInstance)
                .map(ValueSlider.class::cast).findFirst().orElseThrow());
        for (int percent : new int[] {0, 30, 45, 50, 55, 70, 100}) {
            double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
            context.getInput().setCursorPos((slider.getX() + 4 + (slider.getWidth() - 8) * percent / 100.0) * scale, (slider.getY() + 5) * scale);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            qa.shot("s10-slider-" + percent);
        }
        context.runOnClient(client -> client.gui.screen().onClose());
        context.waitTicks(5);
        qa.command("temper settings field_repair_percent 50");
    }

    private void stars() {
        qa.give("hotbar.0", "diamond_chestplate[enchantments={projectile_protection:4},"
                + "temper:resting_enchantments={levels:{\"minecraft:blast_protection\":4,\"minecraft:fire_protection\":4}}]");
        qa.give("hotbar.1", "diamond_sword[enchantments={bane_of_arthropods:5,sweeping_edge:3},"
                + "temper:resting_enchantments={levels:{\"minecraft:smite\":5}}]");
        qa.give("hotbar.2", "diamond_chestplate[enchantments={protection:4},temper:resting_enchantments={levels:{\"minecraft:projectile_protection\":4}}]");
        qa.command("temper settings swappable_enchantments true");
        openInventory();
        for (int i = 0; i < 3; i++) {
            qa.hover(qa.slotOf(i), 176, 166);
            qa.shot("s11-stars-" + i);
        }
        qa.close();
    }

    private void particles() {
        context.runOnClient(client -> {
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            client.player.getInventory().setSelectedSlot(0);
        });
        qa.command("time set midnight");
        qa.command("effect give @p night_vision 120 0 true");
        qa.give("hotbar.0", "diamond_pickaxe[enchantments={fortune:1,efficiency:4},temper:progress={points:{\"minecraft:efficiency\":99999}}]");
        wear("s12-particles-level-up");
        qa.give("hotbar.0", "diamond_pickaxe[enchantments={efficiency:4,fortune:3,unbreaking:5},temper:progress={points:{\"minecraft:efficiency\":99999}}]");
        wear("s12-particles-ready");
        qa.give("hotbar.0", "diamond_pickaxe[damage=1000]");
        qa.give("weapon.offhand", "temper:field_repair_kit");
        qa.give("hotbar.5", "diamond 3");
        context.waitTicks(40);
        clearView();
        context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.OFF_HAND));
        context.waitTicks(3);
        context.takeScreenshot("s12-particles-repair");
        context.waitTicks(4);
        context.takeScreenshot("s12-particles-repair-later");
        qa.check("the kit repaired it", context.computeOnClient(client -> client.player.getMainHandItem().getDamageValue()) < 1000, "");
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        qa.command("time set noon");
        qa.command("clear @p");
    }

    private void clearView() {
        context.runOnClient(client -> {
            client.gui.hud.getChat().clearMessages(false);
            client.gui.toastManager().clear();
        });
    }

    /** Uses the held item up by one point. */
    private void wear(String picture) {
        context.waitTicks(40);
        clearView();
        qa.onServer(player -> player.getMainHandItem().hurtAndBreak(1, player, EquipmentSlot.MAINHAND));
        context.waitTicks(3);
        context.takeScreenshot(picture);
        context.waitTicks(4);
        context.takeScreenshot(picture + "-later");
    }

    private void throughModMenu() {
        context.runOnClient(client -> client.gui.setScreen(ModMenu.getConfigScreen("temper", client.gui.screen())));
        context.waitTicks(5);
        qa.check("Mod Menu opens the settings", qa.screenName().equals("KitSettingsScreen"), qa.screenName());
        click("Done");
    }

    void lookOutsideAndOnServer() {
        context.waitTicks(20);
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            throughModMenu();
        }
        bindSettingsKey();
        context.getInput().pressKey(InputConstants.KEY_SEMICOLON);
        context.waitTicks(5);
        qa.check("the key opens the settings on the title screen", qa.screenName().equals("KitSettingsScreen"), qa.screenName());
        pages("s8-title", List.of("Enchanting Table"));
        toggle("Enchantments Have Places");
        click("Done");
        qa.check("with no world open a change applies at once", !TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES), "");
        context.runOnClient(client -> client.gui.setScreen(TemperSettings.create(client.gui.screen())));
        context.waitTicks(5);
        toggle("Enchantments Have Places");
        click("Done");

        try (TestDedicatedServerContext server = context.worldBuilder().createServer(); TestDedicatedServerConnection connection = server.connect()) {
            connection.waitForChunksDownload();
            context.waitTicks(40);
            openSettings();
            pages("s9-server-guest", List.of("Durability", "Repairs", "Pinnacle", "Just for You"));
            qa.check("a guest's switches are locked", !find("Salvage in a Stonecutter").active, "");
            click("Done");
            context.runOnClient(client -> ClientPlayNetworking.send(new TemperNetworking.ChangeSettingsPayload("{\"salvage\": false}")));
            context.waitTicks(10);
            qa.check("a guest can't change the server's settings", server.computeOnServer(running -> TemperConfig.saved().get(Settings.SALVAGE)), "");
            server.runCommand("op @p");
            context.waitTicks(10);
            openSettings();
            toggle("Salvage in a Stonecutter");
            click("Done");
            context.waitTicks(10);
            qa.check("an operator can", !server.computeOnServer(running -> TemperConfig.saved().get(Settings.SALVAGE)), "");
            qa.shot("s9-server-operator");
            openSettings();
            toggle("Salvage in a Stonecutter");
            server.runCommand("deop @p");
            context.waitTicks(10);
            click("Done");
            context.waitTicks(10);
            qa.check("someone who lost the right meanwhile can't", !server.computeOnServer(running -> TemperConfig.saved().get(Settings.SALVAGE)), "");
            qa.shot("s9-server-refused");
            server.runCommand("temper settings salvage true");
        }
    }
}
