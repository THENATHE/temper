package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.table.TableChoice;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TableChoices;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Buying one curse of the player's choice at the enchanting table, with nothing else. */
public class CursePurchaseGameTests {
    private static final ResourceKey<Enchantment> BRITTLE = CustomEnchantments.BRITTLE.key();
    private static final ResourceKey<Enchantment> REFUSAL = CustomEnchantments.REFUSAL.key();
    private static final ResourceKey<Enchantment> WEIGHT = CustomEnchantments.WEIGHT.key();

    /** A table without a single book around it, for a player with plenty of levels and lapis lazuli. */
    private static void run(GameTestHelper helper, BiConsumer<Bench, TemperTableMenu> test) {
        try (Bench bench = new Bench(helper)) {
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            bench.player.setExperienceLevels(25);
            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, 9));
            test.accept(bench, menu);
        }
        helper.succeed();
    }

    private static ItemStack item(TemperTableMenu menu) {
        return menu.getSlot(TemperTableMenu.ITEM_SLOT).getItem();
    }

    private static void put(TemperTableMenu menu, ItemStack stack) {
        menu.getSlot(TemperTableMenu.ITEM_SLOT).setByPlayer(stack);
    }

    private static int lapis(TemperTableMenu menu) {
        return menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).getItem().getCount();
    }

    private static Set<Holder<Enchantment>> forSale(TemperTableMenu menu) {
        Set<Holder<Enchantment>> curses = new HashSet<>();
        menu.choices().stream().filter(choice -> choice.isReady() && choice.enchantment().is(EnchantmentTags.CURSE))
                .forEach(choice -> curses.add(choice.enchantment()));
        return curses;
    }

    @GameTest
    public void theChosenCurseGoesOnAlone(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            put(menu, new ItemStack(Items.DIAMOND_CHESTPLATE));
            TableChoice weight = TableChoices.find(menu.choices(), bench.enchantment(WEIGHT)).orElseThrow();
            bench.equal(weight, new TableChoice(bench.enchantment(WEIGHT), 10, 0, Status.READY, List.of()), "the row for Weight");
            menu.choose(bench.player, bench.enchantment(WEIGHT));
            bench.isTrue(ItemStack.matches(item(menu), bench.item(Items.DIAMOND_CHESTPLATE, WEIGHT, 1)), "Weight and nothing else: " + item(menu).getComponentsPatch());
            bench.equal(bench.player.experienceLevel, 15, "levels left");
            bench.equal(lapis(menu), 8, "lapis left");
            bench.isTrue(!menu.isBargaining(), "it shouldn't start a bargain");

            menu.choose(bench.player, bench.enchantment(WEIGHT));
            bench.equal(WorkshopGameTests.status(bench, menu, WEIGHT), Status.APPLIED, "Weight once it is on");
            bench.equal(bench.player.experienceLevel, 15, "levels left after asking twice");

            menu.choose(bench.player, bench.enchantment(Enchantments.BINDING_CURSE));
            bench.equal(bench.level(item(menu), Enchantments.BINDING_CURSE), 1, "a second curse on the same item");
            bench.equal(bench.player.experienceLevel, 5, "levels left after two curses");
            menu.choose(bench.player, bench.enchantment(Enchantments.VANISHING_CURSE));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.VANISHING_CURSE), Status.NEEDS_LEVELS, "a third without the levels");
            bench.equal(bench.level(item(menu), Enchantments.VANISHING_CURSE), 0, "Curse of Vanishing without the levels");

            bench.player.setExperienceLevels(10);
            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(ItemStack.EMPTY);
            menu.choose(bench.player, bench.enchantment(Enchantments.VANISHING_CURSE));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.VANISHING_CURSE), Status.NEEDS_PAYMENT, "a curse without lapis");
            bench.equal(bench.level(item(menu), Enchantments.VANISHING_CURSE), 0, "Curse of Vanishing without lapis");
        });
    }

    @GameTest
    public void onlyWhatFitsIsForSale(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            var registries = helper.getLevel().registryAccess();
            for (ItemStack stack : List.of(new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.DIAMOND_PICKAXE),
                    new ItemStack(Items.ELYTRA), new ItemStack(Items.CARVED_PUMPKIN), bench.item(Items.IRON_BOOTS, WEIGHT, 1, BRITTLE, 1))) {
                put(menu, stack);
                bench.isTrue(!forSale(menu).isEmpty(), "something should be for sale for " + stack);
                bench.equal(forSale(menu), new HashSet<>(CurseBargain.possible(stack, registries)), "curses for " + stack);
            }
            put(menu, new ItemStack(Items.IRON_SWORD));
            bench.equal(WorkshopGameTests.status(bench, menu, WEIGHT), null, "Weight for a sword");
            menu.choose(bench.player, bench.enchantment(WEIGHT));
            menu.choose(bench.player, bench.enchantment(Enchantments.BINDING_CURSE));
            bench.isTrue(!item(menu).isEnchanted(), "asking for what doesn't fit should do nothing");

            put(menu, new ItemStack(Items.BOOK));
            bench.equal(forSale(menu), Set.of(), "curses for a book");
            menu.choose(bench.player, bench.enchantment(BRITTLE));
            bench.isTrue(item(menu).is(Items.BOOK), "a book should stay a book");
            bench.equal(bench.player.experienceLevel, 25, "levels left");
        });
    }

    @GameTest
    public void brittleAndRefusalStayApart(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            for (var pair : List.of(List.of(BRITTLE, REFUSAL), List.of(REFUSAL, BRITTLE))) {
                for (boolean swapping : List.of(false, true)) {
                    put(menu, bench.item(Items.IRON_SWORD, pair.getFirst(), 1));
                    Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, swapping, () -> {
                        bench.equal(WorkshopGameTests.status(bench, menu, pair.getLast()), Status.CONFLICTING, pair.getLast().identifier() + " beside the other");
                        menu.choose(bench.player, bench.enchantment(pair.getLast()));
                    });
                    bench.isTrue(ItemStack.matches(item(menu), bench.item(Items.IRON_SWORD, pair.getFirst(), 1)), "the sword should be as it was");
                }
            }
            bench.equal(bench.player.experienceLevel, 25, "levels left");
        });
    }

    @GameTest
    public void theSettingsDecide(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            put(menu, new ItemStack(Items.IRON_SWORD));
            Bench.with(Settings.CURSE_PURCHASE, false, () -> {
                bench.equal(forSale(menu), Set.of(), "curses with the sale switched off");
                menu.choose(bench.player, bench.enchantment(BRITTLE));
                bench.isTrue(!item(menu).isEnchanted(), "no curse with the sale switched off");
                bench.isTrue(menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON) && menu.isBargaining(), "bargains should go on");
                menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
            });
            Bench.with(Settings.CURSED_BARGAINS, false, () -> {
                bench.equal(forSale(menu), Set.of(), "curses with everything about them switched off");
                menu.choose(bench.player, bench.enchantment(Enchantments.VANISHING_CURSE));
            });
            Bench.with(CustomEnchantments.BRITTLE.setting(), false, () -> {
                bench.equal(WorkshopGameTests.status(bench, menu, BRITTLE), null, "Brittle, switched off");
                menu.choose(bench.player, bench.enchantment(BRITTLE));
            });
            bench.isTrue(!item(menu).isEnchanted(), "nothing that is switched off should be sold");

            Bench.with(Settings.CURSE_PRICE_LEVELS, 0, () -> {
                bench.player.setExperienceLevels(0);
                menu.choose(bench.player, bench.enchantment(BRITTLE));
                bench.equal(bench.level(item(menu), BRITTLE), 1, "Brittle for no levels");
                bench.equal(lapis(menu), 8, "it still takes lapis");
            });
            bench.player.setExperienceLevels(40);
            Bench.with(Settings.CURSE_PRICE_LEVELS, 33, () -> menu.choose(bench.player, bench.enchantment(Enchantments.VANISHING_CURSE)));
            bench.equal(bench.player.experienceLevel, 7, "levels left after a dear curse");
        });
    }

    @GameTest
    public void aBargainStaysABargain(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            put(menu, new ItemStack(Items.IRON_SWORD));
            menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
            bench.equal(forSale(menu), Set.of(), "curses on the list during a bargain");
            menu.choose(bench.player, bench.enchantment(BRITTLE));
            menu.choose(bench.player, bench.enchantment(BRITTLE), true);
            bench.isTrue(!item(menu).isEnchanted(), "a curse can't be bought as a bargain");
            menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
            bench.equal(TableChoices.find(menu.choices(), bench.enchantment(Enchantments.SHARPNESS)).orElseThrow().levels(), 1, "Sharpness at its usual price");
            menu.choose(bench.player, bench.enchantment(BRITTLE), true);
            bench.isTrue(!item(menu).isEnchanted(), "a click meant for a bargain should do nothing without one");
        });
    }

    @GameTest
    public void creativePlayersPayNothing(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            bench.player.setGameMode(GameType.CREATIVE);
            bench.player.setExperienceLevels(0);
            put(menu, new ItemStack(Items.IRON_SWORD));
            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(ItemStack.EMPTY);
            menu.choose(bench.player, bench.enchantment(REFUSAL));
            bench.equal(bench.level(item(menu), REFUSAL), 1, "Refusal in creative mode");
            bench.equal(bench.player.experienceLevel, 0, "levels in creative mode");
            menu.choose(bench.player, bench.enchantment(BRITTLE));
            bench.equal(bench.level(item(menu), BRITTLE), 0, "Brittle beside Refusal, in creative mode as well");
        });
    }

    @GameTest
    public void aBoughtCurseLeavesAnEchoShardToo(GameTestHelper helper) {
        run(helper, (bench, menu) -> {
            put(menu, bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 3));
            menu.choose(bench.player, bench.enchantment(BRITTLE));
            ItemStack cursed = item(menu).copy();
            bench.equal(EnchantmentHelper.getEnchantmentsForCrafting(cursed).size(), 2, "enchantments with the curse");
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.GRINDSTONE);
            ItemStack cleansed = bench.pickUp(CurseCleanserGameTests.grindstone(bench, cursed, new ItemStack(Items.AMETHYST_SHARD)), 2);
            bench.isTrue(ItemStack.matches(cleansed, bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 3)), "the sword as it was: " + cleansed.getComponentsPatch());
            bench.equal(CurseCleanserGameTests.count(bench, Items.ECHO_SHARD), 1, "echo shards");
        });
    }
}
