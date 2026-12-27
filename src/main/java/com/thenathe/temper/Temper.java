package com.thenathe.temper;

import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.command.TemperCommand;
import com.thenathe.temper.compat.SwiftFlight;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.config.UnknownNames;
import com.thenathe.temper.curse.WornCurses;
import com.thenathe.temper.deeds.Deeds;
import com.thenathe.temper.durability.EnchantmentDefinitions;
import com.thenathe.temper.enchantment.FreezeEffect;
import com.thenathe.temper.gilded.GildedUpgrade;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.leveling.ProgressEvents;
import com.thenathe.temper.loot.AddedRolls;
import com.thenathe.temper.network.TemperNetworking;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRecipe;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import com.thenathe.temper.pinnacle.RainbowNames;
import com.thenathe.temper.pinnacle.behaviour.WornPinnacles;
import com.thenathe.temper.repair.AnvilBlockRepair;
import com.thenathe.temper.repair.ClickToMend;
import com.thenathe.temper.repair.FieldRepairKit;
import com.thenathe.temper.repair.MendingFromMaterial;
import com.thenathe.temper.table.TemperTableMenu;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Temper implements ModInitializer {
    public static final String ID = "temper";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);
    private static final int TICKS_BETWEEN_COUNTS = 100;
    private static final int TICKS_BETWEEN_CONVERSIONS = 20;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        TemperConfig.loadBetweenWorlds();
        TemperComponents.register();
        TemperTriggers.register();
        TemperTableMenu.register();
        PinnacleTemplate.register();
        PinnacleRecipe.register();
        RainbowNames.register();
        TemperNetworking.register();
        ProgressEvents.register();
        WornCurses.register();
        EnchantmentDefinitions.register();
        AddedRolls.register();
        WornPinnacles.register();
        FreezeEffect.register();
        FieldRepairKit.register();
        AnvilBlockRepair.register();
        ClickToMend.register();
        MendingFromMaterial.register();
        Deeds.register();
        HistoryKeeper.register();
        GildedUpgrade.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> TemperCommand.register(dispatcher));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.insertAfter(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, PinnacleTemplate.ITEM));
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                UnknownNames.problems().forEach(problem -> LOGGER.warn("config/temper.json: {}", problem)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> TemperConfig.loadBetweenWorlds());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % TICKS_BETWEEN_COUNTS == 0) {
                server.getPlayerList().getPlayers().forEach(Pinnacle::countCarried);
            }
            if (server.getTickCount() % TICKS_BETWEEN_CONVERSIONS == 0) {
                server.getPlayerList().getPlayers().forEach(SwiftFlight::convertWithin);
            }
        });
    }
}
