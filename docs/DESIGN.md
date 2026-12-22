# How Temper is built

For whoever works on the code next. The README describes what players see.

## Where things are

| Package | |
|---|---|
| `config` | Settings, the file, and the split between what is saved and what the loaded world runs on |
| `leveling` | `Leveling` is the arithmetic, `ItemProgress` reads and writes items, `ProgressEvents` decides what earns |
| `table` | The menu, and `TableChoices`, which works out the rows on both sides |
| `loot`, `trading` | Enchantment categories, added chest rolls, unidentified books |
| `durability` | Mending modes, broken items, the Unbreaking definition |
| `repair` | What repairs what, and how many units |
| `pinnacle` | `PinnacleRules` is the whole rule set without game objects, `Pinnacle` connects it to items |
| `compat` | Tax Free Levels, by reflection |
| `mixin` | Thin hooks into the game. Rules belong in the packages above. |

## What is stored

On items: `temper:progress` (points by enchantment id), `temper:pinnacle_history` (number of upgrades) and
`temper:unidentified`. All fields are optional when read, so later versions can add to them. `temper:pinnacle_preview` only
marks the item in a smithing table's result slot.

Everything else is worked out when needed: whether an item is broken (no durability left), ready for an upgrade, or above
its maximum, and the colour of its name.

## Things that are easy to break

- **Broken items are malformed to the game.** `ItemStack.validateStrict` rejects an item with no durability left, and
  bundles and shulker boxes then give back nothing. Temper lifts that check whatever the settings say. Removing it deletes
  players' items.
- **Components need a codec even if they are never saved**, because clients hash the components of what they click.
- **Fabric's enchantment event can change effects but not remove them.** An emptied effect list still counts as having the
  effect, so Mending's repair is stopped in `EnchantmentHelper.getRandomItemWith`.
- **A shift-click moves the result before it counts as taken.** Upgrades and unidentified books are settled before the
  move, and only if there is a free slot.
- **`AnvilMenuMixin` wraps `createResult`** and only touches a result the game's own rules made. Other mods that cancel the
  method keep their results and prices.
- **Commands need the game's own argument types** (`StringArgument`, not Brigadier's), and suggestions can't be lambdas.

## Decisions taken while building

Settings
- Settings the game reads while loading a world wait for the next load. An edit to the file on the title screen needs
  `/temper reload` or a restart.
- A file with a mistake in it is never written over: a command only writes the setting it changes. Unknown entries are kept.

Levelling
- Broken items and creative players earn nothing.
- Flying with wings joined to armour wears a point a second; one in ten of those earns, chosen at random so that nothing
  needs storing.
- The data pack tag `temper:keeps_vanilla_levels` exempts enchantments from levelling. `temper:levels_at_basic_rate`,
  `temper:levels_as_armor` and `temper:starts_at_maximum` do the same for items. There is no list of which kinds of use
  count for which enchantment.

Table
- Creative players skip levels, lapis, books and locks, but not conflicts.
- Chiseled bookshelves unlock enchantments even with `bookshelf_placement` off, from the vanilla positions.
- An enchantment that is switched off can't be moved to a book, because that would destroy it.

Mending
- In `vanilla` and `keeps` it stays where vanilla has it, and costs 4 levels and 45 books at the table once unlocked.
- A broken item acts like an empty hand. Broken armour can still be put on.
- Plain elytra are shown as broken with one point left, where the game stops them flying. Armour with wings isn't, because
  it still protects.
- With `off`, a chest that would only have had Mending gives an ordinary book instead.

Anvil
- A material repair with a new name costs one level if `free_renames` is off. Combining two items keeps vanilla's price.
- Free repairs still wear the anvil down as in vanilla. A rename alone doesn't.
- `no_anvil_books` also stops two books being combined.

Librarians
- Existing offers aren't changed.

Pinnacle
- A combat enchantment is one that swords take and pickaxes don't, plus Impaling, without Sweeping Edge and curses. That
  way other mods' sword enchantments count too.
- Fire Aspect or Knockback alone makes an axe a combat axe, but as they never go up it can't be upgraded without another.
- Other mods' enchantments on axes and tridents aren't needed, but have to be at their maximum.
- Unbreaking is always needed and only goes up if V doesn't already stop all wear.
- The upgrade is only decided once it is paid for, so the result slot shows the item unchanged.
- Fabric's own `conflicts` entry warns about Simple Smithing Overhaul instead of stopping the game.

Tax Free Levels
- Its cheap renames are switched off through Temper's metadata, because Temper has its own.

## Tests

- `./gradlew test`: the rules, without a game.
- `./gradlew runGameTest`: on a server. `-Pmending=vanilla` or `-Pmending=off` sets the Mending mode, and
  `-PotherMods=<jar>,<jar>` adds other mods. The Vanilla+ Features tests do nothing without its jar.
- `./gradlew qaClientLaunch`, then `python3 -I qa/run_client.py <label> [--mod <jar>]`: opens a client on a virtual display,
  goes through every screen and leaves pictures in `qa/runs`. Linux only.

`python3 art/draw_textures.py` redraws the textures and needs Pillow.
