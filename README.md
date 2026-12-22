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

Hold Left Control over an item to see a progress bar under each enchantment, and what repairs the item.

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

### Unbreaking and Mending

Unbreaking goes up to V. Each level ignores another quarter of the wear, and at V the item never wears out.

Mending has three modes:

| `mending` | What it does |
|---|---|
| `keeps` (default) | It no longer repairs with experience. When the item runs out of durability it stays, broken, and does nothing until you repair it. |
| `vanilla` | As in the unmodded game. |
| `off` | It can't be obtained, and does nothing on items that already have it. |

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

### More enchantments on more items

Axes and tridents can have sword enchantments, except Sweeping Edge, which stays with swords. Bows can have Mending and
Infinity together.

### Pinnacle upgrades

An item with everything it needs, all at maximum level, is ready for a pinnacle upgrade. Its tooltip says so, with a small
sparkling sword, pickaxe or chestplate. In a smithing table, a pinnacle smithing template, the item and an echo shard raise
one enchantment, picked at random, to one level above its maximum. That costs 30 levels, and 5 more each further time. Doing
it again moves the extra level to another enchantment.

Templates lie in one of ten ancient city chests. A template, seven diamonds and a sculk catalyst make two.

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
- Enchantments with a single level, such as Silk Touch, never go up, and neither does Unbreaking while V never wears out.
- Curses rule an item out.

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
| `mending` * | `"keeps"` | `keeps`, `vanilla` or `off`. |
| `sword_enchantments_on_axes` | `true` | |
| `sword_enchantments_on_tridents` | `true` | |
| `mending_with_infinity` | `true` | Both on one bow. |
| `material_repair` | `true` | The free repairs and the table above. |
| `free_renames` | `true` | |
| `repair_overrides` | `[]` | Your own repair rules, see below. |
| `pinnacle` * | `true` | Pinnacle upgrades. |
| `pinnacle_base_cost` | `30` | Levels for the first upgrade. |
| `pinnacle_cost_step` | `5` | Levels added for each further one. |
| `pinnacle_per_item` | `1` | How many enchantments may be above their maximum at once. |
| `pinnacle_excluded` | the five above | Enchantments that aren't needed and never go up. |

A repair rule names an item, a material and how many make a full repair. Tags start with `#`:

```json
"repair_overrides": [
  { "item": "minecraft:mace", "material": "minecraft:heavy_core", "units": 1 }
]
```

Each player's own choices are in `config/temper-client.json`: `always_show_progress`, `show_key_hint`,
`progress_bar_width` and `level_up_notice`. The key can be changed under Controls.

`/temper progress <targets> <points>` gives held items progress, for operators.

## Good to know

- Librarians who already have offers keep them when Temper is added.
- A broken item keeps its enchantments and progress, and can be stored anywhere.
- Wings joined to a chestplate by another mod wear every second in the air. Only about one in ten of those counts as
  progress.
- Removing an enchantment forgets its progress.

## Other mods

- **Tax Free Levels** works alongside. Upgrades cost what the first 30 levels take, wherever you stand.
- **Vanilla+ Features** works alongside. A chestplate keeps its enchantments, progress and upgrades when an elytra is
  joined to it and taken off again, and can level and be upgraded while joined.
- Temper doesn't run beside Penchant or Menderman, because they change the same things. Fabric warns about Simple Smithing
  Overhaul for the same reason.

## Testing

Tested on Minecraft 26.4: 33 unit tests; 35 tests on a running server, in each Mending mode and together with Tax Free
Levels 1.5.5 (its build for 26.1) and Vanilla+ Features 1.3.1; and one client on OpenGL that went through the table, the
tooltips, a broken item and a pinnacle upgrade, with Vanilla+ Features and Tax Free Levels beside it.

Not tested: several players on one server, a separate client on a dedicated server, a Vulkan client, long play, balance,
and other mods that change anvils or enchantments. Built but not yet seen working in a game: `guaranteed_drops`, a
librarian making its own offers, creatures spawning with the new enchantments, and finding a template in an ancient city.

## Known faults

- While you hold broken shears, a broken brush or a broken flint and steel, that hand can't trade with a villager, mount
  an animal or use an item frame. Use the other hand or another slot.
- Combining a fresh item with an upgraded one in an anvil starts the upgrade price again at the first cost.
- Broken shears still disarm tripwire.
- A mistake in a `repair_overrides` entry is not reported: units that aren't a whole number become 1, and an unknown
  material leaves the item unrepairable.

## Credits

Temper is written from scratch. The ideas behind these parts come from other mods:

- **Penchant** by ThePotatoArchivist: levelling through use, choosing at the table, enchantments by rarity, the durability
  rework.
- **Simple Smithing Overhaul** by pajic: pinnacle upgrades, broken items, netherite repaired with diamonds.
- **Tax Free Levels** by Fourmisain: Temper calls it to charge levels when it is installed.

No code, data, text or art from any of them is in Temper.

## Licence

MIT, see [LICENSE](LICENSE).
