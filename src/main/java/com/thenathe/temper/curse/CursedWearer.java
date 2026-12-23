package com.thenathe.temper.curse;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.CustomEnchantment;
import com.thenathe.temper.enchantment.CustomEnchantments;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** What curses do to whoever wears or holds the item: Weight, Hunger, Recklessness and Vampiric. */
public final class CursedWearer {
    static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final Identifier WEIGHT = Temper.id("curse/weight");
    private static final Identifier HUNGER = Temper.id("curse/hunger");
    private static final Identifier VAMPIRIC = Temper.id("curse/vampiric");

    private CursedWearer() {
    }

    /**
     * Brings the attributes in line with what is worn and held now, and with the settings. The game's own way, in the
     * enchantment's data, would count every Vampiric piece and leave the attribute behind when a curse is switched off.
     */
    public static void updateAttributes(LivingEntity entity) {
        int heavy = piecesWith(entity, CustomEnchantments.WEIGHT);
        boolean vampiric = piecesWith(entity, CustomEnchantments.VAMPIRIC) > 0;
        boolean hungry = CustomEnchantments.level(entity.getMainHandItem(), CustomEnchantments.HUNGER) > 0;
        set(entity, Attributes.MOVEMENT_SPEED, WEIGHT, -heavy * share(Settings.CURSE_WEIGHT_SLOWDOWN_PERCENT), Operation.ADD_MULTIPLIED_BASE);
        set(entity, Attributes.KNOCKBACK_RESISTANCE, WEIGHT, heavy * share(Settings.CURSE_WEIGHT_KNOCKBACK_PERCENT), Operation.ADD_VALUE);
        set(entity, Attributes.BLOCK_BREAK_SPEED, HUNGER, hungry ? share(Settings.CURSE_HUNGER_MINING_PERCENT) : 0, Operation.ADD_MULTIPLIED_TOTAL);
        set(entity, Attributes.MAX_HEALTH, VAMPIRIC, vampiric ? -TemperConfig.get(Settings.CURSE_VAMPIRIC_HEALTH) : 0, Operation.ADD_VALUE);
    }

    private static int piecesWith(LivingEntity entity, CustomEnchantment curse) {
        int pieces = 0;
        for (EquipmentSlot slot : ARMOR) {
            if (CustomEnchantments.level(entity.getItemBySlot(slot), curse) > 0) {
                pieces++;
            }
        }
        return pieces;
    }

    private static void set(LivingEntity entity, Holder<Attribute> attribute, Identifier id, double amount, Operation operation) {
        if (amount == 0 && !entity.getAttributes().hasModifier(attribute, id)) {
            return;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier present = instance.getModifier(id);
        if (amount == 0) {
            instance.removeModifier(id);
        } else if (present == null || present.amount() != amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static double share(Setting<Integer> percent) {
        return TemperConfig.get(percent) / 100.0;
    }

    /** Recklessness, on the weapon the blow came from and in the hands of whoever takes it. */
    public static float damage(LivingEntity victim, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return damage;
        }
        float more = (float) (1 + share(Settings.CURSE_RECKLESSNESS_PERCENT));
        float result = damage;
        ItemStack weapon = source.is(DamageTypes.THORNS) ? null : source.getWeaponItem();
        if (weapon != null && isReckless(weapon)) {
            result *= more;
        }
        return isReckless(victim.getMainHandItem()) || isReckless(victim.getOffhandItem()) ? result * more : result;
    }

    private static boolean isReckless(ItemStack stack) {
        return CustomEnchantments.level(stack, CustomEnchantments.RECKLESSNESS) > 0;
    }

    /** What a blow can still take from someone: overkill feeds nobody. */
    public static float vitality(LivingEntity entity) {
        return entity.getHealth() + entity.getAbsorptionAmount();
    }

    /** Vampiric: a share of what a melee blow took goes to whoever dealt it. */
    public static void feed(DamageSource source, float taken) {
        boolean melee = source.isDirect() && !source.is(DamageTypes.THORNS) && !source.is(DamageTypeTags.IS_EXPLOSION);
        if (taken > 0 && melee && source.getEntity() instanceof LivingEntity attacker && attacker.isAlive()
                && piecesWith(attacker, CustomEnchantments.VAMPIRIC) > 0) {
            attacker.heal((float) (taken * share(Settings.CURSE_VAMPIRIC_HEAL_PERCENT)));
        }
    }
}
