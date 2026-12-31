# Adding enchantments, curses and pinnacle behaviours

Worked examples: Replanting (`enchantment/Replanting.java`), Auto-Smelt (`enchantment/AutoSmelt.java`) and Infinity II
(`pinnacle/behaviour/InfinityPinnacle.java`).

## An enchantment

Take `<name>` as in the spec, in lower case with underscores. All lists: append at the end.

1. `src/main/resources/data/temper/enchantment/<name>.json`: the game's own format. Use `effects` for whatever the game's
   data can express (attributes, damage, post-attack effects); those are switched off with the enchantment by themselves.
   Temper reads the costs like this:
   - `anvil_cost`: levels at the table.
   - `min_cost.base`: books needed around the table, twice this minus 5.
   - `max_cost` at a level: points to reach that level, times the item's durability / 100.
2. If no tag covers the items it goes on, add `data/temper/tags/item/enchantable/<name>.json`. An enchantment that swords
   take also goes on axes and tridents at the table; `WiderEnchantments` sees to that.
3. One line in `CustomEnchantments`:

   ```java
   public static final CustomEnchantment FROST = add("frost", Purpose.COMBAT);
   ```

   - This makes the switch `enchantment.<name>`, on by default. It is a normal setting, so it is in the file, the command
     and what clients are sent.
   - `Purpose` only matters on axes and tridents. `COMBAT` makes an axe a combat axe, `UTILITY` a utility axe (which then
     needs Efficiency), `THROWING` is for tridents, and `OTHER` changes nothing.
   - How it earns points is a line in `DeedRules`: `add(CustomEnchantments.X.key(), Deed.HIT, 1)` counts while
     `progress_source` is `deeds` or `both`, with wear counting otherwise. `addAlways` counts whatever the setting is, and
     wear never does; items that lose no durability need this. Without a line it goes by wear. For something no `Deed` covers,
     add one and call `Deeds.report(deed, stack, times, doer)` where it happens.
4. Tags, all of which take `temper:<name>`:
   - exactly one of `data/temper/tags/enchantment/loot/common`, `rare` or `unique`: where it is found. The `weight` decides which: 5
     or more is common, 2 to 4 rare, 1 unique. See "Tiers" in [DESIGN.md](DESIGN.md). A unique one also needs two homes in
     `AddedRolls`.
   - `data/minecraft/tags/enchantment/tooltip_order.json`.
   - `data/minecraft/tags/enchantment/non_treasure.json`, for worlds with `enchantments_have_places` off. It is found like any other there.
   - `data/temper/tags/enchantment/always_on.json`, if nobody would ever want it off. Leave it out if it changes the world,
     how the player moves or who gets hurt. Those in the tag can't be switched off with the swap key, only swapped.
5. Enchantments it excludes: `exclusive_set` in its JSON, an id, a list or a tag. One side is enough, and swapping and the
   pinnacle groups follow. To join a set the game has, add to that tag, as `exclusive_set/mining.json` does.
6. Texts in `en_us.json`: `enchantment.temper.<name>` and `enchantment.temper.<name>.desc`, one short sentence.
7. Effects that data can't express: a class in `enchantment` with the rules, and a mixin of its own that only calls it. Ask
   `CustomEnchantments.level(stack, CustomEnchantments.X)`. It is 0 if the item doesn't have it, it is at rest, it is
   switched off or the item is broken, so nothing else needs checking.
8. Its switch on a page of the settings screen, in `SettingPages`. Any other setting needs a place there too, and its name and
   explanation in `en_us.json` as `temper.settings.setting.<key>` and `.description`. `SettingPagesTest` checks this.
9. A row in the README's tables, a line in CHANGELOG, and game tests in a class of their own (list it in
   `src/gametest/resources/fabric.mod.json`).

`CustomEnchantmentDataTest` and `TierRuleTest` fail if steps 1, 4 or 6 are incomplete.

What then works without doing anything: the table, books and moving, chests, librarians, creatures' gear, levelling and
progress bars, combining, swapping, pinnacle upgrades (never needed, can be picked if it has more than one level; if it is on
the item it has to be at its maximum) and all of these stopping when it is switched off. An item keeps what is switched off.

## A curse

As above, except:

- Put it in `data/minecraft/tags/enchantment/curse.json` (create it, with only Temper's curses) and in none of the three loot
  tags. With `enchantments_have_places` on that puts it on found gear and keeps it out of books, librarians and the ordinary table list.
- For worlds with `enchantments_have_places` off, add it to `data/minecraft/tags/enchantment/treasure.json` and `on_random_loot.json`
  rather than `non_treasure.json`.
- `"max_level": 1` and `Purpose.OTHER`.
- The curse tag is also what makes it red, rules out upgrades, keeps it from resting and lets the cleanser lift it.
- Its line in `CustomEnchantments` is `addCurse("<name>")`, which puts it under `cursed_bargains` as well as its own switch.
- What it does goes into package `curse`: `CursedWear` for wear, `CursedWearer` for whoever wears or holds the item. Anything
  that repairs items has to ask `Curses.refusesRepair(stack)` first; `RepairTable` already does.
- Binding and Vanishing are the game's own. They don't go in `CustomEnchantments`; ask `Curses`.

## A pinnacle behaviour

1. One line in the static block of `BehaviourPinnacles`:

   ```java
   add(Enchantments.FLAME);
   add(Enchantments.SHARPNESS, item -> item.is(ItemTags.AXES));
   ```

   This makes the switch `pinnacle.<enchantment>`, on by default. The second form limits it to some items; on others the
   level above the maximum is a stronger one, as before. An enchantment that does different things on different items has one
   line for each, with a name of its own:

   ```java
   addNamed("butcher", Enchantments.SHARPNESS, item -> item.is(ItemTags.SWORDS));
   ```

   Its switch is `pinnacle.butcher`, and Temper's tooltips and screens show the enchantment as `temper.pinnacle.butcher`.
   They get every name from `EnchantmentNames`, which only looks at the item and never changes it.
   Auto-Smelt goes by a setting of its own, `auto_smelt_fortune`, which is off by default.
2. A class `pinnacle/behaviour/<Enchantment>Pinnacle` with the rule and a mixin that calls it. Ask
   `BehaviourPinnacles.has(stack, Enchantments.X)`, or `BehaviourPinnacles.equipped(entity, Enchantments.X)` for something
   held or worn, which gives the item or an empty stack.
3. `temper.pinnacle.<enchantment>.desc` in `en_us.json`, a README row, a CHANGELOG line, and game tests.

What follows by itself:

- A single-level enchantment can now be picked by upgrades. One with more levels could be already.
- The game applies the enchantment at its maximum, not one higher. Its tooltip, the item and the rules still have the real
  level. If the behaviour should replace the ordinary effect and not add to it, cancel that yourself.
- One on `pinnacle_excluded` (Thorns and Fire Aspect are, by default) is still not needed, but can be picked.
- Switched off, a multi-level enchantment's upgrade is a plain level more. A single-level one can't be picked, and an item
  that has II keeps it without it counting as raised.

## Where levels come from

`EffectiveLevels.of` decides the level at which the game applies an enchantment, and `EffectiveLevelsMixin` puts it into
`EnchantmentHelper.getItemEnchantmentLevel` and both `runIterationOnItem`. Code that reads `ItemEnchantments` directly gets the
level on the item, whether or not it is switched off.
