package com.thenathe.temper.client;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import com.thenathe.temper.repair.FieldRepairKit;
import com.thenathe.temper.repair.RepairMath;
import com.thenathe.temper.repair.RepairOption;
import com.thenathe.temper.repair.RepairTable;
import com.thenathe.temper.trading.UnidentifiedBooks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Lines Temper adds around an item's own tooltip. */
final class ItemTooltips {
    private static final int MATERIALS_NAMED = 2;

    private ItemTooltips() {
    }

    static void add(ItemStack stack, Item.TooltipContext context, List<Component> lines) {
        if (UnidentifiedBooks.isUnidentified(stack)) {
            lines.add(afterName(lines), Component.translatable("temper.tooltip.unidentified").withStyle(ChatFormatting.GRAY));
        }
        if (stack.is(FieldRepairKit.ITEM)) {
            lines.add(afterName(lines), Component.translatable("temper.kit.usage").withStyle(ChatFormatting.GRAY));
        }
        HolderLookup.Provider registries = context.registries();
        if (Pinnacle.isPreview(stack)) {
            lines.add(afterName(lines), Component.translatable("temper.tooltip.pinnacle_preview").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (registries != null && Pinnacle.isReady(stack, registries)) {
            lines.add(afterName(lines), readyMarker(stack, registries));
        }
        if (EnchantmentTooltips.isShowingProgress() && TemperConfig.get(Settings.MATERIAL_REPAIR)) {
            for (RepairOption option : RepairTable.optionsFor(stack)) {
                lines.add(repairLine(stack, option));
            }
        }
        HistoryTooltip.add(stack, lines);
    }

    private static int afterName(List<Component> lines) {
        return Math.min(1, lines.size());
    }

    static Component readyMarker(ItemStack stack, HolderLookup.Provider registries) {
        MutableComponent line = Component.empty();
        for (String icon : icons(stack, registries)) {
            line.append(TooltipGlyphs.icon(icon)).append(" ");
        }
        return line.append(Component.translatable("temper.tooltip.pinnacle_ready").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static List<String> icons(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.is(ItemTags.AXES)) {
            boolean combat = Pinnacle.serves(stack, Purpose.COMBAT, registries);
            boolean utility = Pinnacle.serves(stack, Purpose.UTILITY, registries);
            if (combat && utility) {
                return List.of(TooltipGlyphs.SWORD, TooltipGlyphs.PICKAXE);
            }
            return List.of(combat ? TooltipGlyphs.SWORD : TooltipGlyphs.PICKAXE);
        }
        if (stack.is(ItemTags.ARMOR_ENCHANTABLE) || stack.has(DataComponents.EQUIPPABLE)) {
            return List.of(TooltipGlyphs.CHESTPLATE);
        }
        return List.of(stack.is(TemperTags.WEAPONS) ? TooltipGlyphs.SWORD : TooltipGlyphs.PICKAXE);
    }

    private static Component repairLine(ItemStack stack, RepairOption option) {
        int needed = RepairMath.unitsFor(stack.getDamageValue(), stack.getMaxDamage(), option.units());
        String key = needed > 0 ? "temper.tooltip.repair_now" : "temper.tooltip.repair";
        return Component.translatable(key, option.units(), materialName(option.materials()), needed).withStyle(ChatFormatting.DARK_GRAY);
    }

    private static Component materialName(HolderSet<Item> materials) {
        TagKey<Item> tag = materials.unwrapKey().orElse(null);
        if (tag != null && tag.equals(ItemTags.PLANKS)) {
            return Component.translatable("temper.tooltip.planks");
        }
        MutableComponent names = Component.empty();
        List<ItemStack> examples = materials.stream().limit(MATERIALS_NAMED).map(ItemStack::new).toList();
        for (int i = 0; i < examples.size(); i++) {
            if (i > 0) {
                names.append(Component.translatable("temper.tooltip.or"));
            }
            names.append(examples.get(i).getHoverName());
        }
        return names;
    }
}
