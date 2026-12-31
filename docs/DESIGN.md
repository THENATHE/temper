# How Temper is built

For whoever works on the code next. The README describes what players see.

## Where things are

| Package | |
|---|---|
| `config` | Settings, the file, and the split between what is saved and what the loaded world runs on |
| `leveling` | `Leveling` is the arithmetic, `ItemProgress` reads and writes items, `ProgressEvents` decides what earns |
| `table` | The menu, and `TableChoices`, which works out the rows on both sides |
| `loot`, `trading` | Enchantment tiers and their places, the homes of unique ones, unidentified books |
| `durability` | Mending modes and perks, broken items, the definitions of Unbreaking and Mending |
| `repair` | What repairs what, and how many units |
| `station` | The curse cleanser, netherite scrap, and the grindstone slots that know them |
| `swapping` | `SwapRules` decides what is active and what rests, `EnchantmentSwaps` does it on items and answers the swap key |
| `enchantment` | Temper's own enchantments, their switches, and the level the game applies any enchantment at. See [ADDING-ENCHANTMENTS.md](ADDING-ENCHANTMENTS.md) |
| `pinnacle.behaviour` | Upgrades that do something new |
| `silktouch` | What Silk Touch II picks up, and the seal on spawner data |
| `pinnacle` | `PinnacleRules` is the whole rule set without game objects, `Pinnacle` connects it to items |
| `deeds` | What enchantments are there for: `Deed` names it, `DeedRules` gives the points, the rest notices it happen |
| `advancement` | What advancements listen for, `Milestones` for an item's owner, and which advancements are hidden |
| `client.settings` | The settings kit: rows, pages and the two looks. It knows nothing of Temper. `SettingPages` says what goes where, `TemperSettings` ties it to the settings |
| `gilded` | The template and recipe that make gold gear netherite |
| `history` | What named items remember, and when it is written |
| `compat` | Tax Free Levels, by reflection |
| `mixin` | Thin hooks into the game. Rules belong in the packages above. |

## What is stored

On items: `temper:progress` (points by enchantment id), `temper:pinnacle_history` (number of upgrades) and
`temper:unidentified`, `temper:resting_enchantments` (levels by enchantment id; their progress stays in `temper:progress`) and
`temper:block_data_seal`. All fields are optional when read, so later versions can add to them. `temper:pinnacle_preview`
only marks the item in a smithing table's result slot. `temper:history` is four counts and a name, on named gear only.

In the world: `temper:block_data_seal`, the secret that the seals are made with.

Everything else is worked out when needed: whether an item is broken (no durability left), ready for an upgrade, or above
its maximum, and the colour of its name.

## Things that are easy to break

- **Broken items are malformed to the game.** `ItemStack.validateStrict` rejects an item with no durability left, and
  bundles and shulker boxes then give back nothing. Temper lifts that check whatever the settings say. Removing it deletes
  players' items.
- **Components need a codec even if they are never saved**, because clients hash the components of what they click.
- **Fabric's enchantment event can change effects but not remove them.** An emptied effect list still counts as having the
  effect, so Mending's repair is stopped in `EnchantmentHelper.getRandomItemWith`.
- **Fabric drops what the event did to an enchantment unless one of the builder's own methods was called.** Setting the
  definition through the accessor isn't enough, see `EnchantmentDefinitions.letMendingGrow`.
- **Active enchantments stay in the game's own component, and only those.** Everything that reads enchantments then ignores
  resting ones without knowing about them. When both change, write the resting ones first: setting the active ones forgets
  the progress of whatever is on neither list.
- **`/give` shows an item that nobody can pick up** and relies on it despawning a tick later. The no-despawn perk skips it.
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
- Seven settings had other names before 0.5.4; `FormerKeys` has the list. Whatever reads settings takes both names, and the file
  gets today's as soon as it is written. If it has both, today's counts. The command takes the old ones without suggesting them.

Levelling
- Broken items and creative players earn nothing.
- Flying with wings joined to armour wears a point a second; one in ten of those earns, chosen at random so that nothing
  needs storing.
- The data pack tag `temper:keeps_vanilla_levels` exempts enchantments from levelling. `temper:levels_at_basic_rate`,
  `temper:levels_as_armor` and `temper:starts_at_maximum` do the same for items. `temper:levels_as_gold` is the gear that
  `gold_levels_faster` is about.

