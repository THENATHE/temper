# Changelog

## 0.5.5+26.4

- New icon: an enchanting table with its book, a levelling bar and the pinnacle sparkles. Nothing else changed.

## 0.5.4+26.4

Items and worlds from 0.5.3 carry over unchanged. Chests that were already generated and offers villagers already have stay as they
are. A settings file keeps every value; seven settings in it get new names by themselves.

Finding enchantments:

- There are three tiers now, and an enchantment's own weight decides which it is in. Common ones, which every table knows, are
  those with a weight of 5 or more. New among them: Smite, Bane of Arthropods, Knockback, Lunge, Feather Falling, Fire and
  Projectile Protection, Replanting, Cleaving, Spikes and Cushion. Impaling and Lure now need their book first.
- Rare ones are sold by librarians and turn up in any chest that has an enchanted book.
- Unique ones are only found at home. Silk Touch, Frost Walker, Infinity, Channeling, Thorns and Auto-Smelt each have two
  structures: one that is easy to reach, where about every fourth visit gives the book, and a dangerous one with even odds. The
  extra books that some other chests had are gone.
- Librarians ask 19, 17, 15 and 12 emeralds for an unidentified book from level 1 to 4 and have 1, 2, 3 and 4 of them.
- The advancement "The Whole Catalogue" asks for the books that have to be found now. Whoever has it keeps it.

Settings with new names. The old ones still work in the file and in `/temper settings`, and the file is brought up to date when it
is read:

| Before | Now |
|---|---|
| `table_rework` | `pick_at_table` |
| `bookshelf_placement` | `distant_shelves_count` |
| `durability_rework` | `unbreaking_up_to_five` |
| `loot_rework` | `enchantments_have_places` |
| `no_anvil_books` | `anvils_refuse_books` |
| `guaranteed_drops` | `special_gear_always_drops` |
| `randomized_librarians` | `unidentified_books` |

For data packs:

- The enchantment tag `temper:on_random_loot_books` is called `temper:found_in_books`.
- The enchantment tag `temper:loot/uncommon` is gone. Use `temper:loot/common` or `temper:loot/rare`.

## 0.5.3+26.4

Items, worlds and settings from 0.5.2 carry over unchanged.

- With `no_anvil_books` off, an anvil no longer takes a book that would add nothing, such as Sharpness III onto a sword
  that has Sharpness III. Before, it cost levels and the book for an unchanged item. A new name with it still works.

## 0.5.2+26.4

Items, worlds and settings from 0.5.1 carry over unchanged.

- With `price_by_result` on and `no_anvil_books` off, one enchanted book in an anvil enchanted a whole stack, such as
  sixteen compasses. A stack is refused again, as the game itself refuses it.

## 0.5.1+26.4

Items, worlds and settings from 0.5.0 carry over unchanged.

- Enchantments that nobody would want off, such as Mending, Unbreaking, Sharpness and Protection, can no longer be switched
  off. They can still be swapped for one they exclude. Anything already switched off stays that way until you switch it on.
  Data packs can change which these are with the enchantment tag `temper:always_on`.
- The strip is gone. In its place the swap key can open a menu in the style from before 0.5.0 (`swap_chooser` set to `menu`),
  with one section to switch between enchantments that exclude each other and one to toggle them on and off. Whoever chose
  the strip gets the menu.
- Enchantments that exclude each other are side by side on the wheel and in the menu.
- Pointing at an enchantment there turns those it can't be on together with red.
- Under what choosing an enchantment does, the wheel and the menu say what the enchantment itself does, whatever is chosen
  for descriptions in tooltips.

## 0.5.0+26.4

Items and worlds from 0.4.1 carry over unchanged. A settings file that exists keeps what it says.

Changed for everyone:

- Every level takes half as much practice again. Points an item has earned stay, so its bars read lower than before.
  `leveling_cost_percent` scales it; 67 is about what it was.
