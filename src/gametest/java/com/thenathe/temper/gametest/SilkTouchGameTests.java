package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Silk Touch II, which picks up blocks that nothing else does. */
public class SilkTouchGameTests {
    private static final BlockPos BLOCK = new BlockPos(2, 2, 3);
    private static final BlockPos FLOOR = new BlockPos(4, 1, 3);

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.SILK_TOUCH_PINNACLE, true, () -> test.accept(bench));
        }
        helper.succeed();
    }

    private static void holdPickaxe(Bench bench, int silkTouch) {
        bench.hold(bench.item(Items.NETHERITE_PICKAXE, Enchantments.EFFICIENCY, 5, Enchantments.SILK_TOUCH, silkTouch));
    }

    private static ItemStack mine(Bench bench, Block block) {
        bench.helper.setBlock(BLOCK, block);
        return bench.mine(BLOCK);
    }

    private static ItemStack mineSpawner(Bench bench) {
        bench.helper.setBlock(BLOCK, Blocks.SPAWNER);
        spawner(bench, BLOCK).setEntityId(EntityTypes.BLAZE, bench.helper.getLevel().getRandom());
        return bench.mine(BLOCK);
    }

    private static SpawnerBlockEntity spawner(Bench bench, BlockPos pos) {
        return (SpawnerBlockEntity) bench.helper.getLevel().getBlockEntity(bench.helper.absolutePos(pos));
    }

    private static int experienceLeft(Bench bench) {
        var orbs = bench.helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(bench.helper.absolutePos(BLOCK)).inflate(2));
        int total = orbs.stream().mapToInt(ExperienceOrb::getValue).sum();
        orbs.forEach(Entity::discard);
        return total;
    }

    /** What the spawner made by placing this item shows inside, or null. */
    private static Entity placeSpawner(Bench bench, ItemStack stack) {
        bench.helper.setBlock(FLOOR, Blocks.STONE);
        bench.helper.setBlock(FLOOR.above(), Blocks.AIR);
        bench.hold(stack);
        BlockPos floor = bench.helper.absolutePos(FLOOR);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        stack.useOn(new UseOnContext(bench.player, InteractionHand.MAIN_HAND, hit));
        bench.helper.assertBlockPresent(Blocks.SPAWNER, FLOOR.above());
        return spawner(bench, FLOOR.above()).getSpawner().getOrCreateDisplayEntity(bench.helper.getLevel(), floor.above());
    }

    @GameTest
    public void theSecondLevelPicksUpListedBlocks(GameTestHelper helper) {
        run(helper, bench -> {
            holdPickaxe(bench, 2);
            for (Block block : new Block[] {Blocks.BUDDING_AMETHYST, Blocks.FARMLAND, Blocks.DIRT_PATH}) {
                bench.isTrue(mine(bench, block).is(block.asItem()), block + " should be picked up whole");
            }
            bench.isTrue(mine(bench, Blocks.REINFORCED_DEEPSLATE).isEmpty(), "a block that isn't listed shouldn't drop");
            bench.isTrue(mine(bench, Blocks.STONE).is(Items.STONE), "other blocks should drop as with Silk Touch I");

            bench.player.setGameMode(GameType.CREATIVE);
            bench.isTrue(mine(bench, Blocks.BUDDING_AMETHYST).isEmpty(), "nothing should drop in creative mode");
            bench.player.setGameMode(GameType.SURVIVAL);

            holdPickaxe(bench, 1);
            bench.isTrue(mine(bench, Blocks.BUDDING_AMETHYST).isEmpty(), "Silk Touch I shouldn't pick up budding amethyst");
            bench.isTrue(mine(bench, Blocks.DIRT_PATH).is(Items.DIRT), "Silk Touch I should turn a path into dirt");

            holdPickaxe(bench, 2);
            Bench.with(Settings.SILK_TOUCH_PINNACLE, false, () -> {
                bench.isTrue(mine(bench, Blocks.BUDDING_AMETHYST).isEmpty(), "nor should level II with the setting off");
                bench.equal(bench.level(bench.player.getMainHandItem(), Enchantments.SILK_TOUCH), 2, "the level, which the item keeps");
            });

            ItemStack resting = bench.hold(bench.item(Items.NETHERITE_PICKAXE, Enchantments.FORTUNE, 3));
            EnchantmentSwaps.rest(resting, Enchantments.SILK_TOUCH, 2);
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true,
                    () -> bench.isTrue(mine(bench, Blocks.BUDDING_AMETHYST).isEmpty(), "nor should level II at rest"));
        });
    }

    @GameTest
    public void aFurnacePaysItsExperienceOnce(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.SILK_TOUCH_PINNACLE_BLOCKS, List.of("minecraft:furnace"), () -> {
            holdPickaxe(bench, 2);
            helper.setBlock(BLOCK, Blocks.FURNACE);
            CompoundTag recipesUsed = new CompoundTag();
            recipesUsed.putInt("minecraft:iron_ingot_from_smelting_iron_ore", 20);
            CompoundTag contents = new CompoundTag();
            contents.put("RecipesUsed", recipesUsed);
            contents.putShort("lit_time_remaining", (short) 90);
            TypedEntityData.of(BlockEntityTypes.FURNACE, contents)
                    .loadInto(helper.getLevel().getBlockEntity(helper.absolutePos(BLOCK)), helper.getLevel().registryAccess());
            ItemStack furnace = bench.mine(BLOCK);
            bench.isTrue(experienceLeft(bench) > 0, "breaking the furnace should pay its experience");
            CompoundTag kept = furnace.get(DataComponents.BLOCK_ENTITY_DATA).copyTagWithoutId();
            bench.isTrue(kept.contains("lit_time_remaining"), "the furnace should keep its fire: " + kept);
            bench.isTrue(!kept.contains("RecipesUsed"), "but not experience that was already paid: " + kept);
        }));
    }

    @GameTest
    public void aSpawnerKeepsItsCreature(GameTestHelper helper) {
        run(helper, bench -> {
            holdPickaxe(bench, 2);
            ItemStack spawner = mineSpawner(bench);
            bench.isTrue(spawner.is(Items.SPAWNER), "the spawner should be picked up");
            bench.equal(experienceLeft(bench), 0, "experience from a spawner that was picked up");
            var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack saved = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, spawner).getOrThrow()).getOrThrow();
            Entity inside = placeSpawner(bench, saved);
            bench.isTrue(inside != null && inside.getType() == EntityTypes.BLAZE, "the creature after placing it again: " + inside);

            holdPickaxe(bench, 2);
            ItemStack forged = mineSpawner(bench);
            forged.set(TemperComponents.BLOCK_DATA_SEAL, "0".repeat(64));
            bench.isTrue(placeSpawner(bench, forged) == null, "a seal that this world didn't make shouldn't be trusted");
            holdPickaxe(bench, 2);
            ItemStack changed = mineSpawner(bench);
            ItemStack other = changed.copy();
            helper.setBlock(BLOCK, Blocks.SPAWNER);
            spawner(bench, BLOCK).setEntityId(EntityTypes.GHAST, helper.getLevel().getRandom());
            other.set(DataComponents.BLOCK_ENTITY_DATA, bench.mine(BLOCK).get(DataComponents.BLOCK_ENTITY_DATA));
            bench.isTrue(placeSpawner(bench, other) == null, "nor should a seal on other data");

            experienceLeft(bench);
            holdPickaxe(bench, 1);
            bench.isTrue(mineSpawner(bench).isEmpty(), "Silk Touch I shouldn't pick a spawner up");
            bench.isTrue(experienceLeft(bench) > 0, "but should leave its experience");
        });
    }
}
