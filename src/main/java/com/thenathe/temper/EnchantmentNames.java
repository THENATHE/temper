package com.thenathe.temper;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.EffectiveLevels;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * The names Temper's tooltips, screens and messages show for enchantments, which depend on the item. A mace has no edge, so
 * its Sharpness is shown as Blunted, and a pinnacle can give an enchantment a name of its own. Nothing here is ever
 * stored, so the item, commands and other mods only know the real enchantment.
 */
public final class EnchantmentNames {
    private EnchantmentNames() {
    }

    /** The name without a level. */
    public static Component of(ItemStack stack, Holder<Enchantment> enchantment) {
        return pinnacleKey(stack, enchantment, levelOn(stack, enchantment)).<Component>map(Component::translatable)
                .orElseGet(() -> withoutPinnacle(stack, enchantment));
    }

    /** @param name what the game would call the enchantment, level included; kept unless the item calls for another */
    public static Component rename(ItemStack stack, Holder<Enchantment> enchantment, int level, Component name) {
        boolean renamed = isBlunted(stack, enchantment) || pinnacleKey(stack, enchantment, level).isPresent();
        return renamed ? full(stack, enchantment, level) : name;
    }

    /** The name with its level, in the colour the game gives it. The name of a pinnacle says enough without a level. */
    public static Component full(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        Optional<String> pinnacle = pinnacleKey(stack, enchantment, level);
        if (pinnacle.isPresent()) {
            return Component.translatable(pinnacle.get()).withStyle(ChatFormatting.GRAY);
        }
        if (!isBlunted(stack, enchantment)) {
            return Enchantment.getFullname(enchantment, level);
        }
        return withoutPinnacle(stack, enchantment).copy().withStyle(ChatFormatting.GRAY)
                .append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + level));
    }

    /**
     * What an enchantment that is shown under another name does, and which one it really is, at the level it works at.
     * Takes the place of the ordinary description.
     */
    public static Optional<Component> ownDescription(ItemStack stack, Holder<Enchantment> enchantment) {
        int level = levelOn(stack, enchantment);
        Optional<String> key = pinnacleKey(stack, enchantment, level)
                .or(() -> isBlunted(stack, enchantment) ? Optional.of("temper.enchantment.blunted") : Optional.empty());
        return key.map(shown -> Component.translatable("temper.enchantment.really", Component.translatable(shown + ".desc"),
                realName(stack, enchantment, level)));
    }

    /** Without a level for one that isn't on the item yet. */
    private static String realName(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        Component name = level == 0 ? enchantment.value().description()
                : Enchantment.getFullname(enchantment, EffectiveLevels.of(enchantment, stack, level));
        return name.getString();
    }

    private static Component withoutPinnacle(ItemStack stack, Holder<Enchantment> enchantment) {
        return isBlunted(stack, enchantment) ? Component.translatable("temper.enchantment.blunted") : enchantment.value().description();
    }

    private static boolean isBlunted(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.SHARPNESS) && stack.is(ItemTags.MACE_ENCHANTABLE) && TemperConfig.get(Settings.BLUNTED_MACES);
    }

    private static Optional<String> pinnacleKey(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        return BehaviourPinnacles.shownName(enchantment, stack, level).map(name -> "temper.pinnacle." + name);
    }

    /** Its level on the item, active or at rest, or 0. */
    public static int levelOn(ItemStack stack, Holder<Enchantment> enchantment) {
        int active = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
        return active > 0 ? active : enchantment.unwrapKey().map(RestingEnchantments.on(stack)::of).orElse(0);
    }
}
