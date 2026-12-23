# Changelog

## Unreleased

Anvils and repairs:

- Anvils no longer call anything too expensive. `too_expensive` brings the limit back.
- The anvil's screen says how much of a price comes from earlier work (`show_prior_work` in each player's own settings).
- `price_by_result`, off by default: combining costs by the finished item.
- `anvil_block_repair`: an iron ingot mends a chipped or damaged anvil by one stage.
- `field_repair_kit`: a new item that repairs gear anywhere, with half of what an anvil makes of the material.
- `mending_from_material`, off by default: items with Mending use material you carry.
- `click_to_mend`: sneak and use an item to mend it with your own experience, where Mending repairs with experience.
- `transfer_enchantments`: move an enchantment from item to item at an enchanting table with a grindstone nearby.
- `salvage`: stonecutters cut gear back into part of its material.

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
