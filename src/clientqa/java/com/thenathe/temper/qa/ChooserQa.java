package com.thenathe.temper.qa;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.client.TemperSettings;
import com.thenathe.temper.client.wheel.ChooserMenuScreen;
import com.thenathe.temper.client.wheel.ChooserOption;
import com.thenathe.temper.client.wheel.ChooserScreen;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** What the swap key opens, what the tooltips say about inactive enchantments, and the settings screen's description bar. */
final class ChooserQa {
    private static final String TOOL = "diamond_pickaxe[enchantments={efficiency:3,fortune:2,unbreaking:3}]";
    private static final String CROWDED = "netherite_sword[enchantments={sharpness:5,sweeping_edge:2,unbreaking:3,mending:1,knockback:2,"
            + "fire_aspect:2,vanishing_curse:1,\"temper:brittle\":1},temper:resting_enchantments={levels:{\"minecraft:smite\":3,"
            + "\"minecraft:bane_of_arthropods\":4,\"temper:frost\":1,\"minecraft:looting\":3},switched_off:[\"minecraft:looting\",\"temper:frost\"]}]";
    private static final String RIVALS = "netherite_sword[enchantments={sharpness:6,looting:3,unbreaking:3,mending:1,knockback:2,fire_aspect:3},"
            + "temper:resting_enchantments={levels:{\"minecraft:smite\":3,\"minecraft:bane_of_arthropods\":4,\"temper:frost\":2}}]";
    private static final int TAP_IS_OVER = 10;

    private final TemperQa qa;
    private final ClientGameTestContext context;

    ChooserQa(TemperQa qa, ClientGameTestContext context) {
        this.qa = qa;
        this.context = context;
    }

    void look() {
        qa.command("gamemode survival @a");
        qa.command("difficulty peaceful");
        qa.command("time set noon");
        inHand();
        crowded();
        rivals();
        menu();
        swappingOnly();
        inInventory();
        if (FabricLoader.getInstance().isModLoaded("vanilla_plus_features")) {
            joinedElytra();
        }
        if (FabricLoader.getInstance().isModLoaded("hotkey-wheel") || FabricLoader.getInstance().isModLoaded("hotkey_wheel")) {
            throughHotkeyWheel();
            menuThroughHotkeyWheel();
            otherKeysThroughHotkeyWheel();
        }
        rainbow();
        tooltips();
        settings();
    }

    /** Two pictures of the same name a moment apart, so that they show the colours moving. */
    private void twice(String picture) {
        qa.shot(picture + "-1");
        context.waitTicks(20);
        qa.shot(picture + "-2");
    }

    private String nameColors(int slot) {
        return context.computeOnClient(client -> {
            Component name = client.player.getInventory().getItem(slot).getStyledHoverName();
            return Stream.concat(Stream.of(name), name.getSiblings().stream()).map(part -> part.getStyle().getColor())
                    .filter(Objects::nonNull).map(Object::toString).distinct().toList().toString();
        });
    }

    private void rainbow() {
        String complete = "sharpness:6,looting:3,sweeping_edge:3,fire_aspect:2,knockback:2,unbreaking:5,mending:1";
        qa.command("temper settings pinnacle_per_item 1");
        qa.command("clear @p");
        qa.give("hotbar.0", "netherite_sword[enchantments={" + complete + "}]");
        qa.give("hotbar.1", "netherite_sword[enchantments={" + complete.replace("looting:3", "looting:2") + "}]");
        qa.give("hotbar.2", "netherite_sword[enchantments={" + complete + ",vanishing_curse:1}]");
        qa.give("hotbar.3", "netherite_sword[enchantments={" + complete + "},custom_name={text:\"Dawn, Breaker of Very Long Nights\"}]");
        context.waitTicks(5);
        qa.check("a complete item has many colours", nameColors(0).split(",").length > 8, nameColors(0));
        qa.check("a nearly complete one has one", nameColors(1).equals("[light_purple]"), nameColors(1));
        qa.check("a cursed one is red", nameColors(2).equals("[red]"), nameColors(2));
        for (int slot = 0; slot < 4; slot++) {
            int selected = slot;
            // From an empty hand, because the game doesn't show the same name again, and without the chat, which would cover it.
            context.runOnClient(client -> client.player.getInventory().setSelectedSlot(8));
            context.waitTicks(3);
            context.runOnClient(client -> {
                client.gui.hud.getChat().clearMessages(true);
                client.player.getInventory().setSelectedSlot(selected);
            });
            context.waitTicks(3);
            twice("c9" + slot + "-hotbar");
        }
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        for (int slot = 0; slot < 4; slot++) {
            qa.hover(qa.slotOf(slot), 176, 166);
            twice("c9" + slot + "-tooltip");
        }
        qa.close();
        qa.command("temper settings pinnacle_per_item 0");
        context.waitTicks(3);
        qa.check("without a limit there is more to raise", nameColors(0).equals("[light_purple]"), nameColors(0));
        qa.command("temper settings pinnacle_per_item 1");
        qa.command("temper settings pinnacle_names_rainbow false");
        context.waitTicks(3);
        qa.check("the setting switches it off", nameColors(0).equals("[light_purple]"), nameColors(0));
        qa.command("temper settings pinnacle_names_rainbow true");
        qa.command("temper settings pinnacle_per_item 0");
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
    }