Deeds
- `wear` works as it did before there were deeds. In `deeds` an enchantment without a rule goes by wear, so another mod's
  enchantment is never stuck. In `both` everything earns from wear, and deeds come on top.
- A new enchantment needs one line, `DeedRules.add(KEY, Deed.KILL, 4)`. A new kind of deed is `new Deed("name")` and a call
  of `Deeds.report(deed, stack, times, doer)` where it happens.
- `DeedRules.addAlways` is for what no wear could teach, such as a shield that blocks well or a harness. It counts under every
  setting.
- An arrow only carries a copy of its bow, so the bow is looked for in the shooter's hands and then in the inventory.
- What happens on the way (Soul Speed, Depth Strider and so on) is looked at once a second, and only if deeds count.

Books at the table
- A book is worth a share of the next level and not a number of points, so it is worth the same on any gear. The share is smaller
  for what any table sells, or shelves of cheap books would replace using the item.
- The level of the book doesn't count, as Temper's own books are all level I. Resting enchantments have to be swapped in first.
- With a grindstone in reach, an enchantment on both the item and the book is fed, and any other still moves onto the book.

Broken items without Mending
- `broken_for_all` and the Mending modes that keep items refuse each other in both directions. A file with both has
  `broken_for_all` read as off. What counts for wear is the mode the world runs on, not one waiting for the next load.

Never wearing out
- An item is repaired when an enchantment change brings it to the level, and otherwise when it is next carried or worn. One in a
  chest keeps its bar until then.
- With `pvp_armor_wear`, armour a player wears is worn by hits the game puts down to another player: blows, arrows, tridents,
  fireworks and TNT. Pets, the wearer's own attacks and harm nobody is named for, such as poured lava, don't count. Those hits wear
  a fifth, what Unbreaking V lets through when it isn't perfect.

Gilded Upgrade
- The recipe copies every component, as the game does from diamond to netherite, so what other mods put on the item stays. The
  number of points lost stays too, not the share.
- Netherite needs many times the points of gold. Progress is fitted to it so that each bar stays as full as it was.

Item history
- Blocks and kills are held in memory and written after five seconds, when the item leaves the hands, and before a click, a throw,
  a death or a disconnect. A crash loses those seconds.
- A change to the held item makes the client start its block over, so nothing is written while a block is being mined. It is
  written as the next one breaks, when the durability changes anyway.
- "Named by" is whoever first named it in an anvil. The game doesn't say who crafted something, and storing that on every item
  would stop them from stacking and fill the world with data.

Swapping
- One enchantment can rest several: Riptide rests both Loyalty and Channeling. Anything at rest wakes once nothing active
  excludes it, so choosing Loyalty brings Channeling back too.
- The client asks for a swap by slot. The server checks the menu, that the slot's item is the player's to change (which rules
  out result slots), the setting and the swap itself.
- What is in the tag `temper:always_on` can rest but not be switched off. The server refuses it, and the chooser goes by the
  same tag. An item from before 0.5.1 that has one switched off keeps it so until the player switches it on.
- The chooser puts enchantments that exclude each other side by side, whatever their state, so that nothing moves in a swap.
- Curses never rest. Books never hold anything at rest. A grindstone strips resting enchantments too.
- An active enchantment put on by a command that the item already has at rest merges with it at the higher level.

Temper's own enchantments
- One that is switched off excludes nothing, holds up no upgrade and earns nothing. If something it excludes joins
  it meanwhile, it goes to rest with its level and progress, so both never work at once. With swapping on it can be
  swapped back in, and otherwise it wakes once the other has left.
- Curses never move off gear, neither onto a book nor onto another item, or a cheap bargain at the table would cost nothing.
- A curse on the table's list is sold by itself (`CursePurchase`), without its book. One onto a book still has to be found first.
- Loot, table and trades check the switch when they choose, not when the world loads, so it applies at once.
- Replanting looks for a property called `age` and takes its highest value as ripe. The seed comes from the crop's own drops,
  then from the player's inventory; with neither the spot stays empty. Every crop goes through Fabric's block break events, so
  land protection has its say. Creative players replant and get no drops.
- Auto-Smelt II counts every drop twice from the same random seed, with Fortune and without, and adds the share of the
  difference. So luck without Fortune never counts as Fortune's, and loot runs only once. What comes by chance, such as flint,
  gets Fortune's chance as often as the share says. The Fortune is read from the item whether or not it rests.
