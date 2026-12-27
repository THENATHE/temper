package com.thenathe.temper.gametest;

import com.mojang.authlib.GameProfile;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.swapping.RestingEnchantments;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A player at a workplace: makes items, works menus the way a client's clicks do, and reads the outcome. */
final class Bench implements AutoCloseable {
    final GameTestHelper helper;
    ServerPlayer player;
    private final EmbeddedChannel channel;

    Bench(GameTestHelper helper) {
        this.helper = helper;
        String name = "Smith" + UUID.randomUUID().toString().substring(0, 6);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
        player.snapTo(position.x, position.y, position.z, 0, 0);
        player.setOnGround(true);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
    }

    @Override
    public void close() {
        player.level().getServer().getPlayerList().remove(player);
        channel.finishAndReleaseAll();
    }

    /** Brings the player back to the workplace after dying. */
    void respawn() {
        Vec3 position = player.position();
        player.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        player = player.connection.player;
        player.teleportTo(helper.getLevel(), position.x, position.y, position.z, Set.of(), 0, 0, false);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
    }

    /** Runs a command as this player, who counts as an operator for it. */
    void command(String command) {
        var server = player.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(player).withPosition(player.position()), command);
    }

    /** Runs {@code body} with one setting changed, and puts the settings back whatever happens. */
    static <T> void with(Setting<T> setting, T value, Runnable body) {
        with(values -> values.with(setting, value), body);
    }

    static void with(UnaryOperator<SettingValues> change, Runnable body) {
        SettingValues before = TemperConfig.values();
        TemperConfig.use(change.apply(before));
        try {
            body.run();
        } finally {
            TemperConfig.use(before);
        }
    }

    /**
     * For tests that count on Unbreaking staying as it is, which upgrades only leave alone where V never wears, and on
     * Thorns doing so, which they only leave alone while its behaviour is off.
     */
    static void withUnbreakingLeftAlone(Runnable body) {
        List<Identifier> excluded = new ArrayList<>(TemperConfig.get(Settings.PINNACLE_EXCLUDED));
        excluded.add(Enchantments.UNBREAKING.identifier());
        with(values -> values.with(Settings.PINNACLE_EXCLUDED, excluded).with(WornPinnacleGameTests.switchOf(Enchantments.THORNS), false), body);
    }

    Holder<Enchantment> enchantment(ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    /** An item with enchantments given as key, level, key, level. */
    @SuppressWarnings("unchecked")
    ItemStack item(Item item, Object... enchantments) {
        ItemStack stack = new ItemStack(item);
        EnchantmentHelper.updateEnchantments(stack, levels -> {
            for (int i = 0; i < enchantments.length; i += 2) {
                levels.set(enchantment((ResourceKey<Enchantment>) enchantments[i]), (Integer) enchantments[i + 1]);
            }
        });
        return stack;
    }

    ItemStack hold(ItemStack stack) {
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        return stack;
    }

    /** Mines a block in front of the player with the held item and collects what it leaves, without picking it up. */
    ItemStack mine(BlockPos pos) {
        player.gameMode.destroyBlock(helper.absolutePos(pos));
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1));
        dropped.forEach(ItemEntity::discard);
        return dropped.isEmpty() ? ItemStack.EMPTY : dropped.getFirst().getItem();
    }

    int resting(ItemStack stack, ResourceKey<Enchantment> key) {
        return RestingEnchantments.on(stack).of(key);
    }

    /** Switches one off the way 0.5.0 could, which allowed it for all but curses. */
    void switchOffAsBefore(ItemStack stack, ResourceKey<Enchantment> key) {
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(stack).levels());
        Set<ResourceKey<Enchantment>> off = new HashSet<>(RestingEnchantments.on(stack).switchedOff());
        resting.put(key, level(stack, key));
        off.add(key);
        RestingEnchantments.put(stack, resting, off);
        EnchantmentHelper.updateEnchantments(stack, levels -> levels.set(enchantment(key), 0));
    }

    int level(ItemStack stack, ResourceKey<Enchantment> key) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment(key));
    }

    static int points(ItemStack stack, ResourceKey<Enchantment> key) {
        return ItemProgress.get(stack).of(key);
    }

    ContainerLevelAccess access() {
        return ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 3)));
    }

    <M extends AbstractContainerMenu> M open(M menu) {
        player.containerMenu = menu;
        return menu;
    }

    static int nextMenuId() {
        return 77;
    }

    /** Clicks a slot with an empty cursor and gives back what was picked up. */
    ItemStack pickUp(AbstractContainerMenu menu, int slot) {
        menu.clicked(slot, 0, ContainerInput.PICKUP, player);
        ItemStack carried = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        return carried;
    }

    void shiftClick(AbstractContainerMenu menu, int slot) {
        menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
    }

    /** The first item of this kind the player carries. */
    ItemStack carried(Item item) {
        for (ItemStack stack : player.getInventory()) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    void equal(Object actual, Object expected, String what) {
        helper.assertTrue(Objects.equals(actual, expected), what + ": expected " + expected + ", was " + actual);
    }

    void isTrue(boolean condition, String what) {
        helper.assertTrue(condition, what);
    }
}
