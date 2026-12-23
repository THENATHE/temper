package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** Sharpness VI: Butcher on a sword, Beheading on an axe. On anything else it is a stronger Sharpness. */
public final class SharpnessPinnacles {
    /** The creatures with a head to take. The ender dragon has one too, but leaves nothing when it dies. */
    private static final Map<EntityType<?>, Item> HEADS = Map.of(
            EntityTypes.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityTypes.SKELETON, Items.SKELETON_SKULL,
            EntityTypes.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL,
            EntityTypes.CREEPER, Items.CREEPER_HEAD,
            EntityTypes.PIGLIN, Items.PIGLIN_HEAD);

    private SharpnessPinnacles() {
    }

    /** Drops what the creature's loot table gives, and what the weapon that killed it adds. */
    public static void drop(LivingEntity slain, ServerLevel level, DamageSource source, Runnable loot) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || !BehaviourPinnacles.has(weapon, Enchantments.SHARPNESS)) {
            loot.run();
        } else if (weapon.is(ItemTags.SWORDS)) {
            butcher(slain, level, KillDrops.collect(loot));
        } else {
            loot.run();
            behead(slain, level);
        }
    }

    /** One more of each kind of meat. */
    private static void butcher(LivingEntity slain, ServerLevel level, List<Entity> drops) {
        List<ItemStack> meats = new ArrayList<>();
        for (Entity drop : drops) {
            if (drop instanceof ItemEntity item && isMeat(item.getItem())
                    && meats.stream().noneMatch(meat -> ItemStack.isSameItemSameComponents(meat, item.getItem()))) {
                meats.add(item.getItem().copyWithCount(1));
            }
        }
        meats.forEach(meat -> slain.spawnAtLocation(level, meat));
    }

    private static boolean isMeat(ItemStack stack) {
        return stack.is(TemperTags.BUTCHERED_MEATS) && !stack.is(Items.ROTTEN_FLESH);
    }

    private static void behead(LivingEntity slain, ServerLevel level) {
        Item head = HEADS.get(slain.getType());
        if (head != null && level.getRandom().nextInt(100) < TemperConfig.get(Settings.PINNACLE_BEHEADING_PERCENT)) {
            slain.spawnAtLocation(level, new ItemStack(head));
        }
    }
}