- Auto-Smelt works where a broken block drops its items. Drops that carry data of their own stay as they are.

Pinnacle behaviours
- An enchantment on `pinnacle_excluded` can still be picked for its behaviour. Its switch is what stops that.
- A single level above I counts as I while its switch is off, as with Silk Touch II.

Table
- Creative players skip levels, lapis, books and locks, but not conflicts.
- Chiseled bookshelves unlock enchantments even with `distant_shelves_count` off, from the vanilla positions.
- An enchantment that is switched off can't be moved to a book, because that would destroy it.

Mending
- In `vanilla` and `keeps` it stays where vanilla has it, and costs 4 levels and 45 books at the table once unlocked.
- A broken item acts like an empty hand. Broken armour can still be put on.
- Plain elytra are shown as broken with one point left, where the game stops them flying. Armour with wings isn't, because
  it still protects.
- In `pinnacle` and `grows` the maximum stays below the raised level, so an upgrade is what gets it there. In `grows` a found
  item always has Mending I.
- The tenth in `grows` applies to the durability restored, not to the experience used: an orb is used up as usual. Fractions
  are rounded at random, so small orbs lose nothing on average.
- Levels of Mending and Silk Touch that the current settings give no meaning stay on the item and count as its maximum.
- With `off`, a chest that would only have had Mending gives an ordinary book instead.

Mending perks
- Unbreaking "at its maximum" is whatever the maximum is, so III counts with `unbreaking_up_to_five` off.
- Everything one kill or block drops shares one roll, kept on the `LootContext`. The roll doesn't use the context's own random
  numbers, which may come from a seed.
- An item in the world doesn't age while it has the perk. If the perk is turned off, it gets the time it had left.
- Broken items give no experience or loot perks, but still don't burn or despawn.

Silk Touch II
- It takes the place of the block's own drops and experience in `ServerPlayerGameMode.destroyBlock`. Creative players get
  nothing, as with any block.
- The game only lets operators place a spawner that already has a creature, because creative players can make items with any
  data. A picked-up one carries a seal over its data, made with a secret of the world, and is let through if it fits.
  Without a fitting seal (another world, or a game version that rewrote the data) a spawner gets only its kind of creature,
  set as a spawn egg would, and only for mobs with an ordinary spawn egg. So made up data can't do more than the egg.
  Trial spawners and other operator-only blocks have no such fallback.

Anvil
- A material repair with a new name costs one level if `free_renames` is off. Combining two items keeps vanilla's price.
- Free repairs still wear the anvil down as in vanilla. A rename alone doesn't.
- `anvils_refuse_books` also stops two books being combined.

Netherite scrap
- Works on one item at a time that has a repair cost. The cost is set to 0, as an item's default, and not removed.
- In an anvil it only goes in where neither the game nor another mod has a result. The game's own code takes the levels and the
  one scrap, so Tax Free Levels applies.
- A new name typed in at the same time goes on too. It adds a level if `free_renames` is off, up to the 39 an anvil can show.
- With `scrap_anvil_cost` at 0 the anvil gives it for nothing, as with free repairs. The anvil still wears down.
- Temper has nothing like Vanilla+ Features' Grind Enchantments, since the table already moves enchantments to books.

Curse cleanser
- It goes by the `minecraft:curse` tag, so other mods' curses go too, as they rule out an upgrade just the same. A curse at rest
  (only possible if a data pack makes a curse of something that rested before) goes as well.
- Books of curses don't count, as in the Amethyst Curse Cleanser. Items that stack are cleansed one at a time.
- Only a grindstone lifts curses: with the item and the shard in its slots, or with a shard used on the block for a piece that
  Curse of Binding holds on. Every curse leaves an echo shard, wherever it came from.
- Up to 0.4.1 a bargained curse was marked with `temper:bargained_curse` and left none. The component stays registered, since
  items that have it couldn't be read otherwise. Nothing asks for it or writes it, and it goes when the curse does.
- Taking the result goes by what lies in the slots, not by the setting, so a change in between can't cost a stack of shards.
- Vanilla+ Features hooks the head of `computeResult` and has to see every change of the inputs. Temper comes in right after it.
  Versions before 1.3.2 cleanse and take scrap by themselves, before Temper is asked. The same holds for the anvil and the
  smithing table.

