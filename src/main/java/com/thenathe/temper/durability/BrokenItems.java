package com.thenathe.temper.durability;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Items that Mending kept in place at zero durability. Being broken isn't stored: it is simply having no durability
 * left, so whatever repairs the item restores it.
 */
public final class BrokenItems {
    private BrokenItems() {
    }

    public static boolean isBroken(ItemStack stack) {
        return stack.isBroken();
    }

    /**
     * Whether the name says so. Wings already stop working with one point left, and never lose that one. Armour with
     * wings attached, which other mods make, still protects at that point.
     */
    public static boolean looksBroken(ItemStack stack) {
        boolean justWings = stack.has(DataComponents.GLIDER) && !stack.is(TemperTags.LEVELS_AS_ARMOR);
        return isBroken(stack) || justWings && stack.nextDamageWillBreak();
    }

    /** Whether using the item does nothing. Broken armour can still be put on. */
    public static boolean refusesUse(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return isBroken(stack) && (equippable == null || !equippable.swappable());
    }

    /** Whether the item stays when it runs out of durability, rather than disappearing as in vanilla. */
    public static boolean staysWhenBroken(ItemStack stack) {
        boolean mendingKeepsIt = TemperConfig.get(Settings.MENDING).keepsBroken();
        // Until a new Mending mode has been taken up, the world may still run on one that doesn't go with it.
        return mendingKeepsIt ? MendingRepair.levelOn(stack) > 0 || PvpArmorWear.isWearing(stack)
                : TemperConfig.get(Settings.BROKEN_FOR_ALL) || PvpArmorWear.isWearing(stack);
    }

    /**
     * Creatures look at the held item themselves: a sheep at shears, a creeper at a fire starter. They never ask the
     * item, so a broken one has to be turned away before they see it. Everything else a hand can do still works.
     */
    public static boolean isBrokenToolFor(Entity entity, ItemStack stack) {
        if (!isBroken(stack)) {
            return false;
        }
        return stack.is(Items.SHEARS) && entity instanceof Shearable shearable && shearable.readyForShearing()
                || stack.is(Items.BRUSH) && entity instanceof Armadillo
                || stack.is(ItemTags.CREEPER_IGNITERS) && (entity instanceof Creeper || entity instanceof SulfurCube cube && cube.canExplode())
                || stack.is(ItemTags.AXES) && entity instanceof CopperGolem;
    }
}
