# Changelog

## Unreleased

- Enchantments of Temper's own, each with a switch: Replanting (`enchantment.replanting`) for hoes and Auto-Smelt
  (`enchantment.auto_smelt`) for pickaxes, shovels and axes.
- Upgrades that give an enchantment something new, each with a switch: Infinity II (`pinnacle.infinity`) keeps tipped and
  spectral arrows.
- `cursed_bargains`, on by default: every curse brings something with it. Binding wears at half rate and stays on through death,
  and Vanishing's item levels faster. Six new curses, each with a switch: Brittle, Weight, Hunger, Recklessness, Refusal and
  Vampiric.
- The table sells enchantments for half the price if a random curse may come with them.
- The best found gear sometimes has higher levels and a curse (`cursed_loot_percent`).
- An amethyst shard used on a grindstone lifts the curses from an armour piece you can't take off.
- Cursed items have a red name (`cursed_names_red`).

## 0.3.0+26.4

Items and settings from earlier versions carry over unchanged.

- `curse_cleanser`, on by default: a cursed item and an amethyst shard in a grindstone, or in a smithing table without a
  template, lift the curses and give an echo shard. Everything else on the item stays, so it can then qualify for a pinnacle upgrade.
- `scrap_clears_cost`, on by default: netherite scrap clears an item's repair cost, for free in a grindstone and for
  `scrap_anvil_cost` levels (1) in an anvil.
- Beside Vanilla+ Features 1.3.2 or newer, Temper does these two and decides about repairs, and Vanilla+ Features doesn't. Its
  Grind Enchantments is off beside Temper.

## 0.2.0+26.4

Items and settings from 0.1.0 carry over unchanged. Everything new is off until you turn it on.

- `swappable_enchantments`: enchantments that exclude each other on one item, with a key (Y) to swap which one is active.
- `mending`: two more modes. In `pinnacle` an upgrade makes it repair with experience, and in `grows` anvil repairs bring it
  to II first.
- `mending_perks`: items with Mending and Unbreaking at its maximum give more experience, sometimes count Looting or Fortune
  one level higher, and don't despawn or burn.
- `pinnacle_per_item` can be 0 for no limit.
- `silk_touch_pinnacle`: upgrades can raise Silk Touch to II, which picks up budding amethyst, spawners, farmland and dirt
  paths. A spawner keeps its creature, also in another world.
- Progress bars can always show, with a key for yourself or `always_show_progress` for everyone.
- `/temper max`, `/temper max full` and `/temper pinnacle` for operators.
- Combining items in an anvil no longer takes a pinnacle level off the first one.
- Broken shears, brushes and flint and steel only stop their own action, so that hand can trade, mount and use item frames.
  Broken shears no longer disarm tripwire.
- Mistakes in `repair_overrides` are named in the log and by `/temper reload`. The rest of the list still works.

## 0.1.0+26.4

First version, for Minecraft 26.4 with Fabric Loader 0.20.1 and Fabric API 0.169.2+26.4.

- Enchantments level up through use, on tools, weapons and armour, with progress bars in the tooltip.
- An enchanting table where you choose, with books needed by enchantment, enchantments to discover, and a way to move them
  onto books.
- Enchantments sorted by rarity over the table, librarians and chests, and librarians with unidentified books.
- Unbreaking up to V, and three modes for Mending: `keeps`, `vanilla` and `off`.
- Anvil repairs with materials and new names cost no levels. Netherite is repaired with diamonds.
- Sword enchantments on axes and tridents, and Mending beside Infinity on bows.
- Pinnacle upgrades for finished items, with a marker in the tooltip when an item is ready.
- Works with Tax Free Levels and Vanilla+ Features.