Tiers
- An enchantment's tier follows from its own definition. The first line that fits decides:
  1. Curses have none, and neither does Mending, which has a setting of its own and stays where the game has it.
  2. **Unique**: what the game itself counts as treasure (its tag `minecraft:treasure`), whatever the weight, and anything with a
     `weight` of 1.
  3. **Common**: a `weight` of 5 or more.
  4. **Rare**: everything else, which is a `weight` of 2 to 4.
- The weight is the game's own measure of how often an enchantment should come up. In the game's data it says the same as the anvil
  cost: 10, 5, 2 and 1 go with 1, 2, 4 and 8 levels. Temper's own are priced freely, so for them only the weight counts.
- There were four tiers up to 0.5.3. Three are enough, because there are three ways to come by an enchantment: the table knows it, a
  book turns up in the course of play, or you go and get it. Weights of 5 and 10 differ in how often, not in how.
- `TierRuleTest` applies the rule to every definition and fails if a tag says something else. Data packs can move enchantments
  between the tags `temper:loot/common`, `rare` and `unique`; one in none of them stays where its own data puts it.

Places
- Common: every table from the start, gear that smiths sell, gear in chests and on creatures. No books of them, because nobody needs
  one.
- Rare: librarians, other traders' books, any chest that has an enchanted book, books in structures' shelves and from fishing, gear
  in chests and on creatures.
- Unique: only at home. Each has two homes that suit it, one that a new player can reach and one in great danger (`AddedRolls`).
  Soul Speed (bastions, bartering), Swift Sneak (ancient cities) and Wind Burst (ominous vaults) already have one in the game's own
  loot and get no other.
- The odds of a home go by visits, not by chests: an early one gives its book every fourth visit, a dangerous one every second. That
  is divided by the number of chests with that loot table that such a structure usually has, an estimate from the game's structure files.
  Jungle temples have 2 and End cities about 4, the others 1. The ice box in ancient cities is home to two, so it always has one of
  them.
- As in the game's own tags, `minecraft:non_treasure` is what the table knows and `minecraft:treasure` is the rest.
- An enchantment that is switched off leaves its home to a random rare book.
- What a table knows isn't stored anywhere: it is the common tier plus whatever books stand in chiseled bookshelves around it. So a
  change of tier takes nothing from a world. Impaling and Lure were known up to 0.5.3 and need a book since.
- The advancement for collecting every book took in Impaling and Lure with 0.5.4. Smite stands in for them, which was on the list
  before, so that players who had finished it still have.

Librarians
- Existing offers aren't changed.
- A book from a librarian is always at level I, for which the game asks 2 + 3 + (0 to 14) emeralds, so 5 to 19. A novice asks the
  most, 19, and the price falls evenly to the middle, 12, at level 4: 19, 17, 15, 12, rounded up. The game would double it for
  treasure; Temper doesn't, because the buyer can't choose.
- Stock is the librarian's level: 1 to 4 copies, where the game has 12 of a book you can read beforehand.
- Selling all of them teaches the villager as much as selling out does in the game, which is 12 times 1, 5, 10 or 15 experience. For
  each book that makes 12, 30, 40 and 45.
- With the game's Trade Rebalance on, masters sell books too. They count as level 4.

Pinnacle
- A combat enchantment is one that swords take and pickaxes don't, plus Impaling, without Sweeping Edge and curses. That
  way other mods' sword enchantments count too.
- Fire Aspect or Knockback alone makes an axe a combat axe, but as they never go up it can't be upgraded without another.
- Other mods' enchantments on axes and tridents aren't needed, but have to be at their maximum.
- Unbreaking is always needed and only goes up if V doesn't already stop all wear.
- Which enchantment goes up: under the limit any active one not raised yet, each as likely as the others. At the limit the
  unraised members of groups that already have a raised one, active or at rest. If there are none, one such group goes back to
  its maximum and an active one outside it goes up. The limit counts groups; `PinnacleRules.steps` has the whole rule.
- Resting ones are otherwise only picked if nothing active is left.
- The command doesn't touch the upgrade count, so it never makes the next upgrade dearer.
- The upgrade is only decided once it is paid for, so the result slot shows the item unchanged.
- Fabric's own `conflicts` entry warns about Simple Smithing Overhaul instead of stopping the game.