    private void size(int width, int height, int guiScale) {
        context.getInput().resizeWindow(width, height);
        context.runOnClient(client -> {
            client.options.guiScale().set(guiScale);
            client.resizeGui();
        });
        context.waitTicks(5);
    }

    private boolean isOff(int inventoryIndex, String enchantment) {
        return resting(inventoryIndex).isSwitchedOff(key(enchantment));
    }

    private RestingEnchantments resting(int inventoryIndex) {
        context.waitTicks(5);
        return context.computeOnClient(client -> RestingEnchantments.on(client.player.getInventory().getItem(inventoryIndex)));
    }

    private static ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key(String enchantment) {
        return ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(enchantment));
    }

    private int field(Object screen, String name) {
        try {
            var field = screen.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(screen);
        } catch (ReflectiveOperationException problem) {
            throw new AssertionError(problem);
        }
    }

    private void point(int slot, int count) {
        double[] position = context.computeOnClient(client -> {
            Screen screen = client.gui.screen();
            double angle = slot * Math.PI * 2 / count - Math.PI / 2;
            double distance = field(screen, "radius") * 0.7;
            double scale = client.getWindow().getGuiScale();
            return new double[] {(field(screen, "centerX") + Math.cos(angle) * distance) * scale, (field(screen, "centerY") + Math.sin(angle) * distance) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(2);
    }

    private void hold() {
        context.getInput().holdKey(InputConstants.KEY_Y);
        context.waitTicks(TAP_IS_OVER);
    }

    private void letGo() {
        context.getInput().releaseKey(InputConstants.KEY_Y);
        context.waitTicks(3);
    }

    private boolean isOpen() {
        return context.computeOnClient(client -> client.gui.screen() instanceof ChooserScreen);
    }

    private void inHand() {
        qa.give("hotbar.0", TOOL);
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(3);
        hold();
        qa.check("holding the key opens the wheel", isOpen(), qa.screenName());
        qa.shot("c01-wheel-hand");
        point(1, 3);
        qa.shot("c02-wheel-hand-pointing");
        letGo();
        List<String> tooltip = context.computeOnClient(client -> Screen.getTooltipFromItem(client, client.player.getMainHandItem()).stream()
                .map(Component::getString).toList());
        qa.check("letting go switches one off", !resting(0).switchedOff().isEmpty() && !isOpen(), tooltip);
        qa.check("the tooltip says so", tooltip.stream().anyMatch(line -> line.contains("(switched off)")), tooltip);
        qa.shot("c03-switched-off");

        hold();
        point(1, 3);
        qa.shot("c04-wheel-hand-one-off");
        letGo();
        qa.check("doing it again switches it on", resting(0).levels().isEmpty(), resting(0));

        hold();
        letGo();
        qa.check("letting go in the middle cancels", !isOpen() && resting(0).levels().isEmpty(), qa.screenName());

        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(4);
        qa.check("after a tap it stays open", isOpen(), qa.screenName());
        qa.shot("c05-wheel-tapped");
        point(0, 3);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        qa.check("and a click chooses", !isOpen() && resting(0).switchedOff().size() == 1, resting(0));

        // The game repeats a held key.
        hold();
        point(1, 3);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(20);
        qa.check("it doesn't open again while the key is still held", !isOpen(), qa.screenName());
        letGo();
    }

    private void crowded() {
        qa.give("hotbar.0", CROWDED);
        context.waitTicks(3);
        hold();
        qa.shot("c10-crowded-wheel");
        point(4, 12);
        qa.shot("c11-crowded-pointing");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        letGo();
        size(640, 480, 2);
        hold();
        point(2, 12);
        qa.shot("c14-crowded-small");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        letGo();
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(4);
        point(9, 12);
        qa.shot("c16-crowded-small-tapped");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
        size(1000, 640, 1);
        hold();
        point(7, 12);
        qa.shot("c17-crowded-scale1");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        letGo();
        size(1000, 640, 2);
        hold();
        int curse = context.computeOnClient(client -> com.thenathe.temper.swapping.EnchantmentSwaps.rivalsTogether(
                com.thenathe.temper.swapping.EnchantmentSwaps.entries(client.player.getMainHandItem(), client.player.registryAccess())).stream()
                .map(entry -> entry.enchantment().is(net.minecraft.tags.EnchantmentTags.CURSE)).toList().indexOf(true));
        RestingEnchantments before = resting(0);
        point(curse, 12);
        qa.shot("c18-curse");
        letGo();
        qa.check("a curse stays", resting(0).equals(before), resting(0));
    }

    @SuppressWarnings("unchecked")
    private List<ChooserOption> options() {
        return context.computeOnClient(client -> {
            try {
                var field = ChooserScreen.class.getSuperclass().getDeclaredField("options");
                field.setAccessible(true);
                return (List<ChooserOption>) field.get(client.gui.screen());
            } catch (ReflectiveOperationException problem) {
                throw new AssertionError(problem);
            }
        });
    }

    private static int indexOf(List<ChooserOption> options, String name) {
        return options.stream().map(option -> option.name().getString()).toList().indexOf(name);
    }

    private static List<String> rivalsOf(List<ChooserOption> options, String name) {
        return options.get(indexOf(options, name)).rivals().stream().sorted().map(index -> options.get(index).name().getString()).toList();
    }

    /** Pictures of the wheel with the pointer on each of these. */
    private void pictures(String name, String... pointedAt) {
        hold();
        List<ChooserOption> options = options();
        for (int i = 0; i < pointedAt.length; i++) {
            point(indexOf(options, pointedAt[i]), options.size());
            qa.shot(name + "-wheel-" + (i + 1));
        }
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        letGo();
    }

    private void rivals() {
        qa.command("temper settings swappable_enchantments true");
        qa.give("hotbar.0", RIVALS);
        context.waitTicks(3);
        hold();
        List<ChooserOption> options = options();
        List<String> names = options.stream().map(option -> option.name().getString()).toList();
        String sharpness = names.stream().filter(name -> !name.contains(" ")).filter(name -> !name.equals("Mending")).findFirst().orElse("Sharpness VI");
        List<String> damage = List.of(sharpness, "Smite III", "Bane of Arthropods IV");
        List<Integer> places = damage.stream().map(names::indexOf).toList();
        qa.check("the damage enchantments are side by side", places.equals(List.of(places.getFirst(), places.getFirst() + 1, places.getFirst() + 2)), names);
        qa.check("so are Frost and Fire Aspect", Math.abs(names.indexOf("Frost II") - names.indexOf("Fire Aspect III")) == 1, names);
        qa.check("Smite turns the other two red", rivalsOf(options, "Smite III").equals(List.of(sharpness, "Bane of Arthropods IV")), rivalsOf(options, "Smite III"));
        qa.check("Mending turns nothing red", rivalsOf(options, "Mending").isEmpty(), rivalsOf(options, "Mending"));
        qa.check("every enchantment says what it does", options.stream().noneMatch(option -> option.description().isEmpty()),
                options.stream().map(option -> option.description().stream().map(Component::getString).toList()).toList());
        RestingEnchantments before = resting(0);
        point(names.indexOf("Unbreaking III"), names.size());
        letGo();
        qa.check("Unbreaking stays on", resting(0).equals(before) && !isOpen(), resting(0));

        String[] pointedAt = {"Smite III", sharpness, "Frost II", "Fire Aspect III", "Mending"};
        pictures("c1a-rivals", pointedAt);
        size(640, 480, 2);
        pictures("c1b-rivals-small", pointedAt);
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        qa.hover(qa.slotOf(0), 176, 166);
        pictures("c1c-rivals-inventory-small", "Smite III", "Fire Aspect III");
        qa.close();
        size(1000, 640, 2);

        hold();
        point(names.indexOf("Smite III"), names.size());
        letGo();
        qa.check("Smite takes the place of Sharpness", resting(0).has(key("sharpness")) && !resting(0).has(key("smite")), resting(0));

        qa.give("hotbar.0", "diamond_sword[enchantments={looting:2},temper:resting_enchantments={levels:{\"minecraft:unbreaking\":3},"
                + "switched_off:[\"minecraft:unbreaking\"]}]");
        context.waitTicks(3);
        hold();
        options = options();
        point(indexOf(options, "Unbreaking III"), options.size());
        qa.shot("c1d-off-since-before");
        letGo();
        qa.check("Unbreaking that was off from before can go on", resting(0).levels().isEmpty(), resting(0));
        hold();
        qa.check("with nothing left to change the key opens nothing", !isOpen(), qa.screenName());
        letGo();

        qa.give("hotbar.0", "mace[enchantments={density:5,wind_burst:3},temper:resting_enchantments={levels:{\"minecraft:sharpness\":3,"
                + "\"minecraft:breach\":2,\"minecraft:smite\":1}}]");
        context.waitTicks(3);
        size(640, 480, 2);
        pictures("c1e-mace-small", "Blunted III", "Density V");
        qa.give("hotbar.0", "trident[enchantments={loyalty:3,channeling:1,impaling:5,unbreaking:3},"
                + "temper:resting_enchantments={levels:{\"minecraft:riptide\":3}}]");
        context.waitTicks(3);
        pictures("c1f-trident-small", "Riptide III", "Loyalty III");
        size(1000, 640, 2);
    }

    private boolean isMenu() {
        return context.computeOnClient(client -> client.gui.screen() instanceof ChooserMenuScreen);
    }

    private static Stream<GuiEventListener> widgets(GuiEventListener widget) {
        return Stream.concat(Stream.of(widget), widget instanceof ContainerEventHandler container
                ? container.children().stream().flatMap(ChooserQa::widgets) : Stream.empty());
    }

    private static List<AbstractWidget> rows(Screen screen) {
        return widgets(screen).filter(widget -> widget.getClass().getSimpleName().equals("Row")).map(AbstractWidget.class::cast).toList();
    }

    private List<String> labels() {
        return context.computeOnClient(client -> rows(client.gui.screen()).stream()
                .map(row -> row.getMessage().getString() + (row.active ? "" : " (inactive)")).toList());
    }

    /** Scrolls to a button of the menu, counted from 0 through both sections, and points at it. */
    private void pointAtRow(int number) {
        double[] position = context.computeOnClient(client -> {
            AbstractWidget row = rows(client.gui.screen()).get(number);
            AbstractScrollArea area = widgets(client.gui.screen()).filter(AbstractScrollArea.class::isInstance).map(AbstractScrollArea.class::cast)
                    .findFirst().orElseThrow();
            if (row.getY() < area.getY() || row.getBottom() > area.getBottom()) {
                area.setScrollAmount(area.scrollAmount() + row.getY() - area.getY() - area.getHeight() / 2.0);
            }
            double scale = client.getWindow().getGuiScale();
            return new double[] {(row.getX() + row.getWidth() / 2.0) * scale, (row.getY() + row.getHeight() / 2.0) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(2);
    }

    private void openMenu() {
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(4);
    }

    private void menuPictures(String name) {
        openMenu();
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(2);
        qa.shot(name);
        int count = labels().size();
        for (int i = 0; i < count; i++) {
            pointAtRow(i);
            qa.shot(name + "-row-" + (i + 1));
        }
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(3);
    }

    private void menu() {
        choose("Swap Key Opens", "Menu");
        qa.command("temper settings swappable_enchantments true");
        qa.give("hotbar.0", RIVALS);
        context.waitTicks(3);
        openMenu();
        List<String> labels = labels();
        qa.check("the key opens the menu", isMenu(), qa.screenName());
        qa.check("the menu has both sections", labels.equals(List.of("1: Butcher (inactive)", "2: Smite III", "3: Bane of Arthropods IV",
                "4: Fire Aspect III (inactive)", "5: Frost II", "6: Fire Aspect III", "7: Knockback II")), labels);
        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(3);
        qa.check("no other key gets through the menu", isMenu(), qa.screenName());
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(3);
        qa.check("the swap key closes it", qa.screenName().equals("none"), qa.screenName());

        menuPictures("m1-menu");
        size(640, 480, 2);
        menuPictures("m2-menu-small");
        qa.give("hotbar.0", CROWDED);
        context.waitTicks(3);
        menuPictures("m3-menu-crowded-small");
        size(1000, 640, 2);

        qa.give("hotbar.0", RIVALS);
        context.waitTicks(3);
        openMenu();
        pointAtRow(1);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        qa.check("a click swaps", qa.screenName().equals("none") && resting(0).has(key("sharpness")) && !resting(0).has(key("smite")), resting(0));
        openMenu();
        context.getInput().pressKey(InputConstants.KEY_7);
        context.waitTicks(3);
        qa.check("a number toggles", qa.screenName().equals("none") && isOff(0, "knockback"), resting(0));
        openMenu();
        qa.shot("m4-menu-one-off");
        context.getInput().pressKey(InputConstants.KEY_7);
        context.waitTicks(3);
        qa.check("and toggles back", !resting(0).has(key("knockback")), resting(0));
        openMenu();
        RestingEnchantments before = resting(0);
        context.getInput().pressKey(InputConstants.KEY_2);
        context.waitTicks(3);
        qa.check("the number of the active one does nothing", isMenu() && resting(0).equals(before), qa.screenName());
        click("Cancel");
        qa.check("Cancel closes it", qa.screenName().equals("none"), qa.screenName());

        qa.give("hotbar.0", "diamond_sword[enchantments={looting:2},temper:resting_enchantments={levels:{\"minecraft:unbreaking\":3},"
                + "switched_off:[\"minecraft:unbreaking\"]}]");
        context.waitTicks(3);
        openMenu();
        qa.check("only what was off before is there to toggle", labels().equals(List.of("1: Unbreaking III")), labels());
        pointAtRow(0);
        qa.shot("m5-menu-off-since-before");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        qa.check("and goes on", resting(0).levels().isEmpty(), resting(0));

        qa.give("hotbar.0", RIVALS);
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        qa.hover(qa.slotOf(0), 176, 166);
        openMenu();
        qa.check("the menu opens over the inventory", isMenu(), qa.screenName());
        pointAtRow(4);
        qa.shot("m6-menu-inventory");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        qa.check("and goes back to it", qa.screenName().equals("InventoryScreen") && resting(0).has(key("fire_aspect")), qa.screenName());
        qa.close();
        choose("Swap Key Opens", "Wheel");
    }

    private void swappingOnly() {
        qa.command("temper settings disable_enchantments false");
        qa.command("temper settings swappable_enchantments true");
        qa.give("hotbar.0", "diamond_pickaxe[enchantments={efficiency:3,fortune:2},temper:resting_enchantments={levels:{\"minecraft:silk_touch\":1}}]");
        context.waitTicks(3);
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(4);
        qa.check("with one to swap in it swaps at once", !isOpen() && resting(0).has(key("fortune")), resting(0));
        qa.give("hotbar.0", "diamond_sword[enchantments={sharpness:5,looting:3},temper:resting_enchantments={levels:{\"minecraft:smite\":3,"
                + "\"minecraft:bane_of_arthropods\":2}}]");
        context.waitTicks(3);
        hold();
        qa.shot("c20-swap-three");
        point(1, 3);
        qa.shot("c21-swap-three-pointing");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        letGo();
        qa.command("temper settings swappable_enchantments false");
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(4);
        qa.check("with both off the key does nothing", !isOpen(), qa.screenName());
        qa.command("temper settings disable_enchantments true");
    }

    private void inInventory() {
        qa.give("hotbar.0", "diamond_boots[enchantments={frost_walker:2,protection:3}]");
        qa.give("hotbar.1", "diamond_pickaxe[enchantments={efficiency:3,fortune:2},temper:resting_enchantments={levels:{\"minecraft:silk_touch\":1}}]");
        qa.command("temper settings swappable_enchantments true");
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        qa.hover(qa.slotOf(0), 176, 166);
        hold();
        qa.shot("c30-inventory-two");
        point(0, 2);
        qa.shot("c31-inventory-two-pointing");
        letGo();
        qa.check("choosing goes back to the inventory", qa.screenName().equals("InventoryScreen"), qa.screenName());
        qa.check("one of the boots' enchantments is off", resting(0).switchedOff().size() == 1, resting(0));
        qa.shot("c32-inventory-back");
        qa.hover(qa.slotOf(1), 176, 166);
        hold();
        size(700, 520, 2);
        qa.shot("c33-inventory-resized");
        size(1000, 640, 2);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        letGo();
        qa.close();

        qa.command("gamemode creative @a");
        context.runOnClient(client -> client.gui.setScreen(new CreativeModeInventoryScreen(client.player, client.player.connection.enabledFeatures(), false)));
        context.waitTicks(5);
        qa.hover(qa.slotOf(0), 195, 136);
        hold();
        qa.check("it opens in the creative inventory", isOpen(), qa.screenName());
        point(0, 2);
        qa.shot("c35-creative");
        letGo();
        qa.check("and switches there", resting(0).switchedOff().isEmpty(), resting(0));
        qa.check("and goes back", qa.screenName().equals("CreativeModeInventoryScreen"), qa.screenName());
        qa.shot("c36-creative-back");
        qa.close();
        qa.command("gamemode survival @a");
    }

    private void joinedElytra() {
        BlockPos anvil = context.computeOnClient(client -> client.player.blockPosition()).offset(2, 0, 1);
        qa.command("setblock " + TemperQa.at(anvil) + " anvil");
        qa.command("experience set @p 60 levels");
        qa.give("hotbar.0", "netherite_chestplate[enchantments={protection:4,thorns:3,unbreaking:3}]");
        qa.give("hotbar.1", "elytra[enchantments={unbreaking:2,\"temper:swiftness\":2}]");
        qa.use(anvil);
        qa.move(0, 0);
        qa.move(1, 1);
        qa.click(2, ContainerInput.PICKUP);
        qa.click(qa.slotOf(0), ContainerInput.PICKUP);
        qa.close();
        int count = context.computeOnClient(client -> com.thenathe.temper.swapping.EnchantmentSwaps.entries(client.player.getMainHandItem(),
                client.player.registryAccess()).size());
        hold();
        point(1, count);
        qa.shot("c40-joined-elytra");
        letGo();
        ItemStack joined = context.computeOnClient(client -> client.player.getMainHandItem().copy());
        qa.check("a chestplate with an elytra can be changed", resting(0).switchedOff().size() == 1
                && joined.has(net.minecraft.core.component.DataComponents.GLIDER), joined.getComponentsPatch());
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        qa.hover(qa.slotOf(0), 176, 166);
        List<String> lines = qa.tooltip(qa.slotOf(0));
        List<String> onElytra = lines.subList(Math.max(0, lines.indexOf("On the elytra:")), lines.size());
        qa.check("the tooltip lists what is on the elytra", Stream.of("Swiftness II", "Unbreaking II")
                .allMatch(name -> onElytra.stream().anyMatch(line -> line.startsWith(name))) && lines.contains("On the elytra:"), lines);
        qa.shot("c41-joined-elytra-tooltip");
        context.getInput().holdKey(InputConstants.KEY_LALT);
        context.waitTicks(3);
        qa.shot("c42-joined-elytra-descriptions");
        context.getInput().releaseKey(InputConstants.KEY_LALT);
        qa.close();
        qa.command("setblock " + TemperQa.at(anvil) + " air");
        qa.command("clear @p");
    }

    /** Puts a key into the first slot of the first wheel, which points up, as the player would in its editor. */
    private void bindInHotkeyWheel(String key, String icon, boolean held) {
        context.runOnClient(client -> {
            try {
                Class<?> config = Class.forName("com.thenathe.hotkeywheel.WheelConfig");
                Consumer<Object> edit = settings -> {
                    try {
                        Object wheel = ((List<?>) config.getField("wheels").get(settings)).getFirst();
                        Object entry = ((List<?>) wheel.getClass().getField("entries").get(wheel)).getFirst();
                        entry.getClass().getField("control").set(entry, "key.temper." + key);
                        entry.getClass().getField("icon").set(entry, "minecraft:" + icon);
                        entry.getClass().getField("holdAction").set(entry, held);
                    } catch (ReflectiveOperationException problem) {
                        throw new AssertionError(problem);
                    }
                };
                config.getMethod("update", Consumer.class).invoke(null, edit);
            } catch (ReflectiveOperationException problem) {
                throw new AssertionError(problem);
            }
        });
    }

    private void pickInHotkeyWheel(String picture) {
        openHotkeyWheel(picture);
        context.getInput().releaseKey(InputConstants.KEY_G);
        context.waitTicks(TAP_IS_OVER);
    }

    /** Opens it and points at its first slot, with its key still held. */
    private void openHotkeyWheel(String picture) {
        context.getInput().holdKey(InputConstants.KEY_G);
        context.waitTicks(5);
        qa.check("Hotkey Wheel opens its own wheel", qa.screenName().equals("WheelScreen"), qa.screenName());
        context.getInput().setCursorPos(context.computeOnClient(client -> client.getWindow().getScreenWidth()) / 2.0,
                context.computeOnClient(client -> client.getWindow().getScreenHeight()) * 0.16);
        context.waitTicks(3);
        qa.shot(picture);
    }

    private void throughHotkeyWheel() {
        bindInHotkeyWheel("swap_enchantment", "enchanted_book", false);
        qa.give("hotbar.0", TOOL);
        context.waitTicks(3);
        pickInHotkeyWheel("c50-hotkey-wheel");
        qa.check("its slot opens the chooser, which stays without a held key", isOpen(), qa.screenName());
        qa.shot("c51-chooser-from-hotkey-wheel");
        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(3);
        qa.check("its key opens nothing over the chooser", isOpen(), qa.screenName());
        point(1, 3);
        qa.shot("c52-chooser-from-hotkey-wheel-pointing");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(TAP_IS_OVER);
        qa.check("a click chooses and closes both", qa.screenName().equals("none") && resting(0).switchedOff().size() == 1, resting(0));

        pickInHotkeyWheel("c53-hotkey-wheel-again");
        point(1, 3);
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(3);
        qa.check("so does the swap key", qa.screenName().equals("none") && resting(0).levels().isEmpty(), resting(0));
        pickInHotkeyWheel("c54-hotkey-wheel-cancel");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(3);
        qa.check("a right click cancels", qa.screenName().equals("none") && resting(0).levels().isEmpty(), resting(0));

        hold();
        qa.check("the key still opens it directly", isOpen(), qa.screenName());
        point(0, 3);
        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(2);
        qa.check("and stays on its own while held", isOpen(), qa.screenName());
        letGo();
        qa.check("and chooses", resting(0).switchedOff().size() == 1, resting(0));

        qa.command("temper settings disable_enchantments false");
        qa.command("temper settings swappable_enchantments true");
        qa.give("hotbar.0", "diamond_pickaxe[enchantments={efficiency:3,fortune:2},temper:resting_enchantments={levels:{\"minecraft:silk_touch\":1}}]");
        context.waitTicks(3);
        pickInHotkeyWheel("c55-hotkey-wheel-swap");
        qa.check("with one to swap in, the slot swaps once", qa.screenName().equals("none") && resting(0).has(key("fortune")), resting(0));
        qa.command("temper settings disable_enchantments true");
    }

    private void menuThroughHotkeyWheel() {
        choose("Swap Key Opens", "Menu");
        qa.give("hotbar.0", TOOL);
        context.waitTicks(3);
        pickInHotkeyWheel("m7-hotkey-wheel");
        qa.check("the slot opens the menu", isMenu(), qa.screenName());
        qa.shot("m7-menu-from-hotkey-wheel");
        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(3);
        qa.check("its key opens nothing over the menu", isMenu(), qa.screenName());
        pointAtRow(0);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(TAP_IS_OVER);
        qa.check("a click in the menu closes both", isPlaying() && resting(0).switchedOff().size() == 1, resting(0));
        for (int key : new int[] {InputConstants.KEY_ESCAPE, InputConstants.KEY_Y}) {
            pickInHotkeyWheel("m7-hotkey-wheel-again-" + key);
            qa.check("the slot opens the menu again", isMenu(), qa.screenName());
            context.getInput().pressKey(key);
            context.waitTicks(TAP_IS_OVER);
            qa.check("a key closes it without a change", isPlaying() && resting(0).switchedOff().size() == 1, qa.screenName());
        }
        choose("Swap Key Opens", "Wheel");
    }

    private KeyMapping mapping(net.minecraft.client.Minecraft client, String key) {
        return Stream.of(client.options.keyMappings).filter(each -> each.getName().equals("key.temper." + key)).findFirst().orElseThrow();
    }

    private boolean isKeyDown(String key) {
        return context.computeOnClient(client -> mapping(client, key).isDown());
    }

    private boolean isUnbound(String key) {
        return context.computeOnClient(client -> mapping(client, key).isUnbound());
    }

    private void bind(String key, int code) {
        context.runOnClient(client -> {
            mapping(client, key).setKey(code == InputConstants.UNKNOWN.getValue() ? InputConstants.UNKNOWN
                    : InputConstants.Type.KEYBOARD.getOrCreate(code));
            KeyMapping.resetMapping();
        });
    }

    private boolean isPlaying() {
        return context.computeOnClient(client -> client.gui.screen() == null && client.mouseHandler.isMouseGrabbed());
    }

    /** The tooltip of the item in hand as the inventory shows it, with a picture. */
    private List<String> lookInInventory(String picture) {
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        qa.hover(qa.slotOf(0), 176, 166);
        List<String> lines = qa.tooltip(qa.slotOf(0));
        qa.shot(picture);
        qa.close();
        return lines;
    }

    private static boolean hasBars(List<String> tooltip) {
        return tooltip.stream().anyMatch(line -> line.matches(".* \\d+ / \\d+"));
    }

    private static boolean hasDescriptions(List<String> tooltip) {
        return tooltip.stream().anyMatch(line -> line.contains("Mines faster"));
    }

    private void otherKeysThroughHotkeyWheel() {
        qa.give("hotbar.0", "diamond_pickaxe[enchantments={efficiency:3,fortune:2,unbreaking:2},"
                + "temper:progress={points:{\"minecraft:efficiency\":300,\"minecraft:fortune\":90}}]");
        context.waitTicks(3);
        qa.check("the bars show by default", hasBars(lookInInventory("c56-bars-before")), "");

        qa.check("the key for the bars has no key", isUnbound("toggle_progress"), "");
        bindInHotkeyWheel("toggle_progress", "experience_bottle", false);
        qa.command("temper settings always_show_progress true");
        pickInHotkeyWheel("c56-hotkey-wheel-bars-for-everyone");
        qa.shot("c56-bars-for-everyone-message");
        qa.command("temper settings always_show_progress false");
        List<String> own = lookInInventory("c56-bars-own-choice");
        qa.check("where everyone has bars the slot leaves the player's own choice alone", hasBars(own), own);

        pickInHotkeyWheel("c57-hotkey-wheel-toggle-bars");
        qa.shot("c57-toggle-bars-message");
        List<String> without = lookInInventory("c57-toggle-bars-off");
        qa.check("its slot hides the bars", !hasBars(without) && !isKeyDown("toggle_progress") && isPlaying(), without);

        heldKeyThroughHotkeyWheel("show_progress", "clock", InputConstants.KEY_LCONTROL, "c58-bars", ChooserQa::hasBars);
        pickInHotkeyWheel("c58-hotkey-wheel-bars-back");
        bindInHotkeyWheel("toggle_progress", "experience_bottle", false);
        pickInHotkeyWheel("c57-hotkey-wheel-toggle-bars-again");
        List<String> between = lookInInventory("c57-toggle-bars-between");
        qa.check("both slots switch the same thing", !hasBars(between), between);
        pickInHotkeyWheel("c57-hotkey-wheel-toggle-bars-on");
        List<String> with = lookInInventory("c57-toggle-bars-on");
        qa.check("and the slot shows the bars again", hasBars(with), with);

        heldKeyThroughHotkeyWheel("show_descriptions", "writable_book", InputConstants.KEY_LALT, "c59-descriptions", ChooserQa::hasDescriptions);
        settingsThroughHotkeyWheel();
        qa.command("temper settings always_show_progress true");
    }

    /** A key that is meant to be held, starting and ending with what it shows switched off. */
    private void heldKeyThroughHotkeyWheel(String key, String icon, int code, String picture, java.util.function.Predicate<List<String>> isShown) {
        List<String> lines = lookInInventory(picture + "-before");
        qa.check(key + ": nothing shows at first", !isShown.test(lines), lines);
        context.getInput().pressKey(code);
        context.waitTicks(3);
        context.getInput().holdKey(code);
        context.waitTicks(TAP_IS_OVER);
        context.getInput().releaseKey(code);
        context.waitTicks(3);
        lines = lookInInventory(picture + "-after-real-key");
        qa.check(key + ": the real key switches nothing in the world", !isShown.test(lines), lines);

        bindInHotkeyWheel(key, icon, false);
        pickInHotkeyWheel(picture + "-hotkey-wheel");
        qa.shot(picture + "-message");
        qa.check(key + ": a tap in the slot leaves no key down", !isKeyDown(key) && isPlaying(), qa.screenName());
        lines = lookInInventory(picture + "-shown");
        qa.check(key + ": and shows it", isShown.test(lines), lines);
        pickInHotkeyWheel(picture + "-hotkey-wheel-again");
        lines = lookInInventory(picture + "-hidden");
        qa.check(key + ": another hides it", !isShown.test(lines), lines);

        bindInHotkeyWheel(key, icon, true);
        openHotkeyWheel(picture + "-hotkey-wheel-hold");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(TAP_IS_OVER);
        qa.check(key + ": a Hold slot holds the key", isKeyDown(key) && isPlaying(), qa.screenName());
        lines = lookInInventory(picture + "-hold-slot");
        qa.check(key + ": and switches it once", isShown.test(lines), lines);
        context.getInput().releaseKey(InputConstants.KEY_G);
        context.waitTicks(3);
        qa.check(key + ": letting go leaves no key down", !isKeyDown(key) && isPlaying(), qa.screenName());

        bind(key, InputConstants.UNKNOWN.getValue());
        bindInHotkeyWheel(key, icon, false);
        pickInHotkeyWheel(picture + "-hotkey-wheel-unbound");
        lines = lookInInventory(picture + "-unbound");
        qa.check(key + ": the slot works without a key too", !isShown.test(lines) && !isKeyDown(key), lines);
        bind(key, code);
    }

    private void settingsThroughHotkeyWheel() {
        qa.check("the key for the settings has no key", isUnbound("settings"), "");
        bindInHotkeyWheel("settings", "comparator", false);
        pickInHotkeyWheel("c5a-hotkey-wheel-settings");
        String settings = context.computeOnClient(client -> TemperSettings.create(null).getClass().getSimpleName());
        qa.check("its slot opens the settings", qa.screenName().equals(settings) && !isKeyDown("settings")
                && !context.computeOnClient(client -> client.mouseHandler.isMouseGrabbed()), qa.screenName());
        qa.shot("c5a-settings");
        context.getInput().holdKey(InputConstants.KEY_G);
        context.waitTicks(5);
        qa.check("Hotkey Wheel's key opens nothing over them", qa.screenName().equals(settings), qa.screenName());
        qa.shot("c5a-settings-wheel-key");
        context.getInput().releaseKey(InputConstants.KEY_G);
        context.waitTicks(3);
        click("Done");
        context.waitTicks(TAP_IS_OVER);
        qa.check("Done goes back to the game", isPlaying(), qa.screenName());
        pickInHotkeyWheel("c5a-hotkey-wheel-settings-again");
        qa.check("the slot opens them again", qa.screenName().equals(settings), qa.screenName());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(TAP_IS_OVER);
        qa.check("and Escape goes back too", isPlaying() && !isKeyDown("settings"), qa.screenName());
        qa.shot("c5a-settings-closed");
    }

    private void choose(String setting, String value) {
        openSettings();
        search(setting);
        click(value);
        click("Done");
    }

    private void tooltips() {
        qa.give("hotbar.0", "diamond_sword[enchantments={sharpness:5,looting:2,unbreaking:2},"
                + "temper:progress={points:{\"minecraft:looting\":90,\"minecraft:unbreaking\":500}}]");
        qa.give("hotbar.1", "netherite_sword[enchantments={sharpness:6,looting:3}]");
        qa.give("hotbar.2", "diamond_sword[enchantments={sharpness:3,looting:2},temper:resting_enchantments={levels:{\"minecraft:smite\":3,"
                + "\"minecraft:knockback\":2},switched_off:[\"minecraft:knockback\"]}]");
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        context.getInput().holdKey(InputConstants.KEY_LCONTROL);
        qa.hover(qa.slotOf(0), 176, 166);
        List<String> bars = qa.tooltip(qa.slotOf(0));
        qa.check("only what isn't at its maximum has a bar", bars.stream().filter(line -> line.matches(".* \\d+ / \\d+")).count() == 2, bars);
        qa.shot("c60-one-at-maximum");
        context.getInput().releaseKey(InputConstants.KEY_LCONTROL);
        qa.hover(qa.slotOf(1), 176, 166);
        List<String> hidden = qa.tooltip(qa.slotOf(1));
        qa.check("Butcher says nothing more by itself", hidden.stream().anyMatch(line -> line.contains("Butcher"))
                && hidden.stream().noneMatch(line -> line.contains("Sharpness")), hidden);
        qa.shot("c61-butcher-hidden");
        qa.hover(qa.slotOf(2), 176, 166);
        qa.shot("c62-inactive-plain");
        describe(1, "c63-butcher-shown");
        List<String> all = describe(2, "c64-inactive-all");
        qa.close();
        choose("Descriptions of Inactive Ones", "Hide");
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        List<String> fewer = describe(2, "c65-inactive-hide");
        qa.check("hiding leaves the names of inactive ones", fewer.size() < all.size()
                && fewer.stream().anyMatch(line -> line.contains("(resting)")) && fewer.stream().anyMatch(line -> line.contains("(switched off)")), fewer);
        qa.close();
        choose("Descriptions of Inactive Ones", "Show");
    }

    private List<String> describe(int inventoryIndex, String picture) {
        context.getInput().holdKey(InputConstants.KEY_LALT);
        qa.hover(qa.slotOf(inventoryIndex), 176, 166);
        List<String> lines = qa.tooltip(qa.slotOf(inventoryIndex));
        qa.shot(picture);
        context.getInput().releaseKey(InputConstants.KEY_LALT);
        return lines;
    }

    private void openSettings() {
        context.runOnClient(client -> client.gui.setScreen(TemperSettings.create(null)));
        context.waitTicks(5);
    }

    private void search(String setting) {
        context.runOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .findFirst().orElseThrow().setValue(setting));
        context.waitTicks(3);
    }

    private void click(String label) {
        double[] position = context.computeOnClient(client -> {
            AbstractWidget widget = client.gui.screen().children().stream()
                    .filter(child -> child instanceof AbstractWidget each && each.isVisible() && each.getMessage().getString().equals(label))
                    .map(AbstractWidget.class::cast).findFirst().orElseThrow(() -> new AssertionError("nothing says " + label));
            double scale = client.getWindow().getGuiScale();
            return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(3);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    /** Rests the pointer on the label of the first row, under a caption. */
    private void pointAtFirstRow() {
        double[] position = context.computeOnClient(client -> {
            double scale = client.getWindow().getGuiScale();
            return new double[] {client.getWindow().getScreenWidth() * 0.4, 58 * scale};
        });
        context.runOnClient(client -> client.gui.screen().setFocused(null));
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(3);
    }

    private void settings() {
        for (String look : List.of("House", "Minecraft")) {
            for (int[] window : new int[][] {{1000, 640}, {854, 480}, {640, 480}}) {
                size(window[0], window[1], 2);
                openSettings();
                String name = "c70-" + look.toLowerCase(java.util.Locale.ROOT) + "-" + window[0];
                boolean fits = context.computeOnClient(client -> {
                    Object screen = client.gui.screen();
                    try {
                        var layout = screen.getClass().getDeclaredField("layout");
                        layout.setAccessible(true);
                        var bar = (com.thenathe.temper.client.settings.SettingsLayout) layout.get(screen);
                        int room = bar.describeH() - 2 * com.thenathe.temper.client.settings.SettingsLayout.DESCRIBE_PAD_Y;
                        return room >= 10 * field(screen, "describeLines");
                    } catch (ReflectiveOperationException problem) {
                        throw new AssertionError(problem);
                    }
                });
                qa.check("every description fits in " + name, fits, "");
                pointAtFirstRow();
                qa.shot(name + "-first-page");
                int number = 0;
                for (String setting : List.of("cursed_bargains", "settings mending", "repair_overrides", "unbreaking", "disable_enchantments")) {
                    search(setting);
                    pointAtFirstRow();
                    qa.shot(name + "-long-" + ++number);
                }
                search("Swap Key Opens");
                pointAtFirstRow();
                qa.shot(name + "-swap-chooser");
                search("");
                for (int page = 0; page < 10; page++) {
                    context.getInput().pressKey(InputConstants.KEY_PAGEDOWN);
                }
                context.waitTicks(2);
                pointAtFirstRow();
                qa.shot(name + "-own-page");
                click("Done");
            }
            size(1000, 640, 2);
            openSettings();
            click("Look: " + look);
            click("Done");
        }
    }
}
