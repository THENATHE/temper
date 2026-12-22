package com.thenathe.temper.gametest;

import com.mojang.authlib.GameProfile;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ItemProgress;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A player at a workplace: makes items, works menus the way a client's clicks do, and reads the outcome. */
final class Bench implements AutoCloseable {
    final GameTestHelper helper;
    final ServerPlayer player;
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

    /** Runs {@code body} with one setting changed, and puts the settings back whatever happens. */
    static <T> void with(Setting<T> setting, T value, Runnable body) {
        var before = TemperConfig.values();
        TemperConfig.use(before.with(setting, value));
        try {
            body.run();
        } finally {
            TemperConfig.use(before);
        }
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