Tax Free Levels
- Its cheap renames are switched off through Temper's metadata, because Temper has its own.

Item types
- What bows, crossbows and animals' armour take on top is in the enchantment tags `temper:on_bows`, `temper:on_crossbows` and
  `temper:on_animal_armor`, so data packs can add to it. `temper:animal_armor` lists the armour.
- Infinity without arrows answers the game's own question for what a player has to shoot (`Player.getProjectile`), which the
  client asks before drawing and the server before shooting. So whatever is carried comes first, and creatures aren't asked.
- Quick Charge takes the same share off drawing a bow as off loading a crossbow. Only players draw faster; creatures keep
  their own rhythm.
- Frost Walker, Soul Speed and Depth Strider only work on feet in the game's data. Their definitions get the body slot as a world loads,
  which is why that setting waits for the next load.
- Animals' armour never wears, so a hit earns what it would wear a player's armour by. Falls count too, for Feather
  Falling. The rider hears of a level gained, or else the owner if they are within 32 blocks.
- `wolf_armor_never_wears` makes the game see wolf armour as an item without durability. The wear stored on a piece stays there
  and is back with the setting off. The wolf then takes hits itself, behind the armour's 11 points; in the game the
  armour takes them whole, which without wear would make the wolf immortal.
- Animals' armour qualifies for an upgrade although it doesn't wear. It needs what is in `temper:needed_on_animal_armor`,
  one of those that exclude each other. Anything else, other mods' enchantments included, is a choice. The extras on bows,
  crossbows, axes and the like stay a choice. A harness needs nothing, and can be upgraded once something is on it.
- `temper:takes_pinnacle` is what the smithing table accepts for an upgrade.
- On an animal, Thorns IV, Soul Speed IV and Feather Falling V are stronger levels without their behaviour, which is about
  wear or about a player's own movement.
- Cushion and Swiftness on a chestplate whose elytra was taken off neither hold up an upgrade nor get one.
- Depth Strider works on horses and wolves as on players. Nautiluses have their own way of swimming that ignores it, so there
  Temper adds 10% speed for each level. Armour with it earns a point for about every 10 blocks swum, with a rider or with
  the owner within 32 blocks.
- Frost Walker makes no ice under animals if `mobGriefing` is off, as with any creature in the game.
- A trident turns round 8 blocks below the world, if its owner is there and alive. The game removes it at 64.
- Only a trident coming back by Loyalty goes to its old slot. One picked up from the ground goes where any item would.
- The settings screen edits a `SettingsDraft` and hands over only what differs when it closes, so two operators at once don't
  undo each other. It goes through `SettingChanges`, like the command. The client is told what the file says and what is running,
  because they differ for settings that wait for the next load.
- Whether a player may change settings is sent whenever the game sends their commands, and asked again when a change comes in.
- With cheats off, the owner of a single-player world can only change settings while no world is open, as with the command.
- `EnchantmentDescriptions` has a text for each way an enchantment can work under the settings. Enchantments shown under
  another name never get a second line: theirs already ends in the real name.
- Advancements for what is switched off stay loaded and are only hidden, because the game drops those it doesn't know from
  players' files. One that a player has stays visible, with what leads to it. An advancement whose own feature can be off must
  not have a child that doesn't need that feature.
- Sounds and particles for levels and repairs are up to the player's own game, so that they can be switched off there.
- The player's own game sees the Night Vision of Respiration as an ordinary effect. Being ambient without particles tells it apart.
  Beacons and conduits have particles, potions and `/effect` aren't ambient. A data pack or mod could make the same.

## Tests

- `./gradlew test`: the rules, without a game.
- `./gradlew runGameTest`: on a server. `-Pmending=<mode>` sets the Mending mode, `-Psettings=<json>` any
  settings, and `-PotherMods=<jar>,<jar>` adds other mods. The Vanilla+ Features tests do nothing without its jar.
- `./gradlew qaClientLaunch`, then `python3 -I qa/run_client.py <label> [--mod <jar>]`: opens a client on a virtual display,
  goes through every screen and leaves pictures in `qa/runs`. Linux only. `TEMPER_QA_PART=screens`
  limits it to the settings screen, descriptions and advancements.

`python3 art/draw_textures.py` redraws the textures and needs Pillow.
