package com.thenathe.temper.qa;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.durability.MendingRepair;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** One look at everything Temper draws, in a single-player world: the table, the tooltips and the smithing table. */
public final class TemperQa implements FabricClientGameTest {
    private static final int IMAGE_WIDTH = 176;
    private static final int IMAGE_HEIGHT = 166;

    private final JsonArray checks = new JsonArray();
    private ClientGameTestContext context;
    private TestSingleplayerContext world;
    private boolean passed = true;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        ScreensQa screens = new ScreensQa(this, context);
        context.runOnClient(client -> client.options.pauseOnLostFocus = false);
        context.getInput().resizeWindow(1000, 640);
        try (TestSingleplayerContext opened = context.worldBuilder().adjustSettings(world -> world.setAllowCommands(true)).create()) {
            world = opened;
            context.waitTicks(40);
            // TEMPER_QA_PART=chooser runs only what the swap key opens and what changed with it. TEMPER_QA_PART=screens leaves
            // out everything but the newer screens and tooltips.
            if ("chooser".equals(System.getenv("TEMPER_QA_PART"))) {
                new ChooserQa(this, context).look();
                return;
            }
            if (!"screens".equals(System.getenv("TEMPER_QA_PART"))) {
                look();
            }
            screens.lookInWorld();
        } catch (Throwable failure) {
            check("finished without an exception", false, failure);
            failure.printStackTrace();
        }
        try {
            screens.lookOutsideAndOnServer();
        } catch (Throwable failure) {
            check("finished the server without an exception", false, failure);
            failure.printStackTrace();
        }
    }

    void check(String name, boolean ok, Object detail) {
        JsonObject check = new JsonObject();
        check.addProperty("name", name);
        check.addProperty("passed", ok);
        check.addProperty("detail", String.valueOf(detail));
        checks.add(check);
        passed &= ok;
        JsonObject result = new JsonObject();
        result.addProperty("passed", passed);
        result.add("checks", checks);
        try {
            Files.writeString(Path.of("qa-result.json"), new GsonBuilder().setPrettyPrinting().create().toJson(result));
        } catch (IOException failure) {
            throw new IllegalStateException(failure);
        }
    }

    void command(String command) {
        world.getServer().runCommand(command);
        context.waitTicks(2);
    }

    void onServer(Consumer<ServerPlayer> action) {
        world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    void give(String slot, String item) {
        command("item replace entity @p " + slot + " with " + item);
    }

    static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    void use(BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit));
        context.waitTicks(10);
    }

    String screenName() {
        return context.computeOnClient(client -> client.gui.screen() == null ? "none" : client.gui.screen().getClass().getSimpleName());
    }

    void close() {
        context.runOnClient(client -> client.player.closeContainer());
        context.waitTicks(5);
    }

    int slotOf(int inventoryIndex) {
        return context.computeOnClient(client -> {
            for (Slot slot : client.player.containerMenu.slots) {
                if (slot.container == client.player.getInventory() && slot.getContainerSlot() == inventoryIndex) {
                    return slot.index;
                }
            }
            return -1;
        });
    }

    void click(int slot, ContainerInput input) {
        context.runOnClient(client -> {
            AbstractContainerMenu menu = client.player.containerMenu;
            client.gameMode.handleContainerInput(menu.containerId, slot, 0, input, client.player);
        });
        context.waitTicks(4);
    }

    void move(int inventoryIndex, int into) {
        click(slotOf(inventoryIndex), ContainerInput.PICKUP);
        click(into, ContainerInput.PICKUP);
    }

    ItemStack inSlot(int slot) {
        return context.computeOnClient(client -> client.player.containerMenu.getSlot(slot).getItem().copy());
    }

    void shot(String name) {
        context.runOnClient(client -> client.gui.toastManager().clear());
        context.waitTicks(2);
        context.takeScreenshot(name);
    }

    /** Rests the pointer on a slot of the open screen; the slot positions are those of a screen of the given size. */
    void hover(int slot, int width, int height) {
        double[] position = context.computeOnClient(client -> {
            Slot target = client.player.containerMenu.getSlot(slot);
            double scale = client.getWindow().getGuiScale();
            int left = (client.getWindow().getGuiScaledWidth() - width) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - height) / 2;
            return new double[] {(left + target.x + 8) * scale, (top + target.y + 8) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(3);
    }

    List<String> tooltip(int slot) {
        return context.computeOnClient(client -> net.minecraft.client.gui.screens.Screen
                .getTooltipFromItem(client, client.player.containerMenu.getSlot(slot).getItem()).stream()
                .map(net.minecraft.network.chat.Component::getString).toList());
    }

    private void look() {
        boolean vanillaPlus = FabricLoader.getInstance().isModLoaded("vanilla_plus_features");
        BlockPos feet = context.computeOnClient(client -> client.player.blockPosition());
        BlockPos table = feet.offset(0, 0, 2);
        BlockPos anvil = feet.offset(2, 0, 1);
        BlockPos smithing = feet.offset(-2, 0, 1);
        command("gamemode survival @a");
        command("difficulty peaceful");
        command("time set noon");
        command("fill " + at(table.offset(-2, 0, 2)) + " " + at(table.offset(2, 1, 2)) + " bookshelf");
        command("setblock " + at(table) + " enchanting_table");
        command("setblock " + at(anvil) + " anvil");
        command("setblock " + at(smithing) + " smithing_table");
        command("experience set @p 60 levels");
        hideBars();

        give("hotbar.0", "diamond_sword");
        give("hotbar.1", "lapis_lazuli 12");
        use(table);
        check("the table opens Temper's screen", screenName().equals("TemperTableScreen"), screenName());
        move(0, 0);
        move(1, 1);
        shot("01-table");
        press("Sharpness");
        check("a click buys the enchantment", inSlot(0).isEnchanted(), inSlot(0));
        shot("02-table-bought");
        close();
        bargain(table);
        buyCurse(table);

        String progress = "temper:progress={points:{\"minecraft:sharpness\":300,\"minecraft:looting\":90,\"minecraft:unbreaking\":500}}";
        give("hotbar.0", "diamond_sword[enchantments={sharpness:3,looting:2,unbreaking:2,mending:1}," + progress + "]");
        give("hotbar.1", "netherite_sword[enchantments={sharpness:5,looting:3,sweeping_edge:3,unbreaking:5}]");
        give("hotbar.2", "diamond_axe[enchantments={sharpness:5,efficiency:5,fortune:3,unbreaking:5}]");
        give("hotbar.3", "diamond_pickaxe[enchantments={efficiency:5,silk_touch:1,unbreaking:5}]");
        give("hotbar.4", "netherite_chestplate[enchantments={protection:4,thorns:3,unbreaking:5}]");
        give("hotbar.5", "elytra[enchantments={unbreaking:2}]");
        give("hotbar.6", "iron_sword[enchantments={sharpness:2,mending:1},damage=250]");
        give("hotbar.7", "temper:pinnacle_smithing_template");
        give("hotbar.8", "echo_shard");
        if (vanillaPlus) {
            use(anvil);
            move(4, 0);
            move(5, 1);
            check("Vanilla+ Features joins the elytra", inSlot(2).has(DataComponents.GLIDER), inSlot(2));
            click(2, ContainerInput.PICKUP);
            click(slotOf(4), ContainerInput.PICKUP);
            close();
        }

        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        String[] names = {"03-progress", "04-ready-sword", "05-ready-combo-axe", "06-ready-pickaxe", "07-ready-chestplate", null, "08-broken"};
        for (int i = 0; i < names.length; i++) {
            if (names[i] != null) {
                int slot = slotOf(i);
                hover(slot, IMAGE_WIDTH, IMAGE_HEIGHT);
                boolean ready = i >= 1 && i <= 4;
                List<String> lines = tooltip(slot);
                check(names[i] + " says whether it is ready", lines.stream().anyMatch(line -> line.contains("innacle")) == ready, lines);
                shot(names[i]);
            }
        }
        context.getInput().holdKey(InputConstants.KEY_LCONTROL);
        hover(slotOf(0), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("09-progress-key-held");
        hover(slotOf(4), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("10-chestplate-key-held");
        context.getInput().releaseKey(InputConstants.KEY_LCONTROL);
        close();

        use(smithing);
        move(7, 0);
        move(4, 1);
        move(8, 2);
        context.getInput().setCursorPos(5, 5);
        check("the smithing table offers the upgrade", !inSlot(3).isEmpty(), inSlot(3));
        shot("11-smithing");
        int before = context.computeOnClient(client -> client.player.experienceLevel);
        click(3, ContainerInput.PICKUP);
        click(slotOf(4), ContainerInput.PICKUP);
        int levels = context.computeOnClient(client -> client.player.experienceLevel);
        check("the upgrade was paid for", levels == before - 30, before + " to " + levels);
        close();
        give("armor.chest", "air");
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
        hover(slotOf(4), IMAGE_WIDTH, IMAGE_HEIGHT);
        ItemStack upgraded = inSlot(slotOf(4));
        check("the upgraded chestplate is back", upgraded.is(Items.NETHERITE_CHESTPLATE) && upgraded.has(DataComponents.GLIDER) == vanillaPlus,
                tooltip(slotOf(4)));
        shot("12-upgraded");
        close();
        cleanse(table.offset(3, 0, 0), anvil);
        repairs(table, anvil);
        swap();
        showBars();
        itemTypes(table);
        level(table, smithing);
    }

    private void bargain(BlockPos table) {
        give("hotbar.0", "diamond_chestplate");
        give("hotbar.1", "lapis_lazuli 12");
        use(table);
        shot("02-bargain-empty-table");
        move(0, 0);
        move(1, 1);
        shot("02-bargain-off");
        press("Cursed");
        shot("02-bargain-on");
        pointAt("Cursed");
        shot("02-bargain-button");
        pointAt("Protection");
        shot("02-bargain-row");
        press("Protection");
        check("a bargain brings a curse", inSlot(0).getEnchantments().size() == 2, inSlot(0));
        hover(0, 210, 186);
        shot("02-bargain-bought");
        close();

        BlockPos grindstone = table.offset(3, 0, 0);
        command("setblock " + at(grindstone) + " grindstone[face=floor]");
        give("armor.chest", "iron_chestplate[enchantments={protection:2,binding_curse:1}]");
        give("hotbar.0", "amethyst_shard 2");
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(3);
        use(grindstone);
        check("amethyst on a grindstone frees the wearer without opening it", screenName().equals("none")
                && context.computeOnClient(client -> client.player.getItemBySlot(EquipmentSlot.CHEST).getEnchantments().size()) == 1, screenName());
        give("armor.chest", "air");
        command("setblock " + at(grindstone) + " air");
        command("clear @p");
    }

    void pointAt(String label) {
        double[] position = context.computeOnClient(client -> {
            Button button = find(client.gui.screen(), label);
            double scale = client.getWindow().getGuiScale();
            return new double[] {(button.getX() + button.getWidth() / 2.0) * scale, (button.getY() + button.getHeight() / 2.0) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(20);
    }

    private void level(BlockPos table, BlockPos smithing) {
        command("temper settings always_show_progress false");
        command("temper settings pvp_armor_wear true");
        command("clear @p");
        give("hotbar.0", "golden_pickaxe[enchantments={fortune:1,efficiency:2},custom_name=\"Old Friend\",damage=5,"
                + "temper:progress={points:{\"minecraft:fortune\":10}},"
                + "temper:history={blocks:12345,kills:7,repairs:3,breaks:1,named_by:\"Smith\"}]");
        give("hotbar.1", "enchanted_book[stored_enchantments={fortune:1,efficiency:1,sharpness:1}]");
        give("hotbar.2", "temper:gilded_upgrade_smithing_template");
        give("hotbar.3", "netherite_ingot");
        give("hotbar.4", "netherite_chestplate[enchantments={unbreaking:5}]");
        use(table);
        move(0, 0);
        move(1, 1);
        shot("21-feeding");
        press("Fortune");
        check("the book is used for Fortune and keeps the rest", inSlot(1).getOrDefault(DataComponents.STORED_ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).size() == 2, inSlot(1));
        shot("22-fed");
        click(0, ContainerInput.PICKUP);
        click(slotOf(0), ContainerInput.PICKUP);
        close();

        openInventory();
        hover(slotOf(0), IMAGE_WIDTH, IMAGE_HEIGHT);
        check("the tooltip has the history", tooltip(slotOf(0)).stream().anyMatch(line -> line.contains("12,345 mined")), tooltip(slotOf(0)));
        shot("23-history");
        hover(slotOf(2), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("24-gilded-template");
        context.getInput().holdKey(InputConstants.KEY_LCONTROL);
        hover(slotOf(4), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("25-worn-by-players");
        context.getInput().releaseKey(InputConstants.KEY_LCONTROL);
        close();

        use(smithing);
        move(2, 0);
        move(0, 1);
        move(3, 2);
        context.getInput().setCursorPos(5, 5);
        check("the gilded template makes gold netherite", inSlot(3).is(Items.NETHERITE_PICKAXE), inSlot(3));
        shot("26-gilded-smithing");
        close();
    }

    /** One curse of the player's choice, by itself. */
    private void buyCurse(BlockPos table) {
        command("experience set @p 60 levels");
        give("hotbar.0", "diamond_chestplate");
        give("hotbar.1", "lapis_lazuli 12");
        use(table);
        move(0, 0);
        move(1, 1);
        context.getInput().setCursorPos(5, 5);
        shot("02-curses-top");
        scrollTo("Weight");
        shot("02-curses-list");
        pointAt("Weight");
        shot("02-curses-row");
        int before = context.computeOnClient(client -> client.player.experienceLevel);
        press("Weight");
        int levels = context.computeOnClient(client -> client.player.experienceLevel);
        check("the chosen curse goes on alone", inSlot(0).getEnchantments().size() == 1
                && tooltip(0).stream().anyMatch(line -> line.contains("Weight")), tooltip(0));
        check("for ten levels and one lapis lazuli", levels == before - 10 && inSlot(1).getCount() == 11, before + " to " + levels + ", " + inSlot(1));
        hover(0, 210, 186);
        shot("02-curses-bought");
        press("Brittle");
        scrollTo("Refusal");
        pointAt("Refusal");
        shot("02-curses-excluded");
        close();
        command("experience set @p 60 levels");
        command("clear @p");
    }

    /** Turns the wheel over the table's list until the row is in full view. */
    private void scrollTo(String label) {
        double[] list = context.computeOnClient(client -> {
            double scale = client.getWindow().getGuiScale();
            return new double[] {(client.getWindow().getGuiScaledWidth() / 2.0 + 10) * scale, ((client.getWindow().getGuiScaledHeight() - 186) / 2.0 + 60) * scale};
        });
        context.getInput().setCursorPos(list[0], list[1]);
        for (int turns = 0; turns < 40; turns++) {
            boolean inView = context.computeOnClient(client -> {
                Button button = find(client.gui.screen(), label);
                int top = (client.getWindow().getGuiScaledHeight() - 186) / 2 + 17;
                return button.getY() >= top && button.getY() + button.getHeight() <= top + 80;
            });
            if (inView) {
                return;
            }
            context.getInput().scroll(-1);
            context.waitTicks(1);
        }
        check("the list scrolls to " + label, false, "");
    }

    private void cleanse(BlockPos grindstone, BlockPos anvil) {
        give("hotbar.6", "diamond_chestplate[enchantments={protection:3,binding_curse:1},repair_cost=7]");
        give("hotbar.7", "amethyst_shard 2");
        give("hotbar.8", "netherite_scrap 2");
        command("setblock " + at(grindstone) + " grindstone[face=floor]");
        use(grindstone);
        move(6, 0);
        move(7, 1);
        context.getInput().setCursorPos(5, 5);
        check("the grindstone shows the item without its curse", inSlot(2).getEnchantments().size() == 1, tooltip(2));
        shot("12-cleanser-grindstone");
        click(2, ContainerInput.PICKUP);
        click(slotOf(6), ContainerInput.PICKUP);
        check("one shard is used up", inSlot(1).getCount() == 1 && inSlot(0).isEmpty(), inSlot(1));
        // It goes into the first free slot. If that was the one the chestplate came from, putting that back picked it up.
        click(slotOf(7), ContainerInput.PICKUP);
        int echoShards = context.computeOnClient(client -> client.player.getInventory().countItem(Items.ECHO_SHARD));
        check("and an echo shard comes back", echoShards == 1, echoShards);
        close();
        command("setblock " + at(grindstone) + " air");

        use(anvil);
        int before = context.computeOnClient(client -> client.player.experienceLevel);
        move(6, 0);
        move(8, 1);
        context.getInput().setCursorPos(5, 5);
        check("netherite scrap clears the cost in an anvil", inSlot(2).getOrDefault(DataComponents.REPAIR_COST, -1) == 0, inSlot(2));
        shot("12-scrap-anvil");
        click(2, ContainerInput.PICKUP);
        click(slotOf(6), ContainerInput.PICKUP);
        int levels = context.computeOnClient(client -> client.player.experienceLevel);
        check("for one level and one scrap", levels == before - 1 && inSlot(1).getCount() == 1, before + " to " + levels + ", " + inSlot(1));
        ItemStack cleared = inSlot(slotOf(6));
        check("the name stays as it was", !cleared.has(DataComponents.CUSTOM_NAME) && cleared.is(Items.DIAMOND_CHESTPLATE), cleared);
        close();
    }

    /** Prices without a limit, an enchantment moving between items, salvage and the field repair kit. */
    private void repairs(BlockPos table, BlockPos anvil) {
        give("hotbar.6", "diamond_sword[enchantments={sharpness:3},repair_cost=31]");
        give("hotbar.7", "diamond_sword[enchantments={looting:2},repair_cost=15]");
        use(anvil);
        move(6, 0);
        move(7, 1);
        context.getInput().setCursorPos(5, 5);
        check("an anvil offers work above 39 levels", !inSlot(2).isEmpty(), inSlot(2));
        shot("13-anvil-price");
        close();

        give("hotbar.6", "diamond_sword[enchantments={sharpness:6,looting:2,unbreaking:3}]");
        give("hotbar.7", "iron_sword[enchantments={knockback:1}]");
        command("setblock " + at(table.offset(2, 0, 0)) + " grindstone");
        use(table);
        move(6, 0);
        move(7, 1);
        shot("14-transfer");
        press("Looting");
        check("a click moves the enchantment", inSlot(0).getEnchantments().size() == 2 && inSlot(1).getEnchantments().size() == 2, inSlot(1));
        shot("15-transferred");
        close();

        BlockPos stonecutter = table.offset(-2, 0, 0);
        command("setblock " + at(stonecutter) + " stonecutter");
        give("hotbar.6", "netherite_chestplate[damage=60]");
        use(stonecutter);
        move(6, 0);
        context.runOnClient(client -> client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, 1));
        context.waitTicks(5);
        check("a stonecutter gives scrap for netherite", inSlot(1).is(Items.NETHERITE_SCRAP), inSlot(1));
        shot("16-salvage");
        close();

        give("hotbar.6", "temper:field_repair_kit");
        openInventory();
        hover(slotOf(6), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("17-field-repair-kit");
        close();
        clicks(anvil);
    }

    /** What the player does by clicking in the world, sent the way a real click is. */
    private void clicks(BlockPos anvil) {
        command("setblock " + at(anvil) + " damaged_anvil");
        give("hotbar.7", "iron_ingot 2");
        select(7);
        use(anvil);
        check("a damaged anvil opens with iron in hand", screenName().equals("AnvilScreen"), screenName());
        close();
        context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(5);
        use(anvil);
        context.getInput().releaseKey(options -> options.keyShift);
        context.waitTicks(5);
        check("sneaking mends it instead", screenName().equals("none")
                && context.computeOnClient(client -> client.level.getBlockState(anvil).is(Blocks.CHIPPED_ANVIL)), screenName());
        command("setblock " + at(anvil) + " anvil");

        give("hotbar.7", "diamond_sword[enchantments={mending:1},damage=200]");
        context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(10);
        context.getInput().releaseKey(options -> options.keyShift);
        int damage = context.computeOnClient(client -> client.player.getMainHandItem().getDamageValue());
        boolean drawsExperience = MendingRepair.drawsExperience(1);
        check("sneaking and using an item mends it only where Mending takes experience", damage < 200 == drawsExperience,
                damage + ", takes experience: " + drawsExperience);
        give("hotbar.7", "air");
        select(0);
    }

    private void select(int hotbarSlot) {
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(hotbarSlot));
        context.waitTicks(3);
    }

    private void openInventory() {
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitTicks(5);
    }

    private int activeLevel(int hotbarSlot, String enchantment) {
        context.waitTicks(5);
        return world.getServer().computeOnServer(server -> {
            ItemStack stack = server.getPlayerList().getPlayers().getFirst().getInventory().getItem(hotbarSlot);
            return stack.getEnchantments().entrySet().stream().filter(entry -> entry.getKey().getRegisteredName().equals("minecraft:" + enchantment))
                    .mapToInt(Map.Entry::getValue).findFirst().orElse(0);
        });
    }

    private void swap() {
        command("temper settings swappable_enchantments true");
        command("temper settings disable_enchantments false");
        give("hotbar.0", "diamond_pickaxe[enchantments={efficiency:3,fortune:2},temper:resting_enchantments={levels:{\"minecraft:silk_touch\":1}},"
                + "temper:progress={points:{\"minecraft:efficiency\":300,\"minecraft:fortune\":400}}]");
        give("hotbar.1", "netherite_sword[enchantments={sharpness:5,looting:3,sweeping_edge:3,unbreaking:5},"
                + "temper:resting_enchantments={levels:{\"minecraft:smite\":3,\"minecraft:bane_of_arthropods\":6}},"
                + "temper:progress={points:{\"minecraft:smite\":200}}]");
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(5);
        context.getInput().pressKey(InputConstants.KEY_Y);
        check("the key swaps the only choice on the held item at once", activeLevel(0, "silk_touch") == 1 && activeLevel(0, "fortune") == 0, screenName());
        shot("13-swapped-in-hand");

        openInventory();
        hover(slotOf(0), IMAGE_WIDTH, IMAGE_HEIGHT);
        check("the tooltip lists what rests", tooltip(slotOf(0)).stream().anyMatch(line -> line.contains("Fortune II (resting)")), tooltip(slotOf(0)));
        shot("14-resting");
        hover(slotOf(1), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("15-resting-pinnacle");
        context.getInput().pressKey(InputConstants.KEY_Y);
        context.waitTicks(5);
        check("with several choices the key asks", screenName().equals("ChooserScreen"), screenName());
        shot("16-chooser");
        context.getInput().pressKey(InputConstants.KEY_2);
        context.waitTicks(5);
        check("choosing one goes back to the inventory", screenName().equals("InventoryScreen"), screenName());
        check("and makes it active", activeLevel(1, "sharpness") == 0 && activeLevel(1, "smite") + activeLevel(1, "bane_of_arthropods") >= 3,
                tooltip(slotOf(1)));
        hover(slotOf(1), IMAGE_WIDTH, IMAGE_HEIGHT);
        shot("17-chosen");
        close();

        command("gamemode creative @a");
        context.runOnClient(client -> client.gui.setScreen(
                new CreativeModeInventoryScreen(client.player, client.player.connection.enabledFeatures(), false)));
        context.waitTicks(5);
        hover(slotOf(0), 195, 136);
        context.getInput().pressKey(InputConstants.KEY_Y);
        check("the key works in the creative inventory", activeLevel(0, "fortune") == 2, screenName());
        shot("18-creative");
        close();
        command("temper settings disable_enchantments true");
        command("gamemode survival @a");
    }

    /** They show from the start, for the server and for the player, and most pictures are easier to compare without. */
    private void hideBars() {
        context.runOnClient(client -> {
            for (KeyMapping key : client.options.keyMappings) {
                if (key.getName().equals("key.temper.toggle_progress")) {
                    check("the key for the bars starts unbound", key.isUnbound(), key.saveString());
                    key.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_U));
                }
            }
            KeyMapping.resetMapping();
        });
        command("temper settings always_show_progress false");
        context.getInput().pressKey(InputConstants.KEY_U);
        context.waitTicks(3);
    }

    private void showBars() {
        openInventory();
        hover(slotOf(0), IMAGE_WIDTH, IMAGE_HEIGHT);
        int without = tooltip(slotOf(0)).size();
        context.getInput().pressKey(InputConstants.KEY_U);
        context.waitTicks(3);
        check("the bars show without holding a key", tooltip(slotOf(0)).size() > without, tooltip(slotOf(0)));
        shot("19-bars-always");
        close();
        context.getInput().pressKey(InputConstants.KEY_U);
        context.waitTicks(3);
        shot("20-bars-off-again");
        openInventory();
        check("pressing it again hides them", tooltip(slotOf(0)).size() == without, tooltip(slotOf(0)));
        command("temper settings always_show_progress true");
        context.waitTicks(5);
        check("the server can show them to everyone", tooltip(slotOf(0)).size() > without, tooltip(slotOf(0)));
        close();
    }

    private void itemTypes(BlockPos table) {
        command("experience set @p 60 levels");
        give("hotbar.0", "mace[enchantments={unbreaking:2}]");
        give("hotbar.1", "lapis_lazuli 12");
        use(table);
        move(0, 0);
        move(1, 1);
        press("Blunted");
        check("a mace's Sharpness is called Blunted in its tooltip", tooltip(0).stream().anyMatch(line -> line.contains("Blunted I")), tooltip(0));
        hover(0, 210, 186);
        shot("21-blunted-mace");
        close();

        give("hotbar.2", "bow[enchantments={quick_charge:3}]");
        give("hotbar.3", "bow");
        give("weapon.offhand", "arrow 16");
        float quick = viewWhileDrawing(2, "22-quick-bow");
        float plain = viewWhileDrawing(3, "23-plain-bow");
        check("the view closes in faster with Quick Charge", quick < plain, quick + " and " + plain);
        shootWithoutArrows();
    }

    private void shootWithoutArrows() {
        // The bow drawn last is only let go of on the next tick.
        context.waitTicks(5);
        command("kill @e[type=arrow]");
        command("clear @p");
        give("hotbar.2", "bow[enchantments={infinity:1}]");
        give("hotbar.3", "bow");
        give("hotbar.4", "crossbow[enchantments={infinity:1,multishot:1}]");
        check("a bow with Infinity can be drawn without arrows", drawsAfterHolding(2, 25, "24-infinity-bow"), "");
        check("its arrow flies", arrowsShot() == 1, arrowsShot());
        check("a bow without it can't be drawn", !drawsAfterHolding(3, 10, "25-no-arrows"), "");
        command("temper settings infinity_needs_no_arrow false");
        check("nor one with it while the setting is off", !drawsAfterHolding(2, 10, "26-setting-off"), "");
        command("temper settings infinity_needs_no_arrow true");

        command("kill @e[type=arrow]");
        check("a crossbow with Infinity loads without arrows", drawsAfterHolding(4, 40, "27-infinity-crossbow"), "");
        context.waitTicks(5);
        check("it is loaded on the client too", context.computeOnClient(client -> CrossbowItem.isCharged(client.player.getMainHandItem())), "");
        drawsAfterHolding(4, 2, "28-crossbow-shot");
        check("with three arrows for Multishot", arrowsShot() == 3, arrowsShot());
        command("kill @e[type=arrow]");
    }

    /** Holds the use button for some ticks, and says whether the player was drawing or loading halfway through. */
    private boolean drawsAfterHolding(int hotbarSlot, int ticks, String picture) {
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(hotbarSlot));
        context.waitTicks(10);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(ticks / 2);
        boolean drawing = context.computeOnClient(client -> client.player.isUsingItem());
        shot(picture);
        context.waitTicks(ticks - ticks / 2);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(5);
        return drawing;
    }

    private long arrowsShot() {
        return context.computeOnClient(client -> client.level.getEntitiesOfClass(AbstractArrow.class, client.player.getBoundingBox().inflate(64)).size());
    }

    /** How far the view has closed in a few ticks into drawing the bow in this slot. */
    private float viewWhileDrawing(int hotbarSlot, String picture) {
        context.runOnClient(client -> {
            client.gameMode.releaseUsingItem(client.player);
            client.player.getInventory().setSelectedSlot(hotbarSlot);
        });
        context.waitTicks(10);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(9);
        float view = context.computeOnClient(client -> client.player.getFieldOfViewModifier(true, 1.0F));
        shot(picture);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        return view;
    }

    private static Button find(ContainerEventHandler container, String label) {
        for (GuiEventListener child : container.children()) {
            if (child instanceof Button button && button.getMessage().getString().contains(label)) {
                return button;
            }
            Button nested = child instanceof ContainerEventHandler handler ? find(handler, label) : null;
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    void press(String label) {
        boolean pressed = context.computeOnClient(client -> {
            Button button = find(client.gui.screen(), label);
            if (button != null) {
                button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
            }
            return button != null;
        });
        check("the screen has a row for " + label, pressed, "");
        context.waitTicks(10);
    }
}