- New defaults, for settings files made from now on: `swappable_enchantments` on, `silk_touch_pinnacle` on,
  `always_show_progress` on (also each player's own), `pinnacle_per_item` 0 (no limit), `progress_source` `both`, and Frost
  Walker joins `pinnacle_excluded`.
- Curses are lifted only in a grindstone, no longer in a smithing table, and every cleanse gives an echo shard, also after a
  cursed bargain.
- Nautilus armour no longer takes Frost Walker. On a piece that has it, it makes neither ice nor a crust on lava.

Enchantments, tooltips and screens:

- Any enchantment but a curse can be switched off and on again with the swap key (`disable_enchantments`, on by default). One
  that is off does nothing and earns nothing, but keeps its level and progress. It still counts for a pinnacle upgrade.
- The swap key opens a wheel, or a strip if you like that better (`swap_chooser`). Hold the key, point and let go. In a
  Hotkey Wheel slot the same key opens it for a click.
- Enchantments at their maximum no longer have a progress bar, whatever the settings say.
- Butcher, Blunt and the other renamed enchantments show what they do only when other descriptions show.
- `disabled_descriptions` hides the descriptions of enchantments that are switched off or at rest.
- An item with every pinnacle upgrade it can take has a rainbow name (`pinnacle_names_rainbow`, on by default).
- The settings screen explains settings in a bar along the bottom, where the longest description fits.
- Picked from Hotkey Wheel, the keys for progress bars and descriptions switch them on or off. The key for the bars says so
  when the server always shows them.
- A chestplate joined with an elytra lists the elytra's enchantments under "On the elytra:", with their levels, progress
  bars and descriptions.

Curses, bows and tools:

- Curses can be bought by themselves at the enchanting table, for 10 levels and no books (`curse_purchase`,
  `curse_price_levels`). The cursed bargain stays, but something that costs levels now costs at least one.
- A bow or crossbow with Infinity shoots plain arrows even when you carry none (`infinity_needs_no_arrow`).
- New, off by default: Auto-Smelt II. With Fortune IV on the same tool, even at rest, it gives half of what Fortune would
  have added (`auto_smelt_fortune`, `auto_smelt_fortune_percent`).

## 0.4.1+26.4

- A Gilded Upgrade template can be copied: a template, seven diamonds and one netherite scrap make two.

## 0.4.0+26.4

Items and settings from 0.3.0 carry over unchanged. What is new is on by default, unless it says otherwise.

New enchantments, each with a switch (`enchantment.<name>`). An upgrade never needs them, but can pick those with more than
one level:

- Replanting for hoes, Auto-Smelt for pickaxes, shovels and axes, Frost for swords and what takes sword enchantments, and
  Cleaving for axes.
- Reflect, Spikes and Brace for shields. Double Catch, Long Cast and Sear for fishing rods.
- Cushion for elytra, and Swiftness for elytra, animal armour and harnesses. Both also work on a chestplate that Vanilla+
  Features joined an elytra to, whichever of the two has them. `swiftness_on_elytra` and `swiftness_on_animal_armor` switch
  Swiftness off for one kind of item. Beside Vanilla+ Features, items with its Swift Flight get Swiftness at the same level
  instead.

Upgrades that give an enchantment something new, each with a switch (`pinnacle.<enchantment>`). On items that already have
such a level, the new behaviour replaces the stronger effect; switch it off to have that back:

- Bows and crossbows: Infinity, Flame, Multishot, Quick Charge, Piercing and Punch.
- Other weapons: Channeling, Riptide, Loyalty, Fire Aspect, Knockback, Looting, Bane of Arthropods, Sweeping Edge, Breach and
  Density (`pinnacle_density_floor`, 4). Sharpness becomes Butcher on swords (`pinnacle.butcher`) and Beheading on axes
  (`pinnacle.beheading`, `pinnacle_beheading_percent`, 5), and stays a stronger Sharpness on anything else.
- Armour: Aqua Affinity, Respiration, Feather Falling, Depth Strider, Frost Walker (`frost_walker_crust_seconds`, 4), Soul
  Speed, Swift Sneak, Thorns, and Fire (`fire_protection_lava_seconds`, 5, and `fire_protection_lava_cooldown`, 60), Blast and
  Projectile Protection.
- Tools and fishing rods: Efficiency, Lure and Luck of the Sea.
- Fire Aspect, Knockback, Punch and Thorns still aren't needed for an upgrade, but can now be picked.
- `pinnacle_requires_soul_speed`, on by default: switch it off and boots don't need Soul Speed for an upgrade.

Curses:

- `cursed_bargains`: every curse brings something with it. Binding wears at half rate and stays on through death, and
  Vanishing's item levels faster. Six new curses, each with a switch: Brittle, Weight, Hunger, Recklessness, Refusal and
  Vampiric.
- The table sells enchantments for half the price if a random curse may come with them.
- The best found gear sometimes has higher levels and a curse (`cursed_loot_percent`).
- An amethyst shard used on a grindstone lifts the curses from an armour piece you can't take off.
- Curses no longer move from gear onto a book at the enchanting table. The curse cleanser takes them off.
- Cursed items have a red name (`cursed_names_red`).

Items that take more:

- Maces take Sharpness (shown as Blunted), Looting and Knockback. Maces and spears take other mods' sword enchantments.
- Crossbows take Power, Punch, Flame and Infinity, and bows take Piercing, Multishot and Quick Charge.
- Horse, wolf and nautilus armour takes Protection of every kind, Feather Falling, Frost Walker, Soul Speed, Depth
  Strider and Thorns, and levels up. With one Protection and Feather Falling at their maximum it can have a pinnacle upgrade.
- Wolf armour never wears. It protects like horse armour instead of taking hits in the wolf's place, so the wolf takes less
  damage but does take some. Worn pieces count as new.
- Feather Falling doesn't trample farmland.
- Tridents with Loyalty come back from the void, and to the slot or hand they were thrown from. Impaling hurts anything in
  water or rain.

Levelling:

- `progress_source`: enchantments level from wear, from what they are there for (`deeds`), or from `both`. `wear` is the default.
- `feed_books`: at the enchanting table, a book of what an item already has can be used up for progress.
- `gold_levels_faster`: gold gear needs half the points.
- `gilded_upgrade`: a smithing template from bastion treasure chests makes gold gear netherite and keeps everything on it.
- `item_history`: named gear remembers what it mined, killed, and how often it was repaired and broken.
- An item that reaches the Unbreaking level that never wears is repaired in full, as are those that already have it.
- `broken_for_all`, off by default: every item stays when it breaks, while Mending is `vanilla` or `off`.
- `pvp_armor_wear`, off by default: only hits from other players wear armour with Unbreaking V, and can break it.

Anvils and repairs:

- Anvils no longer call anything too expensive. `too_expensive` brings the limit back.
- The anvil's screen says how much of a price comes from earlier work (`show_prior_work` in each player's own settings).
- `price_by_result`, off by default: combining costs by the finished item.
- `anvil_block_repair`: sneak and use an iron ingot on a chipped or damaged anvil to mend it by one stage.
- `field_repair_kit`: a new item that repairs gear anywhere, with half of what an anvil makes of the material.
- `mending_from_material`, off by default: items with Mending use material you carry.
- `click_to_mend`: sneak and use an item to mend it with your own experience, where Mending repairs with experience.
- `transfer_enchantments`: move an enchantment from item to item at an enchanting table with a grindstone nearby. What horse
  and nautilus armour got at its maximum for nothing in earlier versions, and harnesses still do, only moves at level I.
