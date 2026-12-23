package com.thenathe.temper.curse;

import com.thenathe.temper.station.CurseCleanser;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.BlockHitResult;

/** Armour with Curse of Binding: it stays on through death, and an amethyst shard on a grindstone frees whoever wears it. */
public final class WornCurses {
    private WornCurses() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(WornCurses::useOnGrindstone);
        ServerPlayerEvents.COPY_FROM.register(WornCurses::comeBack);
    }

    /**
     * Takes what stays on out of the inventory before the rest drops, so that nothing which collects a dying player's
     * items gets to see it. What Curse of Vanishing destroys isn't spared.
     */
    public static Map<EquipmentSlot, ItemStack> setAside(Player player) {
        Map<EquipmentSlot, ItemStack> kept = new EnumMap<>(EquipmentSlot.class);
        if (!Curses.areBargains()) {
            return kept;
        }
        for (EquipmentSlot slot : CursedWearer.ARMOR) {
            ItemStack worn = player.getInventory().getItem(inventoryIndex(slot));
            if (Curses.isBound(worn) && !EnchantmentHelper.has(worn, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                kept.put(slot, player.getInventory().removeItemNoUpdate(inventoryIndex(slot)));
            }
        }
        return kept;
    }

    public static void putBack(Player player, Map<EquipmentSlot, ItemStack> kept) {
        kept.forEach((slot, stack) -> player.getInventory().setItem(inventoryIndex(slot), stack));
    }

    /** Doesn't ask the setting: whatever is still on the old body would be lost. */
    private static void comeBack(ServerPlayer before, ServerPlayer after, boolean alive) {
        if (alive) {
            return;
        }
        for (EquipmentSlot slot : CursedWearer.ARMOR) {
            int index = inventoryIndex(slot);
            ItemStack worn = before.getInventory().getItem(index);
            if (Curses.isBound(worn) && after.getInventory().getItem(index).isEmpty()) {
                after.getInventory().setItem(index, worn);
            }
        }
    }

    private static int inventoryIndex(EquipmentSlot slot) {
        return slot.getIndex(Inventory.INVENTORY_SIZE);
    }

    private static InteractionResult useOnGrindstone(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack shard = player.getItemInHand(hand);
        if (player.isSpectator() || player.isSecondaryUseActive() || !CurseCleanser.isOn() || !CurseCleanser.isShard(shard)
                || !level.getBlockState(hit.getBlockPos()).is(Blocks.GRINDSTONE)) {
            return InteractionResult.PASS;
        }
        Optional<EquipmentSlot> bound = CursedWearer.ARMOR.stream().filter(slot -> Curses.isBound(player.getItemBySlot(slot))).findFirst();
        if (bound.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack worn = player.getItemBySlot(bound.get());
            shard.consume(1, player);
            player.getInventory().setItem(inventoryIndex(bound.get()), CurseCleanser.cleanse(worn, level.registryAccess()));
            CurseCleanser.giveEchoShard(worn, player);
            level.levelEvent(LevelEvent.SOUND_GRINDSTONE_USED, hit.getBlockPos(), 0);
        }
        return InteractionResult.SUCCESS;
    }
}
