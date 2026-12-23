package com.thenathe.temper.repair;

import com.thenathe.temper.Temper;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Repairs what is in the other hand with a piece of its material, for less than an anvil would make of it. */
public final class FieldRepairKit extends Item {
    private static final int USES = 24;
    private static final int TICKS_BETWEEN_USES = 20;
    private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, Temper.id("field_repair_kit"));

    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY, new FieldRepairKit(new Item.Properties().setId(KEY).durability(USES)));

    private FieldRepairKit(Properties properties) {
        super(properties);
    }

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.insertAfter(Items.BRUSH, ITEM));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack item = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        List<RepairOption> options = RepairTable.optionsFor(item);
        if (!TemperConfig.get(Settings.FIELD_REPAIR_KIT) || !item.isDamaged() || options.isEmpty()) {
            return InteractionResult.PASS;
        }
        Optional<CarriedMaterial.Piece> piece = CarriedMaterial.find(player, item, option -> true);
        if (piece.isEmpty() && !player.hasInfiniteMaterials()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(Component.translatable("temper.kit.needs", exampleOf(options.getFirst())));
            }
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            int full = RepairMath.perUnit(item.getMaxDamage(), piece.map(CarriedMaterial.Piece::option).orElse(options.getFirst()).units());
            piece.ifPresent(found -> found.material().consume(1, player));
            CarriedMaterial.restore(serverPlayer, item, RepairMath.partOf(full, TemperConfig.get(Settings.FIELD_REPAIR_PERCENT)));
            level.playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
            TemperTriggers.USED_KIT.trigger(serverPlayer, 1);
            player.awardStat(Stats.ITEM_USED.get(this));
            ItemStack kit = player.getItemInHand(hand);
            player.getCooldowns().addCooldown(kit, TICKS_BETWEEN_USES);
            kit.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private static Component exampleOf(RepairOption option) {
        return option.materials().stream().findFirst().map(material -> new ItemStack(material).getHoverName()).orElse(Component.empty());
    }
}
