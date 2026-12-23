# Temper

<img src="src/main/resources/assets/temper/icon.png" alt="Temper icon: a diamond sword on an anvil" width="96">

Gear that gets better the more you use it, for Minecraft 26.4 (Fabric). Enchantments start at level I and level up through
use, the enchanting table lets you pick what you want, anvil repairs cost materials instead of experience, and a finished
item can go one level past the maximum.

Install it on the server and on every client. In single player that is just your own game.

**This is a test build.** What has been tested and what hasn't is listed [below](#testing). Please report problems under
[Issues](https://github.com/THENATHE/temper/issues).

## What it does

### Enchantments level up through use

Every enchantment on an item earns one point each time the item would lose durability. Armour earns a point for every
point of durability a hit would cost, and one more for each hostile creature you kill while wearing it. Durable gear
needs more points per level. Unbreaking never slows this down.

Hold Left Control over an item to see a progress bar under each enchantment, and what repairs the item. To see the bars
all the time, set a key for "Always Show Levelling Progress" under Controls and press it, or turn on `always_show_progress`
on the server for everyone.

### An enchanting table where you choose

- The table lists everything the item can have. Pick one, pay its levels and one lapis lazuli, and it goes on at level I.
- Dearer enchantments need more books around the table. A bookshelf counts as 3 books, a lectern as 3 or 4, a chiseled
  bookshelf as many as it holds.
- Shelves count up to three blocks away and two up or down, with nothing needing to be left clear.
- Only common enchantments are known from the start. For the others, find the book and put it in a chiseled bookshelf near
  the table.
- With a grindstone near the table you can move an enchantment off an item onto a book. It starts again at level I.

### Finding enchantments

Enchantments are sorted into common, uncommon, rare and unique ones. Common ones come from the table, uncommon ones from
librarians and chests, rare ones from chests in fitting places, and unique ones only from their own structures.
Librarians sell unidentified books that show their enchantment once you have bought them.

Books also turn up in a few other places, always at level I:

- A few bookshelves in strongholds, woodland mansions and villages, and in structures from other mods, are chiseled ones
  with an enchanted book to take home. This only happens as a structure generates: shelves in existing chunks and those you
  build are never touched. Packs can add or rule out structures with the tags `temper:shelf_books` and
  `temper:no_shelf_books`.
- One in four wandering traders has a treasure enchantment for 48 to 64 emeralds and a book.
- Master fletchers sell a book for bows or crossbows, and master fishermen one for fishing rods.

### Unbreaking and Mending

Unbreaking goes up to V. Each level ignores another quarter of the wear, and at V the item never wears out.

Mending has five modes:

| `mending` | What it does |
|---|---|
| `keeps` (default) | It no longer repairs with experience. When the item runs out of durability it stays, broken, and does nothing until you repair it. |
| `vanilla` | As in the unmodded game. |
| `off` | It can't be obtained, and does nothing on items that already have it. |
| `pinnacle` | As `keeps`. A pinnacle upgrade can raise it to II, which also repairs with experience as in the unmodded game. |
| `grows` | As `keeps`. Anvil repairs bring it to II, where experience also repairs a tenth of what it would in the unmodded game. A pinnacle upgrade can raise II to III, which repairs in full. |

In `grows`, Mending reaches II once anvils have restored the item's whole durability, however many repairs that took.
`mending_growth_repairs` changes how often over. Wear doesn't bring it on. In both of these modes a finished item doesn't
need Mending.

An item with Unbreaking V never wears, so there is nothing for Mending to repair on it. Turn off
`unbreaking_five_never_wears`, or give Mending something else to do:

### Mending perks

Off by default (`mending_perks`). An item with Mending and Unbreaking at its maximum then gets these, whichever Mending mode
is on except `off`. Each has its own setting, and 0 or `false` turns it off:

- Experience orbs you pick up are worth 10% more for each such item you hold or wear.
- Looting on such a weapon has a 25% chance to count one level higher for a kill, and Fortune on such a tool for a block.
- Lying in the world, the item never despawns and doesn't burn in fire or lava. The void, cactus and explosions still
  destroy it.

Items in a Vanilla+ Features grave come back as they were, and get the last perk when they spill out of one.

### Repairs without experience

Repairing with a material in an anvil costs no levels, however often you do it. So do new names. A full repair takes:

| Item | Material |
|---|---|
| Tools and weapons | 1 of their own material |
| Helmets and boots | 2 of their own material |
| Chestplates and leggings | 3 of their own material |
| Anything netherite | Diamonds, in the numbers above |
| Chainmail | 1 iron ingot |
| Bow, crossbow | 2 sticks or string |
| Trident | 2 prismarine shards or crystals |
| Mace | 2 breeze rods |
| Shield | 1 iron ingot or 2 planks |
| Elytra | 1 phantom membrane or 3 leather |
| Fishing rod | 1 stick or string |
| Shears | 1 iron ingot |
| Flint and steel | 1 flint or iron ingot |
| Brush | 1 copper ingot or feather |
| Turtle helmet | 1 turtle scute |
| Wolf armour | 2 armadillo scutes |
| Carrot or warped fungus on a stick | 1 carrot or warped fungus |

Anvils no longer take enchanted books. Two of the same item can still be combined: equal levels don't make the next level,
their progress is added up instead.

Netherite scrap clears what earlier anvil work added to an item's price. Put both in a grindstone, in either order, for free,
or the item on the left and the scrap on the right of an anvil for one level. Everything else on the item stays. It costs one
scrap.

### Lifting curses

A cursed item and an amethyst shard in a grindstone, in either order, take the curses off the item and turn the shard into an
echo shard. A smithing table does the same with the template slot left empty. Everything else on the item stays, and there is
no experience. Curses in a book stay where they are.

### More enchantments on more items

Axes and tridents can have sword enchantments, except Sweeping Edge, which stays with swords. Bows can have Mending and
Infinity together.

- Maces and spears take sword enchantments too, except Sweeping Edge. For a mace that adds Sharpness, Looting and Knockback.
  Sharpness excludes Density, Breach and the others of that kind, and is called Blunted on a mace. It is still Sharpness.
  Spears already have every sword enchantment of the game, so there it only matters for those from other mods.
- Crossbows take Power, Punch, Flame and Infinity. Bows take Piercing, Multishot and Quick Charge, which draws a bow a fifth
  faster per level.
- Horse, wolf and nautilus armour takes the four Protections, Feather Falling, Frost Walker, Soul Speed and Thorns, at the
  enchanting table. They work on the animal and level up when it is hit, and as Thorns, Soul Speed and Frost Walker do their work.
  Wolf armour takes hits in the wolf's place, so there Protection makes it last longer.

None of these are needed for a pinnacle upgrade, but one that is on the item has to be at its maximum and can go up.

### Feather Falling and tridents

- Landing on farmland with Feather Falling doesn't trample it.
- A trident with Loyalty comes back out of the void, and returns to the slot or hand it was thrown from. If something else is
  there by then, it goes to a free slot.
- Impaling also hurts whatever is in water or rain.

### Enchantments you can swap

Off by default (`swappable_enchantments`). One item can then have enchantments that exclude each other, such as Fortune and
Silk Touch. One is active and the others rest. A resting one does nothing and earns nothing, and keeps its level and
progress. The table adds one at rest at level I, and combining two items in an anvil brings them over too.

Press Y with the item in your hand, or with the pointer on it in your inventory or a chest. With one resting enchantment they
swap at once; with more you choose. Swapping is free. If the setting is turned off again, resting enchantments stay on the
item and wait.

### Enchantments that come with Temper

Each has a switch, `enchantment.<name>`. Switched off, it isn't offered anywhere and does nothing. Items keep it, so nothing
is lost if you switch it on again. They are found, levelled and swapped like the others.

| Enchantment | Goes on | Levels | |
|---|---|---|---|
| Replanting | Hoes | I to III | Use the hoe on a ripe crop to harvest every ripe crop in a 3x3, 5x5 or 7x7 square and replant it with one of its own seeds. Each crop wears the hoe by one and earns it a point. Data packs can add crops with the block tag `temper:replanted_crops`. |
| Auto-Smelt | Pickaxes, shovels, axes | I | Blocks drop what a furnace would make of them, with its experience. Doesn't go with Fortune or Silk Touch. |

### Pinnacle upgrades

An item with everything it needs, all at maximum level, is ready for a pinnacle upgrade. Its tooltip says so, with a small
sparkling sword, pickaxe or chestplate. In a smithing table, a pinnacle smithing template, the item and an echo shard raise
one enchantment, picked at random, to one level above its maximum. That costs 30 levels, and 5 more each further time. Doing
it again moves the extra level to another enchantment.

`pinnacle_per_item` lets an item have more than one. Until it has that many, an upgrade picks one that isn't above its
maximum yet and leaves the others alone. With 0 there is no limit, and nothing ever moves.

Templates lie in one of ten ancient city chests and one of 25 End city chests. A template, seven diamonds and a sculk catalyst make two.

What an item needs:

| Item | Needs, all at maximum | What can go up |
|---|---|---|
| Most tools and weapons, armour | Everything it can have, one of each set that excludes each other | Any of them |
| Axe with only combat enchantments | Unbreaking and one combat enchantment | Its combat enchantments |
| Axe with only utility enchantments | Unbreaking, Efficiency, and Fortune or Silk Touch | Efficiency or Fortune |
| Axe with both | Unbreaking, Efficiency, Fortune or Silk Touch, and one combat enchantment | Its combat enchantments, Efficiency or Fortune |
| Trident | Unbreaking, one combat enchantment, and Riptide or both Loyalty and Channeling | Its combat enchantments, Loyalty or Riptide |

- Combat enchantments are the ones swords have, and Impaling.
- Mending, Thorns, Fire Aspect, Punch and Knockback aren't needed and never go up, but if they are there they must be at
  their maximum. The list can be changed.
- Enchantments with a single level never go up unless an upgrade [does something new](#upgrades-that-do-something-new), and
  neither does Unbreaking while V never wears out. Silk Touch can with `silk_touch_pinnacle`. Mending can in two of its
  modes, even though it is on the list.
- [Enchantments that come with Temper](#enchantments-that-come-with-temper) aren't needed. If they are there they must be at
  their maximum, and those with more than one level can go up.
- Curses rule an item out until you [lift them](#lifting-curses).

With swappable enchantments, those that exclude each other share one place. Resting ones aren't needed and aren't picked
while the item has room for another upgrade. Once it is full, further upgrades raise the rest of a raised set, active or
resting, if they are at their maximum: with a limit of one, a sword can end up with Sharpness, Smite and Bane of Arthropods
all above it. After that, the next upgrade puts the whole set back and raises something else. A resting one is also picked if
nothing active is left to raise.

### Upgrades that do something new

With these, the level above the maximum gives the enchantment something new instead of making it stronger, and it can be picked
even if it only has one level or is on the list of those that never go up. Each has a switch, `pinnacle.<enchantment>`.
Switched off, its upgrade is an ordinary one, or none if it only has one level.

| Enchantment | |
|---|---|
| Infinity II | Tipped and spectral arrows are never used up either. |

### Silk Touch II

Off by default (`silk_touch_pinnacle`). A pinnacle upgrade can then raise Silk Touch to II, which picks up blocks that nothing
else does: budding amethyst, spawners with their creature, farmland and dirt paths. They leave no experience. Placed
again, a spawner makes the same creature. `silk_touch_pinnacle_blocks` is the list; `minecraft:vault`,
`minecraft:reinforced_deepslate`, `minecraft:suspicious_sand` and `minecraft:suspicious_gravel` are worth considering.
`minecraft:trial_spawner` works too, but a moved trial spawner probably forgets its cooldown, so it could be farmed again
at once.

## Requirements

- Minecraft 26.4, Java 25
- Fabric Loader 0.20.1 or later and Fabric API 0.169.2 or later

## Settings

The server's settings are in `config/temper.json`. Operators can change them in the game with
`/temper settings <name> <value>`; after editing the file, use `/temper reload`. Clients use the settings of the server they
are on. Those marked * take effect the next time the world is loaded.

| Setting | Default | |
|---|---|---|
| `table_rework` | `true` | The table where you choose. Off: the unmodded table. |
| `bookshelf_placement` | `true` | Shelves count from further away, and chiseled shelves and lecterns count too. |
| `durability_rework` * | `true` | Unbreaking up to V. |
| `unbreaking_five_never_wears` * | `true` | Off: Unbreaking V ignores 80% of wear. |
| `loot_rework` * | `true` | Where each enchantment is found. |
| `no_anvil_books` | `true` | Anvils refuse enchanted books, also with other books. |
| `guaranteed_drops` | `false` | Creatures always drop special enchanted gear, and tridents. |
| `randomized_librarians` | `true` | Librarians sell unidentified books. |
| `always_show_progress` | `false` | Progress bars always show, for everyone. |
| `mending` * | `"keeps"` | `keeps`, `vanilla`, `off`, `pinnacle` or `grows`. |
| `mending_growth_repairs` | `1.0` | How often over the full durability has to be repaired before Mending reaches II in `grows`. |
| `mending_perks` | `false` | Perks for items with Mending and Unbreaking at its maximum. |
| `mending_perk_experience_percent` | `10` | Extra experience from orbs, for each such item. |
| `mending_perk_looting_percent` | `25` | Chance that Looting counts one level higher. |
| `mending_perk_fortune_percent` | `25` | Chance that Fortune counts one level higher. |
| `mending_perk_no_despawn` | `true` | Such items don't despawn. |
| `mending_perk_lava_proof` | `true` | Such items don't burn. |
| `sword_enchantments_on_axes` | `true` | |
| `sword_enchantments_on_tridents` | `true` | |
| `mending_with_infinity` | `true` | Both on one bow. |
| `swappable_enchantments` | `false` | Enchantments that exclude each other on one item. |
| `material_repair` | `true` | The free repairs and the table above. |
| `free_renames` | `true` | |
| `repair_overrides` | `[]` | Your own repair rules, see below. |
| `scrap_clears_cost` | `true` | Netherite scrap clears an item's repair cost. |
| `scrap_anvil_cost` | `1` | Levels for that in an anvil, 0 to 39. A grindstone does it for free. |
| `curse_cleanser` | `true` | Amethyst in a grindstone or a smithing table lifts curses. |
| `pinnacle` * | `true` | Pinnacle upgrades. |
| `pinnacle_base_cost` | `30` | Levels for the first upgrade. |
| `pinnacle_cost_step` | `5` | Levels added for each further one. |
| `pinnacle_per_item` | `1` | How many enchantments may be above their maximum at once. 0: no limit. |
| `pinnacle_excluded` | the five above | Enchantments that aren't needed and never go up. |
| `silk_touch_pinnacle` | `false` | Upgrades can raise Silk Touch to II. |
| `silk_touch_pinnacle_blocks` | the four above | What Silk Touch II picks up. Tags start with `#`. |
| `enchantment.replanting` | `true` | |
| `enchantment.auto_smelt` | `true` | |
| `pinnacle.infinity` | `true` | |
| `structure_shelf_books` | `true` | Enchanted books in the shelves of newly generated structures. |
| `structure_shelf_books_percent` | `1.0` | The chance for each shelf there that can be reached from a side, 0 to 100. |
| `end_city_templates` * | `true` | Pinnacle templates in End city chests, while `pinnacle` is on. |
| `wandering_trader_books` | `true` | Some wandering traders have a treasure enchantment. |
| `master_villager_books` | `true` | Master fletchers and fishermen sell a book for their trade. |
| `sword_enchantments_on_maces` | `true` | |
| `sword_enchantments_on_spears` | `true` | |
| `blunted_maces` | `true` | Sharpness is called Blunted on a mace. |
| `shared_ranged_enchantments` | `true` | Bow enchantments on crossbows and the other way round. |
| `animal_armor_enchantments` * | `true` | Enchantments on horse, wolf and nautilus armour. |
| `feather_falling_spares_farmland` | `true` | |
| `loyalty_returns_from_void` | `true` | |
| `loyalty_returns_to_slot` | `true` | |
| `impaling_hurts_wet_targets` | `true` | |

A repair rule names an item, a material and how many make a full repair. Tags start with `#`:

```json
"repair_overrides": [
  { "item": "minecraft:mace", "material": "minecraft:heavy_core", "units": 1 }
]
```

An entry with a mistake in it is left out. The log and `/temper reload` say which one and why.

Each player's own choices are in `config/temper-client.json`: `always_show_progress`, `show_key_hint`,
`progress_bar_width` and `level_up_notice`. The keys can be changed under Controls.

## Commands

For operators. They work on the item in the main hand, yours if you name nobody.

| Command | |
|---|---|
| `/temper settings [name] [value]` | Shows or changes settings. |
| `/temper reload` | Reads the settings file again. |
| `/temper progress <targets> <points>` | Gives every active enchantment that many points. |
| `/temper max [targets]` | Brings every enchantment on the item to its maximum, but not above. |
| `/temper max full [targets]` | Also adds what the item needs for a pinnacle upgrade. Where enchantments exclude each other it adds the first by name. |
| `/temper pinnacle [targets] [enchantment]` | Raises one enchantment above its maximum: the one you name, or a random one. |

`/temper pinnacle` is free, works on unfinished items and ignores `pinnacle_per_item`: use it twice and two are raised. A
later upgrade in a smithing table moves one of them and leaves the others.

## Good to know

- Librarians who already have offers keep them when Temper is added.
- Fletchers and fishermen who are masters already don't get a book to sell.
- A broken item keeps its enchantments and progress, and can be stored anywhere.
- Wings joined to a chestplate by another mod wear every second in the air. Only about one in ten of those counts as
  progress.
- Removing an enchantment forgets its progress. A resting one keeps it.
- A grindstone takes resting enchantments off with the others.
- When an enchantment leaves an item, one that rested because of it becomes active.
- A spawner picked up with Silk Touch II gives its creature back in any world. Custom settings, such as its delays or
  what else it can spawn, only come back in the world it was picked up in.

## Other mods

- **Tax Free Levels** works alongside. Upgrades cost what the first 30 levels take, wherever you stand.
- **Vanilla+ Features** works alongside. A chestplate keeps its enchantments, progress and upgrades when an elytra is
  joined to it and taken off again, and can level, swap and be upgraded while joined. With Unbreaking V, flying doesn't wear
  it at all. Its graves give everything back as it was. From 1.3.2 on it leaves to Temper what both can do, so Temper's
  settings decide: lifting curses, clearing the repair cost with netherite scrap, and what repairs cost and are made with. Its
  Grind Enchantments is off beside Temper. Older versions still do these themselves, whatever Temper's settings say; each uses
  one shard or one scrap either way.
- Temper doesn't run beside Penchant or Menderman, because they change the same things. Fabric warns about Simple Smithing
  Overhaul for the same reason.

## Testing

Tested on Minecraft 26.4: 56 unit tests; 93 tests on a running server, in each Mending mode and together with Tax Free
Levels 1.5.5 (its build for 26.1) and Vanilla+ Features 1.3.2, including its graves and joined elytra; and one client on
OpenGL that went through the table, the tooltips, a broken item, a pinnacle upgrade, lifting a curse in a smithing table, clearing a repair cost in an anvil, swapping and the progress bars, with
Vanilla+ Features beside it.

Not tested: several players on one server, a separate client on a dedicated server, a Vulkan client, long play, balance,
and other mods that change anvils, loot or enchantments. Built but not yet seen working in a game: `guaranteed_drops`, a
librarian making its own offers, creatures spawning with the new enchantments, and finding a template in an ancient city.

## Known faults

- Combining a fresh item with an upgraded one in an anvil starts the upgrade price again at the first cost.
- For players who aren't operators, a spawner picked up with Silk Touch II keeps only its kind of creature when it is placed
  in another world, or after a later Minecraft version changes how spawners are saved. Custom settings are lost, and a
  spawner of something without an ordinary spawn egg (a wither, or anything that isn't a mob) places empty.
- Swapping has no cooldown, and each swap plays a sound to players nearby.

## Credits

Temper is written from scratch. The ideas behind these parts come from other mods:

- **Penchant** by ThePotatoArchivist: levelling through use, choosing at the table, enchantments by rarity, the durability
  rework.
- **Simple Smithing Overhaul** by pajic: pinnacle upgrades, broken items, netherite repaired with diamonds.
- **Tax Free Levels** by Fourmisain: Temper calls it to charge levels when it is installed.

No code, data, text or art from any of them is in Temper.

Lifting curses comes from the author's own [Amethyst Curse Cleanser](https://github.com/THENATHE/amethyst-curse-cleanser) (MIT),
and clearing the repair cost with netherite scrap from the author's own Vanilla+ Features (MIT), both fitted to Temper.

## Licence

MIT, see [LICENSE](LICENSE).