- `salvage`: stonecutters cut gear back into part of its material.

Screens and tooltips:

- A settings screen with every setting on it, in groups, along with each player's own choices. It opens from Mod Menu, or
  with a key that has to be set first, also on the title screen. Everyone can look; only those who may use `/temper` can
  change the world's settings.
- Hold Left Alt to read what the enchantments on an item do, or a row in the enchanting table. The lines follow the settings.
- A gold star marks an enchantment at its maximum, and a blue one an enchantment above it.
- Blunted says that it is really Sharpness, as Butcher and Beheading do.
- An advancement tab of Temper's own, with 13 new advancements. The eight from earlier versions moved there and stay earned.
  Those for something that is switched off aren't shown.
- An item that becomes ready for a pinnacle upgrade says so, with a chime. A broken item that works again and field repairs give
  a sign too. Only the player hears the sound of a new level and sees its glyphs now, no longer those nearby.
- The Night Vision of a Respiration upgrade is no longer listed among the effects in the inventory.
- Each player's own settings: `always_show_descriptions`, `maximum_stars`, `sounds` and `particles`.

Finding books:

- `structure_shelf_books`: a few shelves in newly generated structures hold an enchanted book, from other mods' enchantments
  and in other mods' structures too. `structure_shelf_books_percent` sets how many.
- `end_city_templates`: one of 25 End city chests has a pinnacle template.
- `wandering_trader_books`: one in four wandering traders has a treasure enchantment at a high price.
- `master_villager_books`: master fletchers sell a book for bows or crossbows, master fishermen one for fishing rods.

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
