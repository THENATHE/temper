package com.thenathe.temper;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.durability.UnbreakingRule;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.enchantment.EffectiveLevels;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * What an enchantment does, in a line, the way Temper and its settings make it work. Those shown under another name are
 * left to {@link EnchantmentNames#ownDescription}, which also says what they really are.
 */
public final class EnchantmentDescriptions {
    private EnchantmentDescriptions() {
    }

    /**
     * One line for what it does and, if an upgrade taught it something, a second one for that. Empty for another mod's
     * enchantment that comes without a description.
     *
     * @param level 0 for one that isn't on the item yet
     */
    public static List<Component> of(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        List<Component> lines = new ArrayList<>();
        basic(stack, enchantment, level).ifPresent(lines::add);
        BehaviourPinnacles.nameAt(enchantment, stack, level)
                .ifPresent(name -> lines.add(Component.translatable("temper.pinnacle." + name + ".desc")));
        return lines;
    }

    private static Optional<Component> basic(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        Identifier id = enchantment.unwrapKey().map(key -> key.identifier()).orElse(null);
        if (id == null) {
            return Optional.empty();
        }
        if (DisabledEnchantments.isDisabled(enchantment) || CustomEnchantments.isSwitchedOff(enchantment)) {
            return Optional.of(Component.translatable("temper.enchantment.switched_off"));
        }
        if (enchantment.is(Enchantments.MENDING)) {
            return Optional.of(mending(level));
        }
        if (enchantment.is(Enchantments.UNBREAKING)) {
            return Optional.of(unbreaking(EffectiveLevels.of(enchantment, stack, level)));
        }
        String key = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
                ? vanillaKey(enchantment, id.getPath(), level)
                : id.toLanguageKey("enchantment", "desc");
        return Language.getInstance().has(key) ? Optional.of(Component.translatable(key)) : Optional.empty();
    }

    private static String vanillaKey(Holder<Enchantment> enchantment, String name, int level) {
        if (enchantment.is(EnchantmentTags.CURSE) && Curses.areBargains()) {
            return "temper.curse." + name + ".desc";
        }
        if (enchantment.is(Enchantments.IMPALING) && TemperConfig.get(Settings.IMPALING_HURTS_WET_TARGETS)) {
            return "temper.enchantment.impaling.wet.desc";
        }
        if (enchantment.is(Enchantments.FEATHER_FALLING) && TemperConfig.get(Settings.FEATHER_FALLING_SPARES_FARMLAND)) {
            return "temper.enchantment.feather_falling.farmland.desc";
        }
        if (enchantment.is(Enchantments.SILK_TOUCH) && Pinnacle.isRaised(enchantment, level)) {
            return "temper.enchantment.silk_touch.raised.desc";
        }
        return "temper.enchantment." + name + ".desc";
    }

    private static Component mending(int level) {
        MendingMode mode = TemperConfig.get(Settings.MENDING);
        String variant;
        if (mode == MendingMode.VANILLA) {
            variant = "vanilla";
        } else if (mode.experienceShare(level) == 1) {
            variant = "keeps_and_repairs";
        } else if (mode.experienceShare(level) > 0) {
            variant = "keeps_and_repairs_a_little";
        } else {
            variant = mode == MendingMode.GROWS ? "grows" : "keeps";
        }
        Component description = Component.translatable("temper.enchantment.mending." + variant + ".desc");
        return TemperConfig.get(Settings.MENDING_FROM_MATERIAL)
                ? Component.translatable("temper.enchantment.mending.from_material.desc", description)
                : description;
    }

    private static Component unbreaking(int level) {
        if (level == 0 || !TemperConfig.get(Settings.UNBREAKING_UP_TO_FIVE)) {
            return Component.translatable("temper.enchantment.unbreaking.desc");
        }
        int percent = Math.round(100 * UnbreakingRule.chanceToIgnore(level, TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS)));
        if (percent == 0) {
            return Component.translatable("temper.enchantment.unbreaking.first.desc");
        }
        return percent == 100 ? Component.translatable("temper.enchantment.unbreaking.never.desc")
                : Component.translatable("temper.enchantment.unbreaking.percent.desc", percent);
    }
}
