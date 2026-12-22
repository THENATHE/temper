package com.thenathe.temper.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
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

    private static void useOnTop(Bench bench, ServerLevel level, BlockPos pos, ItemStack stack) {
        bench.hold(stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        stack.useOn(new UseOnContext(level, bench.player, InteractionHand.MAIN_HAND, stack, hit));
    }

    /** Places a spawner item on a fresh floor and gives back the spawner. */
    private static SpawnerBlockEntity place(Bench bench, ItemStack stack) {
        bench.isTrue(!bench.player.canUseGameMasterBlocks(), "the player shouldn't be an operator");
        bench.helper.setBlock(FLOOR, Blocks.STONE);
        bench.helper.setBlock(FLOOR.above(), Blocks.AIR);
        useOnTop(bench, bench.helper.getLevel(), bench.helper.absolutePos(FLOOR), stack);
        bench.helper.assertBlockPresent(Blocks.SPAWNER, FLOOR.above());
        return spawner(bench, FLOOR.above());
    }

    /** What a spawner shows inside, or null. */
    private static Entity inside(SpawnerBlockEntity spawner) {
        return spawner.getSpawner().getOrCreateDisplayEntity(spawner.getLevel(), spawner.getBlockPos());
    }

    private static Entity placeSpawner(Bench bench, ItemStack stack) {
        return inside(place(bench, stack));
    }

    private static CompoundTag saved(SpawnerBlockEntity spawner) {
        return spawner.saveCustomOnly(spawner.getLevel().registryAccess());
    }

    /** All that a spawner has whose creature came from a spawn egg. */
    private static CompoundTag afterSpawnEgg(Bench bench, Item egg) {
        place(bench, new ItemStack(Items.SPAWNER));
        useOnTop(bench, bench.helper.getLevel(), bench.helper.absolutePos(FLOOR.above()), new ItemStack(egg));
        return saved(spawner(bench, FLOOR.above()));
    }

    /** A spawner that spawns this entity, with settings that no ordinary one has. */
    private static CompoundTag customSpawner(String entity) {
        try {
            return TagParser.parseCompoundFully("""
                    {SpawnData: {entity: %s, custom_spawn_rules: {block_light_limit: [0, 15]}},
                    SpawnPotentials: [{weight: 1, data: {entity: {id: "minecraft:command_block_minecart", Command: "say hello"}}}],
                    Delay: 1s, MinSpawnDelay: 1s, MaxSpawnDelay: 2s, SpawnCount: 50s, MaxNearbyEntities: 99s, RequiredPlayerRange: 200s,
                    SpawnRange: 30s}""".formatted(entity));
        } catch (CommandSyntaxException problem) {
            throw new AssertionError(problem);
        }
    }

    private static ItemStack forgedSpawner(String entity) {
        ItemStack stack = new ItemStack(Items.SPAWNER);
        stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(BlockEntityTypes.MOB_SPAWNER, customSpawner(entity)));
        return stack;
    }

    /** The seal another world would have made for this item's data. */
    private static String sealOfAnotherWorld(ItemStack spawner) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec("another world".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String data = "minecraft:mob_spawner " + spawner.get(DataComponents.BLOCK_ENTITY_DATA).copyTagWithoutId();
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException impossible) {
            throw new AssertionError(impossible);
        }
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

            experienceLeft(bench);
            holdPickaxe(bench, 1);
            bench.isTrue(mineSpawner(bench).isEmpty(), "Silk Touch I shouldn't pick a spawner up");
            bench.isTrue(experienceLeft(bench) > 0, "but should leave its experience");
        });
    }

    @GameTest
    public void aSpawnerFromThisWorldKeepsAllItsSettings(GameTestHelper helper) {
        run(helper, bench -> {
            helper.setBlock(BLOCK, Blocks.SPAWNER);
            TypedEntityData.of(BlockEntityTypes.MOB_SPAWNER, customSpawner("{id: \"minecraft:pig\", CustomName: \"Ham\"}"))
                    .loadInto(spawner(bench, BLOCK), helper.getLevel().registryAccess());
            CompoundTag before = saved(spawner(bench, BLOCK));
            holdPickaxe(bench, 2);
            bench.equal(saved(place(bench, bench.mine(BLOCK))), before, "the spawner after picking it up and placing it");
        });
    }

    @GameTest
    public void aSpawnerKeepsItsSettingsInAnotherDimension(GameTestHelper helper) {
        run(helper, bench -> {
            holdPickaxe(bench, 2);
            ItemStack spawner = mineSpawner(bench);
            CompoundTag before = spawner.get(DataComponents.BLOCK_ENTITY_DATA).copyTagWithoutId();
            before.putShort("SpawnCount", (short) 7);
            helper.setBlock(BLOCK, Blocks.SPAWNER);
            TypedEntityData.of(BlockEntityTypes.MOB_SPAWNER, before).loadInto(spawner(bench, BLOCK), helper.getLevel().registryAccess());
            holdPickaxe(bench, 2);
            spawner = bench.mine(BLOCK);

            ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
            bench.isTrue(nether != null && nether != helper.getLevel(), "the server should have a Nether");
            BlockPos floor = new BlockPos(8, 100, 8);
            nether.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            nether.setBlockAndUpdate(floor.above(), Blocks.AIR.defaultBlockState());
            bench.player.teleportTo(nether, 8.5, 101, 10.5, Set.of(), 0, 0, false);
            bench.isTrue(bench.player.level() == nether && !bench.player.canUseGameMasterBlocks(), "an ordinary player should be in the Nether");
            useOnTop(bench, nether, floor, spawner);
            bench.isTrue(nether.getBlockEntity(floor.above()) instanceof SpawnerBlockEntity, "the spawner should be placed");
            SpawnerBlockEntity placed = (SpawnerBlockEntity) nether.getBlockEntity(floor.above());
            bench.isTrue(inside(placed) != null && inside(placed).getType() == EntityTypes.BLAZE, "the creature in the Nether: " + inside(placed));
            // Only the seal brings settings along, so this shows that it fits here too.
            bench.equal(saved(placed), before, "the spawner in the Nether");
            nether.setBlockAndUpdate(floor.above(), Blocks.AIR.defaultBlockState());
            nether.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest
    public void aSpawnerFromElsewhereKeepsOnlyItsCreature(GameTestHelper helper) {
        run(helper, bench -> {
            holdPickaxe(bench, 2);
            ItemStack foreign = mineSpawner(bench);
            String ownSeal = foreign.get(TemperComponents.BLOCK_DATA_SEAL);
            foreign.set(TemperComponents.BLOCK_DATA_SEAL, sealOfAnotherWorld(foreign));
            bench.isTrue(!ownSeal.equals(foreign.get(TemperComponents.BLOCK_DATA_SEAL)), "another world's seal should differ");
            Entity inside = placeSpawner(bench, foreign);
            bench.isTrue(inside != null && inside.getType() == EntityTypes.BLAZE, "the creature of a spawner from another world: " + inside);

            CompoundTag plain = afterSpawnEgg(bench, Items.PIG_SPAWN_EGG);
            ItemStack forged = forgedSpawner("{id: \"minecraft:pig\", CustomName: \"Ham\", Passengers: [{id: \"minecraft:wither\"}]}");
            bench.equal(saved(place(bench, forged.copy())), plain, "a spawner with made up data and no seal");
            forged.set(TemperComponents.BLOCK_DATA_SEAL, ownSeal);
            bench.equal(saved(place(bench, forged.copy())), plain, "a spawner with made up data and the seal of another item");

            // Picking it up here seals it for this world.
            holdPickaxe(bench, 2);
            bench.equal(saved(place(bench, bench.mine(FLOOR.above()))), plain, "that spawner after picking it up here");
        });
    }

    @GameTest
    public void aSpawnerOfSomethingWithoutAnEggComesOutEmpty(GameTestHelper helper) {
        run(helper, bench -> {
            CompoundTag empty = saved(place(bench, new ItemStack(Items.SPAWNER)));
            for (String entity : List.of("{id: \"minecraft:command_block_minecart\", Command: \"say hello\"}", "{id: \"minecraft:wither\"}",
                    "{id: \"minecraft:ender_dragon\"}", "{id: \"minecraft:tnt\", fuse: 1s}", "{id: \"minecraft:item\"}", "{id: \"gone:creature\"}", "{}")) {
                bench.equal(saved(place(bench, forgedSpawner(entity))), empty, "a spawner of " + entity);
            }
        });
    }

    @GameTest
    public void otherDataForOperatorsStaysSealed(GameTestHelper helper) {
        run(helper, bench -> {
            helper.setBlock(FLOOR, Blocks.STONE);
            helper.setBlock(FLOOR.above(), Blocks.AIR);
            BlockPos floor = helper.absolutePos(FLOOR);
            useOnTop(bench, helper.getLevel(), floor, new ItemStack(Items.TRIAL_SPAWNER));
            var registries = helper.getLevel().registryAccess();
            CompoundTag empty = helper.getLevel().getBlockEntity(floor.above()).saveCustomOnly(registries);
            helper.setBlock(FLOOR.above(), Blocks.AIR);
            CompoundTag data = new CompoundTag();
            data.put("spawn_data", customSpawner("{id: \"minecraft:pig\"}").getCompoundOrEmpty("SpawnData"));
            data.put("SpawnData", customSpawner("{id: \"minecraft:pig\"}").getCompoundOrEmpty("SpawnData"));
            ItemStack forged = new ItemStack(Items.TRIAL_SPAWNER);
            forged.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(BlockEntityTypes.TRIAL_SPAWNER, data));
            useOnTop(bench, helper.getLevel(), floor, forged);
            bench.equal(helper.getLevel().getBlockEntity(floor.above()).saveCustomOnly(registries), empty, "a trial spawner with made up data");
        });
    }
}
