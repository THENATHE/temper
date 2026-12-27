package com.thenathe.temper.compat;

import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The elytra inside a chestplate that Vanilla+ Features joined it to. That mod keeps the whole item in the chestplate's
 * custom data, for a grindstone to give back.
 */
public final class AttachedElytra {
    private static final String JOINED = "vanilla_plus_features:armored_elytra";
    private static final String ELYTRA = "elytra";

    private AttachedElytra() {
    }

    /** The level of an enchantment on the elytra inside, or 0. Read from the saved form, because flying asks every tick. */
    public static int level(ItemStack chestplate, ResourceKey<Enchantment> enchantment) {
        CustomData data = chestplate.get(DataComponents.CUSTOM_DATA);
        if (data == null || !chestplate.has(DataComponents.GLIDER)) {
            return 0;
        }
        return data.copyTag().getCompoundOrEmpty(JOINED).getCompoundOrEmpty(ELYTRA).getCompoundOrEmpty("components")
                .getCompoundOrEmpty("minecraft:enchantments").getIntOr(enchantment.identifier().toString(), 0);
    }

    /** A copy of the elytra inside, as it was when it was joined and with what it has learnt since; empty if there is none. */
    public static ItemStack read(ItemStack chestplate, HolderLookup.Provider registries) {
        CustomData data = chestplate.get(DataComponents.CUSTOM_DATA);
        if (data == null || !chestplate.has(DataComponents.GLIDER)) {
            return ItemStack.EMPTY;
        }
        return parse(data.copyTag().getCompoundOrEmpty(JOINED), registries.createSerializationContext(NbtOps.INSTANCE));
    }

    private static ItemStack parse(CompoundTag joined, RegistryOps<Tag> ops) {
        return ItemStack.CODEC.parse(ops, joined.getCompoundOrEmpty(ELYTRA)).result().orElse(ItemStack.EMPTY);
    }

    /** Changes the elytra inside. One that can't be read or saved again stays as it is. */
    public static void update(ItemStack chestplate, HolderLookup.Provider registries, Consumer<ItemStack> change) {
        CompoundTag data = chestplate.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag joined = data.getCompoundOrEmpty(JOINED);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ItemStack before = parse(joined, ops);
        if (before.isEmpty()) {
            return;
        }
        ItemStack after = before.copy();
        change.accept(after);
        if (!ItemStack.matches(before, after)) {
            ItemStack.CODEC.encodeStart(ops, after).result().ifPresent(saved -> {
                joined.put(ELYTRA, saved);
                chestplate.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            });
        }
    }
}
