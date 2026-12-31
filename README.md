# Temper

<img src="src/main/resources/assets/temper/icon.png" alt="Temper icon: a diamond sword on an anvil" width="96">

Gear that gets better the more you use it, for Minecraft 26.4 (Fabric). Enchantments start at level I and level up through
use, the enchanting table lets you pick what you want, anvil repairs cost materials instead of experience, and a finished
item can go one level past the maximum. On top of that come new enchantments, curses that are a trade, more enchantments on
more kinds of items, and a settings screen where nearly every part can be switched off.

Install it on the server and on every client. In single player that is just your own game.

**This is a test build.** What has been tested and what hasn't is listed [below](#testing). Please report problems under
[Issues](https://github.com/THENATHE/temper/issues).

## What it does

### Enchantments level up through use

Every enchantment on an item earns one point each time the item would lose durability. Armour earns a point for every
point of durability a hit would cost, and one more for each hostile creature you kill while wearing it. Durable gear
needs more points per level, and gold gear half as many (`gold_levels_faster`). Unbreaking never slows this down.
`leveling_cost_percent` makes every level take more or less; since 0.5.0 a level takes half as much again as before.

Each enchantment that can still gain a level has a progress bar under it, and the tooltip says what repairs the item. One
at its maximum has no bar. With `always_show_progress` off on the server, hold Left Control to see the bars, or set a key
for "Always Show Levelling Progress" under Controls. Hold Left Alt to read what each enchantment does. A gold star marks
an enchantment at its maximum, a blue one an enchantment above it. Only you hear and see it when your item gains a level.

**Levelling by deeds.** `progress_source` decides what counts: `wear` (as above), `deeds` (only what the enchantment is
there for) or `both`, the default. Enchantments from other mods always go by wear.

| Enchantment | Points from deeds |
|---|---|
| Unbreaking, Infinity, Multishot, Quick Charge | 1 for each use that wears the item |
| Efficiency, Silk Touch | 1 for each block the tool is made for |
| Fortune | 5 for each block whose drops it can affect |
| Sharpness, Looting, Cleaving | 4 for each kill |
| Smite, Bane of Arthropods | 5 for each undead or arthropod killed |
| Impaling | 5 for each kill of a sea creature or of anything in water or rain |
| Knockback, Fire Aspect, Channeling, Frost | 1 for each hit |
| Sweeping Edge | 2 for each other creature the sweep hits |
| Density, Wind Burst | 3 for each smash |
| Breach | 2 for each hit on someone in armour |
| Lunge, Riptide | 1 for each lunge or launch |
| Loyalty | 2 for each return |
| Power, Punch, Piercing | 2 for each arrow that hits |
| Flame | 1 for each arrow that hits |
| Luck of the Sea, Lure, Double Catch, Long Cast | 1 for each catch |
| Protection | 1 for every 4 damage, at least 1 a hit |
| Fire and Projectile Protection | 2 for the same, from their kind of damage |
| Blast Protection, Feather Falling | 3 for the same, from their kind of damage |
| Thorns | 4 each time it hurts someone |
| Aqua Affinity | 1 for each block mined under water |
| Respiration | 1 for each second of holding your breath |
| Depth Strider, Frost Walker, Soul Speed, Swift Sneak | 1 for each second of moving in water, on frosted ice, on soul blocks, or sneaking |

The shield enchantments, Replanting, Swiftness and Cushion always level from what they do, whatever the setting says.

**Feeding books.** Put an item in the enchanting table with an enchanted book of something it already has. Picking that
enchantment uses it up from the book and brings it a quarter of the way to its next level, or a tenth if any table sells
it. It costs nothing else, and anything else in the book stays there. Resting enchantments and Mending take no books.

**Items with a history.** Gear you have named in an anvil remembers how many blocks it mined, what it killed, how often it
was repaired and broken, and who named it first. Its tooltip shows it. These are a few numbers on the item itself.

### An enchanting table where you choose

- The table lists everything the item can have. Pick one, pay its levels and one lapis lazuli, and it goes on at level I.
- Dearer enchantments need more books around the table. A bookshelf counts as 3 books, a lectern as 3 or 4, a chiseled
  bookshelf as many as it holds.
- Shelves count up to three blocks away and two up or down, with nothing needing to be left clear.
- Only common enchantments are known from the start. For the others, find the book and put it in a chiseled bookshelf near
  the table.
- With a grindstone near the table you can move an enchantment off an item onto a book. It starts again at level I.
- With a grindstone near the table and a second item in the other slot, an enchantment moves from the first item to the
  second with its level and progress. It needs as many books as moving it onto a book and costs levels: more for a higher
  level and a dearer enchantment (`transfer_price_percent`). An enchantment above its maximum stays where it is. A cursed
  item can't be given anything, and neither can one that has the enchantment already. With swappable enchantments, one the
  second item excludes arrives at rest. Maximum levels that horse armour, nautilus armour and harnesses got for nothing
  only move at level I; levels earned through use move in full.
- Curses never move, neither to another item nor onto a book. [Lift them](#curses) with amethyst.

### Finding enchantments

How often the game itself would hand out an enchantment, its weight, decides how you come by it:

- **Common** ones (a weight of 5 or more) are known to every table: Sharpness, Smite, Protection, Efficiency, Unbreaking,
  Power, Feather Falling and the like.
- **Rare** ones (2 to 4), such as Fortune, Looting, Respiration and Flame, need their book first. Librarians sell them, and
  any chest that can have an enchanted book has one of these.
- **Unique** ones (1, and the game's own treasure) are only found at home:

| Enchantment | Easy to reach | Dangerous |
|---|---|---|
| Silk Touch | Village tanneries | The ice box in ancient cities |
| Frost Walker | Houses in snowy villages | The ice box in ancient cities |
| Infinity | Pillager outposts | End cities |
| Channeling | Supply chests in shipwrecks | Chests at trial chamber intersections |
| Thorns | Jungle temples | Hoglin stables in bastions |
| Auto-Smelt | Village weaponsmiths | Bastion treasure |
| Soul Speed | | Bastions, and bartering with piglins |
| Swift Sneak | | Ancient cities |
| Wind Burst | | Ominous vaults |

For the first six, about every fourth visit to the easy place gives the book, and every second to the dangerous one.

Librarians sell unidentified books that show their enchantment once you have bought them, for 19 emeralds and a book from a
novice down to 12 at level 4. They have as many as their level.

Mending is where the game has it. Data packs can move enchantments with the tags `temper:loot/common`, `temper:loot/rare` and
`temper:loot/unique`, and change which ones chests put in books with `temper:found_in_books`.

Books also turn up in a few other places, always at level I:

- A few bookshelves in strongholds, woodland mansions and villages, and in structures from other mods, are chiseled ones
  with an enchanted book to take home. This only happens as a structure generates: shelves in existing chunks and those you
  build are never touched. Packs can add or rule out structures with the tags `temper:shelf_books` and
  `temper:no_shelf_books`.
- One in four wandering traders has a treasure enchantment for 48 to 64 emeralds and a book.
- Master fletchers sell a book for bows or crossbows, and master fishermen one for fishing rods, for 36 emeralds and a book.
- Bastion treasure chests have a [Gilded Upgrade](#gold-and-the-gilded-upgrade) in about one of four.

### Unbreaking and Mending

Unbreaking goes up to V. Each level ignores another quarter of the wear, and at V the item never wears out. An item that
reaches V is repaired in full, and so is one that already has it once you carry it.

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

Three more settings, all off by default:

- `broken_for_all`: every item stays, broken, when it runs out of durability, with or without Mending. It only goes with
  `mending` at `vanilla` or `off`, and is refused otherwise.
- `mending_from_material`: in every Mending mode except `off`, an item with Mending that you hold or wear takes a piece of its
  repair material from your inventory once that much durability is gone, or at the last moment before it breaks. It counts
  as an anvil repair for `grows`.
- `pvp_armor_wear`: armour with Unbreaking V still wears from other players' blows, arrows, tridents, fireworks and TNT, a
  fifth as fast as without Unbreaking. It can break, but it stays and can be repaired. Nothing else wears it, and pets
  don't count as players.

**Click to mend** (`click_to_mend`). Where Mending repairs with experience, which it doesn't in the default mode `keeps`,
sneak and use the item with the other hand empty to put your own experience into it, up to 20 points at a time. Bows,
crossbows, tridents, shields, spears and fishing rods keep their own use instead.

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
| Wolf armour, if `wolf_armor_never_wears` is off | 2 armadillo scutes |
| Carrot or warped fungus on a stick | 1 carrot or warped fungus |

Anvils no longer take enchanted books. Two of the same item can still be combined: equal levels don't make the next level,
their progress is added up instead.

Netherite scrap clears what earlier anvil work added to an item's price. Put both in a grindstone, in either order, for free,
or the item on the left and the scrap on the right of an anvil for one level. Everything else on the item stays. It costs one
scrap.

### More about anvils and repairs

- **No price is too high.** An anvil shows what the work costs, also above 39 levels, and does it if you have them. Turn on
  `too_expensive` for the unmodded limit. A whole stack still can't be enchanted at once. A line on the anvil's screen says
  how much of the price is there because of earlier work.
- **Price by the result** is off by default (`price_by_result`). Combining then costs what the finished item has on it, the
  same however often it has been in an anvil, and leaves no repair cost behind.
- **Mend the anvil.** Sneak and use an iron ingot on a chipped or damaged anvil to mend it by one stage. Without sneaking
  the anvil opens as usual.
- **Field repair kit.** Flint, an iron ingot, leather and string make one. Hold it in one hand and damaged gear in the other,
  and use it: it takes one piece of material from your inventory, the same that an anvil would, and restores half as much.
  It brings broken items back too. A kit lasts for 24 repairs.
- **Salvage.** A stonecutter cuts tools, weapons and armour back into some of their material: half of it from an unworn item,
  less the more it is worn, and nuggets where it isn't enough for an ingot. Netherite gear gives diamonds or netherite
  scrap. Its enchantments are lost. Chestplates with an elytra joined to them are refused; take the elytra off first.

### Gold, and the Gilded Upgrade

Gold gear needs half the points to level. One in four bastion treasure chests has a Gilded Upgrade smithing template. With
it and a netherite ingot, a smithing table turns gold gear straight into netherite. Enchantments, resting ones, pinnacle
levels, name and trim stay, and every progress bar stays as full as it was. A template, seven diamonds and one
netherite scrap make two.

### Curses

Every curse is a trade: it costs something and gives something back (`cursed_bargains`; off, Binding and Vanishing are as
in the unmodded game and the new ones do nothing).

| Curse | Goes on | The price | What you get |
|---|---|---|---|
| Curse of Binding | Armour | Can't be taken off, not even by dying | Wears half as fast |
| Curse of Vanishing | Anything | Gone when you die | Its enchantments level 25% faster |
| Brittle | Anything that wears | Wears twice as fast, whatever its Unbreaking | Its enchantments level twice as fast |
| Weight | Armour | 5% slower for each piece | 15% knockback resistance for each piece |
| Hunger | Tools | Every use makes you hungrier | Mines 25% faster |
| Recklessness | Weapons | You take 25% more damage while holding it | You deal 25% more damage |
| Refusal | Anything that wears | No repair of any kind until the curse is lifted | Wears half as fast |
| Vampiric | Armour | Two hearts less health | Melee hits heal you for 25% of the damage |

Several Vampiric pieces count as one. Brittle and Refusal can't share an item; if an item ends up with both anyway, only
Brittle works. A cursed item has a red name, which is only how it is shown, and can't take a pinnacle upgrade until the
curse is lifted.

**A cursed bargain.** Press "Cursed" in the enchanting table and the next enchantment costs half the levels and needs half
the books, but a random curse that fits the item comes with it. The table names the possible curses before you pay. Anything
that costs levels still costs at least one.

**Buying a curse.** The table also sells every curse that fits the item by itself, under a red "Curses" heading, for 10
levels (`curse_price_levels`), one lapis lazuli and no books. Nothing gets cheaper for it (`curse_purchase`).

**Cursed loot.** The best gear found in chests (diamond, netherite, tridents and maces) has a 20% chance to come with its
enchantments a level higher, never above their maximum, and with a curse.

**Lifting curses.** A cursed item and an amethyst shard in a grindstone, in either order, take the curses off the item and
turn the shard into an echo shard, one for each cleanse however many curses come off. Everything else on the
item stays, and there is no experience. Curses in a book stay where they are. Armour held on by Curse of Binding doesn't
have to come off first: use an amethyst shard on a grindstone while wearing it. Each shard frees one piece, from the head
down. Sneak to skip this.

### More enchantments on more items

Axes and tridents can have sword enchantments, except Sweeping Edge, which stays with swords. Bows can have Mending and
Infinity together.

- Maces and spears take sword enchantments too, except Sweeping Edge. For a mace that adds Sharpness, Looting and Knockback.
  Sharpness excludes Density, Breach and the others of that kind, and is shown as Blunted on a mace. That is only its name
  on screen: the item has Sharpness, so other mods and data packs see nothing unusual. Spears already have every sword
  enchantment of the game, so there it only matters for those from other mods.
- Crossbows take Power, Punch, Flame and Infinity. Bows take Piercing, Multishot and Quick Charge, which draws a bow a fifth
  faster per level.
- A bow or crossbow with Infinity shoots plain arrows even when you carry none (`infinity_needs_no_arrow`). Arrows you do
  carry are used first, and tipped and spectral arrows still have to be carried.
- Horse, wolf and nautilus armour takes the four Protections, Feather Falling, Frost Walker, Soul Speed, Depth Strider and
  Thorns, at the enchanting table. They work on the animal. They level up when it is hit, and as Thorns, Soul Speed, Frost
  Walker and Depth Strider do their work. A nautilus swims 10% faster for each level of Depth Strider. Nautilus armour doesn't
  take Frost Walker, which would freeze the water the nautilus swims in; on a piece that has it from an earlier version it
  does nothing.
- Wolf armour never wears (`wolf_armor_never_wears`). The wolf takes hits itself, reduced by the armour and its enchantments,
  and can die in it. Armour that was already worn counts as new. Switched off, wolf armour takes hits in the wolf's place
  as in the unmodded game.

Apart from one Protection and Feather Falling on animal armour, none of these are needed for a pinnacle upgrade, but one
that is on the item has to be at its maximum, and an upgrade can raise it.

### Feather Falling and tridents

- Landing on farmland with Feather Falling doesn't trample it.
- A trident with Loyalty comes back out of the void, and returns to the slot or hand it was thrown from. If something else is
  there by then, it goes to a free slot.
- Impaling also hurts whatever is in water or rain.

### Enchantments you can swap

One item can have enchantments that exclude each other, such as Fortune and Silk Touch (`swappable_enchantments`). One is
active and the others rest. A resting one does nothing and earns nothing, and keeps its level and progress. The table adds
one at rest at level I, and combining two items in an anvil brings them over too. If the setting is turned off, resting
enchantments stay on the item and wait.

**Switching enchantments off.** Don't want Knockback, Thorns or Frost Walker right now? You can switch them off and on
again (`disable_enchantments`). One that is off does nothing and earns nothing, and keeps its level and progress. It still
excludes what it excluded, and still counts for a pinnacle upgrade, though an upgrade never picks it. Curses can't be
switched off, and neither can enchantments nobody would want off, such as Mending, Unbreaking, Sharpness and Protection.
Those can still be swapped for one they exclude. Data packs can change which they are with the enchantment tag
`temper:always_on`.

**The swap key.** Hold Y with the item in your hand, or with the pointer on it in your inventory or a chest. A wheel shows
what is on the item: a check for on, a red cross for off, a dash for at rest. Enchantments that exclude each other are
side by side. Point at one to read what choosing it does and what the enchantment itself does; everything it can't be on
together with turns red. Let go to choose. A short tap leaves the wheel open for a click, a number key or the swap key;
right click or Escape closes it.

Prefer a list? Set `swap_chooser` to `menu` on the "Just for You" page. The key then opens a menu with two sections:
"Switch between" for enchantments that exclude each other, and "Toggle on/off" for those you can switch off. Click one or
press its number.

With switching off disabled and a single possible swap, the key swaps at once. All of it is free. The key also works from
a slot of Hotkey Wheel, where it opens the same wheel or menu.

All of Temper's keys work from a slot of Hotkey Wheel, also those without a key of their own. The two you would normally
hold, for progress bars and descriptions, switch what they show on or off when picked there; the bars can only be switched
where `always_show_progress` is off on the server.

### Enchantments that come with Temper

Each has a switch, `enchantment.<name>`. Switched off, it isn't offered anywhere and does nothing. Items keep it, so nothing
is lost if you switch it on again. If you add something it excludes in the meantime, it goes to rest and keeps its level
and progress. They are found, levelled and swapped like the others, and none is ever needed for a pinnacle upgrade.

| Enchantment | Goes on | Levels | |
|---|---|---|---|
| Replanting | Hoes | I to III | Use the hoe on a ripe crop to harvest every ripe crop in a 3x3, 5x5 or 7x7 square and replant it with one of its own seeds. Each crop wears the hoe by one and earns it a point. Data packs can add crops with the block tag `temper:replanted_crops`. |
| Auto-Smelt | Pickaxes, shovels, axes | I | Blocks drop what a furnace would make of them, with its experience. Blocks that come back as themselves, such as stone, give none. Doesn't go with Fortune or Silk Touch. |
| Frost | Swords, spears, maces, axes, tridents | I to II | Hits slow the target for 2 or 3 seconds and freeze it for 1 or 2. Doesn't go with Fire Aspect. |
| Cleaving | Axes | I to III | 1, 1.75 or 2.5 more damage, and a shield stays disabled 1 second longer per level. Doesn't go with Sharpness, Smite and the like. Makes an axe a combat axe. |
| Reflect | Shields | I to III | Blocked arrows fly back at the shooter with 70, 85 or 100% of their speed. |
| Spikes | Shields | I to III | Blocking a melee attack does 1, 2 or 3 damage to the attacker. |
| Brace | Shields | I to III | An axe disables the shield for 4, 3 or 2 seconds instead of 5. |
| Double Catch | Fishing rods | I to III | A 10, 20 or 30% chance of a second catch. |
| Long Cast | Fishing rods | I to III | Casts 15% faster and allows 8 more blocks of line per level. |
| Sear | Fishing rods | I | Food you catch comes cooked, with a smoker's experience. |
| Cushion | Elytra | I to III | Flying into a wall does 20, 40 or 60% less damage. |
| Swiftness | Elytra, animal armour, harnesses | I to III | Elytra have 8% less drag per level. Horses, wolves and nautiluses are 10, 20 or 30% faster, and happy ghasts 40, 60 or 80%. `swiftness_on_elytra` and `swiftness_on_animal_armor` switch the two halves. |

Cushion and Swiftness also work on a chestplate that Vanilla+ Features joined an elytra to, whichever of the two has them.
You can enchant it joined or apart, and each part keeps what it has when you separate them. On a chestplate whose elytra
was taken off they don't count for a pinnacle upgrade until it is joined again. The tooltip of a joined chestplate lists
what the elytra has under "On the elytra:". Only Cushion and Swiftness work and learn from there; the rest wait until you
take the elytra off.

### Pinnacle upgrades

An item with everything it needs, all at maximum level, is ready for a pinnacle upgrade. Its tooltip says so, with a small
sparkling sword, pickaxe or chestplate. In a smithing table, a pinnacle smithing template, the item and an echo shard raise
one enchantment, picked at random, to one level above its maximum. That costs 30 levels, and 5 more each further time. Each
further upgrade raises another one, until everything that can go up has.

`pinnacle_per_item` limits how many an item can have (0, the default, is no limit). At the limit, another upgrade moves an
extra level to a different enchantment.

An item with every upgrade it can take has its name in moving rainbow colours (`pinnacle_names_rainbow`). That is only how
it is shown; a cursed item stays red.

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
- Mending, Thorns, Fire Aspect, Punch, Knockback and Frost Walker aren't needed, but if they are there they must be at their maximum.
  They only go up if an upgrade [does something new](#upgrades-that-do-something-new) for them. The list can be changed.
- Boots need Soul Speed unless `pinnacle_requires_soul_speed` is off.
- Animal armour needs one Protection and Feather Falling. A harness needs nothing: Swiftness at its maximum is enough.
- Enchantments with a single level never go up unless an upgrade [does something new](#upgrades-that-do-something-new), and
  neither does Unbreaking while V never wears out. Silk Touch can with `silk_touch_pinnacle`. Mending can in two of its
  modes, even though it is on the list.
- [Enchantments that come with Temper](#enchantments-that-come-with-temper) aren't needed. If they are there they must be at
  their maximum, and those with more than one level can go up.
- Curses rule an item out until you [lift them](#curses).

With swappable enchantments, those that exclude each other share one place. Resting ones aren't needed and aren't picked
while the item has room for another upgrade. Once it is full, further upgrades raise the rest of a raised set, active or
resting, if they are at their maximum: with a limit of one, a sword can end up with Sharpness, Smite and Bane of Arthropods
all above it. After that, the next upgrade puts the whole set back and raises something else. A resting one is also picked if
nothing active is left to raise.

### Upgrades that do something new

With these, the level above the maximum gives the enchantment something new instead of making it stronger: Efficiency VI
digs as fast as Efficiency V. It can be picked even if the enchantment only has one level or is on the list of those that
aren't needed. Each has a switch, `pinnacle.<name>`. Switched off, its upgrade is an ordinary stronger level, or none if it
only has one level.

| Upgrade | |
|---|---|
| Sharpness VI on a sword: Butcher | Creatures that drop meat drop one more of each kind, never rotten flesh. The item tag `temper:butchered_meats` is the list. |
| Sharpness VI on an axe: Beheading | Zombies, skeletons, wither skeletons, creepers and piglins have a 5% chance (`pinnacle_beheading_percent`) to drop their head. |
| Sweeping Edge IV | After a sweep, the next attack is ready in 20% less time. |
| Knockback III | Throws the target about three blocks up as well. |
| Fire Aspect III | Use the weapon to light campfires, candles and TNT. Sneak and use it to light a fire. Each costs 1 durability. |
| Looting IV | Drops that are one or none, such as blaze rods and ender pearls, are always there. Skulls and other rare drops are not affected. |
| Bane of Arthropods VI | Works on sea creatures, silverfish, endermites and shulkers too. The entity type tag `temper:bane_of_arthropods_pinnacle` is the list. |
| Density VI | A smash counts as a fall of at least 4 blocks (`pinnacle_density_floor`). |
| Breach V | A blocked hit puts the shield out of action for 5 seconds, as an axe does. |
| Infinity II | Tipped and spectral arrows are never used up either. |
| Flame II | Arrows light campfires and candles where they land, and TNT they hit, even after rain or water put them out. Targets burn for 10 seconds instead of 5. |
| Punch III | Arrows shot while sneaking pull the target towards you. |
| Multishot II | Shoots five bolts for one arrow. |
| Quick Charge IV | A crossbow in the off hand reloads itself in a second, with arrows you carry. On a bow it is a stronger level. |
| Piercing V | A bolt that has gone through all it can drops as an item instead of vanishing. |
| Loyalty IV | What a thrown trident kills drops its items and experience, and they come back with the trident. |
| Riptide IV | Also works on dry land, at half strength, while you stand on the ground. |
| Channeling II | The lightning spares you, dropped items and experience, and starts no fires. |
| Efficiency VI | Mining is as fast under water as on land. |
| Aqua Affinity II | Mining is as fast off the ground as on it. |
| Respiration IV | You see clearly while your head is under water. |
| Fire Protection V | Lava and fire can't hurt you for 5 seconds after you touch lava. Then it rests for 60 seconds. |
| Blast Protection V | Explosions don't throw you. Wind charges still do. |
| Projectile Protection V | Arrows don't push you. |
| Thorns IV | No longer wears the armour. |
| Feather Falling V | Ender pearls don't hurt you. |
| Depth Strider IV | Flowing water doesn't push you. Bubble columns still do. |
| Frost Walker III | Also makes a crust on lava. It holds while you are near, then glows and melts back into the same lava. |
| Soul Speed IV | No longer wears the boots. |
| Auto-Smelt II | Off by default (`auto_smelt_fortune`). With Fortune IV on the same tool, even at rest, drops get half of what Fortune would have added (`auto_smelt_fortune_percent`). |
| Swift Sneak IV | Your steps make no vibrations, even when you run. Landing and shriekers still count. |
| Lure IV | Fish bite just as fast without open sky. |
| Luck of the Sea IV | Junk catches become treasure, and enchanted treasure has only rare and treasure enchantments. Those found only in their own structures never come up. |

- Butcher and Beheading are only shown under those names: the item still has Sharpness, so other mods and data packs see
  nothing unusual, and the description ends with the Sharpness level it counts as. On other items Sharpness VI is a
  stronger Sharpness.
- Thorns and Soul Speed still earn progress for the armour: the wear they would have cost counts as if it had happened.
- Respiration uses a hidden Night Vision effect from the server and changes nothing about how the game draws, so it works
  with shaders wherever Night Vision does.
- On animal armour, the upgrades of the Protections, Frost Walker and Depth Strider work for the animal. Thorns IV, Soul
  Speed IV and Feather Falling V are simply stronger there.
- An item that was above its maximum before 0.4.0, such as an Efficiency VI pickaxe, now has the new effect instead of the
  stronger number.

### Silk Touch II

A pinnacle upgrade can raise Silk Touch to II (`silk_touch_pinnacle`), which picks up blocks that nothing
else does: budding amethyst, spawners with their creature, farmland and dirt paths. They leave no experience. Placed
again, a spawner makes the same creature. `silk_touch_pinnacle_blocks` is the list; `minecraft:vault`,
`minecraft:reinforced_deepslate`, `minecraft:suspicious_sand` and `minecraft:suspicious_gravel` are worth considering.
`minecraft:trial_spawner` works too, but a moved trial spawner probably forgets its cooldown, so it could be farmed again
at once.

## Requirements

- Minecraft 26.4, Java 25
- Fabric Loader 0.20.1 or later and Fabric API 0.169.2 or later

## Settings

Every setting is on a screen of its own, in the game. Open it from Mod Menu, if you have it, or with the "Open Settings" key,
which you set under Controls. Everyone can look; changing the world's settings takes the same permission as `/temper`.
Settings with a clock apply when the world loads. "Just for You" has your own choices and can always be changed. In single
player without cheats, the world's settings are read-only in the world and can be changed from the title screen. In a small
window, point at a shortened name to read all of it.

The server's settings are in `config/temper.json`. Operators can also change them with `/temper settings <name> <value>`;
after editing the file, use `/temper reload`. Clients use the settings of the server they are on. Those marked * take effect
the next time the world is loaded.

| Setting | Default | |
|---|---|---|
| `pick_at_table` | `true` | The table where you choose. Off: the unmodded table. |
| `distant_shelves_count` | `true` | Shelves count from further away, and chiseled shelves and lecterns count too. |
| `feed_books` | `true` | The table takes books of what an item already has as progress. |
| `feed_books_percent` | `25` | What such a book is worth, in percent of the next level. |
| `feed_books_common_percent` | `10` | The same for enchantments any table sells. |
| `transfer_enchantments` | `true` | Enchantments can move from item to item at the table. |
| `transfer_price_percent` | `100` | Changes the price of that. 0: free. |
| `progress_source` | `"both"` | `wear`, `deeds` or `both`. |
| `leveling_cost_percent` | `100` | How much practice every level takes, 10 to 1000. 200 is twice as much. |
| `gold_levels_faster` | `true` | Gold gear needs fewer points. |
| `gold_leveling_speed` | `2` | How many times as fast. |
| `item_history` | `true` | Named gear remembers what it has been through. |
| `always_show_progress` | `true` | Progress bars always show, for everyone. |
| `unbreaking_up_to_five` * | `true` | Unbreaking up to V. |
| `unbreaking_five_never_wears` * | `true` | Off: Unbreaking V ignores 80% of wear. |
| `broken_for_all` | `false` | Every item stays when it breaks. Only while `mending` is `vanilla` or `off`. |
| `pvp_armor_wear` | `false` | Hits from other players wear armour with Unbreaking V, and can break it. |
| `wolf_armor_never_wears` | `true` | Wolf armour never wears, and protects like horse armour instead of taking hits in the wolf's place. |
| `mending` * | `"keeps"` | `keeps`, `vanilla`, `off`, `pinnacle` or `grows`. |
| `mending_growth_repairs` | `1.0` | How often over the full durability has to be repaired before Mending reaches II in `grows`. |
| `mending_from_material` | `false` | Items with Mending use material you carry. |
| `click_to_mend` | `true` | Sneak and use an item to mend it with your own experience, where Mending repairs with experience. |
| `mending_perks` | `false` | Perks for items with Mending and Unbreaking at its maximum. |
| `mending_perk_experience_percent` | `10` | Extra experience from orbs, for each such item. |
| `mending_perk_looting_percent` | `25` | Chance that Looting counts one level higher. |
| `mending_perk_fortune_percent` | `25` | Chance that Fortune counts one level higher. |
| `mending_perk_no_despawn` | `true` | Such items don't despawn. |
| `mending_perk_lava_proof` | `true` | Such items don't burn. |
| `material_repair` | `true` | The free repairs and the table above. |
| `free_renames` | `true` | |
| `repair_overrides` | `[]` | Your own repair rules, see below. |
| `anvils_refuse_books` | `true` | Anvils refuse enchanted books, also with other books. |
| `too_expensive` | `false` | On: anvils refuse work of 40 levels or more, as in the unmodded game. |
| `price_by_result` | `false` | Combining costs by the finished item, not by earlier work. |
| `anvil_block_repair` | `true` | An iron ingot mends a chipped or damaged anvil. |
| `field_repair_kit` | `true` | Off: the kit does nothing. It can still be made. |
| `field_repair_percent` | `50` | What a piece of material restores with the kit, compared with an anvil. |
| `salvage` | `true` | Stonecutters cut gear back into material. |
| `salvage_percent` | `50` | How much of its material an unworn item gives back. |
| `scrap_clears_cost` | `true` | Netherite scrap clears an item's repair cost. |
| `scrap_anvil_cost` | `1` | Levels for that in an anvil, 0 to 39. A grindstone does it for free. |
| `gilded_upgrade` * | `true` | The Gilded Upgrade template and what it does. |
| `curse_cleanser` | `true` | Amethyst in a grindstone lifts curses and becomes an echo shard. |
| `cursed_bargains` | `true` | Curses give something back, the new curses work and the table offers cursed bargains. |
| `cursed_names_red` | `true` | Shows the names of cursed items in red. |
| `curse_purchase` | `true` | The enchanting table sells curses by themselves. Needs `cursed_bargains`. |
| `curse_price_levels` | `10` | Levels a curse costs by itself, 0 to 1000. |
| `cursed_price_percent` | `50` | What a cursed bargain costs, as a share of the normal price. |
| `cursed_loot_percent` | `20` | Chance that the best loot is cursed and a level better. Needs `enchantments_have_places`. |
| `curse_vanishing_progress_percent` | `25` | How much faster enchantments level beside Curse of Vanishing. |
| `curse_weight_slowdown_percent` | `5` | Speed lost for each piece with Weight. |
| `curse_weight_knockback_percent` | `15` | Knockback resistance for each piece with Weight. |
| `curse_hunger_mining_percent` | `25` | Mining speed gained from Hunger. |
| `curse_hunger_exhaustion` | `0.1` | Exhaustion for each use with Hunger; 4 is one food point. |
| `curse_recklessness_percent` | `25` | Extra damage dealt and taken with Recklessness. |
| `curse_vampiric_health` | `4` | Health lost with Vampiric; 2 is one heart. |
| `curse_vampiric_heal_percent` | `25` | Share of melee damage that heals with Vampiric. |
| `enchantments_have_places` * | `true` | Where each enchantment is found. |
| `special_gear_always_drops` | `false` | Creatures always drop special enchanted gear, and tridents. |
| `unidentified_books` | `true` | Librarians sell unidentified books. |
| `structure_shelf_books` | `true` | Enchanted books in the shelves of newly generated structures. |
| `structure_shelf_books_percent` | `1.0` | The chance for each shelf there that can be reached from a side, 0 to 100. |
| `end_city_templates` * | `true` | Pinnacle templates in End city chests, while `pinnacle` is on. |
| `wandering_trader_books` | `true` | Some wandering traders have a treasure enchantment. |
| `master_villager_books` | `true` | Master fletchers and fishermen sell a book for their trade. |
| `sword_enchantments_on_axes` | `true` | |
| `sword_enchantments_on_tridents` | `true` | |
| `sword_enchantments_on_maces` | `true` | |
| `sword_enchantments_on_spears` | `true` | |
| `blunted_maces` | `true` | Sharpness is shown as Blunted on a mace. |
| `mending_with_infinity` | `true` | Both on one bow. |
| `shared_ranged_enchantments` | `true` | Bow enchantments on crossbows and the other way round. |
| `animal_armor_enchantments` * | `true` | Enchantments on horse, wolf and nautilus armour. |
| `swiftness_on_elytra` | `true` | Swiftness on elytra. |
| `swiftness_on_animal_armor` | `true` | Swiftness on animal armour and harnesses. |
| `feather_falling_spares_farmland` | `true` | |
| `loyalty_returns_from_void` | `true` | |
| `loyalty_returns_to_slot` | `true` | |
| `impaling_hurts_wet_targets` | `true` | |
| `swappable_enchantments` | `true` | Enchantments that exclude each other on one item. |
| `disable_enchantments` | `true` | Players can switch enchantments of an item off and on with the swap key, except curses and those in the tag `temper:always_on`. |
| `infinity_needs_no_arrow` | `true` | Infinity shoots plain arrows with none in the inventory. |
| `pinnacle` * | `true` | Pinnacle upgrades. |
| `pinnacle_base_cost` | `30` | Levels for the first upgrade. |
| `pinnacle_cost_step` | `5` | Levels added for each further one. |
| `pinnacle_per_item` | `0` | How many enchantments may be above their maximum at once. 0: no limit. |
| `pinnacle_names_rainbow` | `true` | An item with every pinnacle upgrade it can take has a rainbow name. A cursed item stays red. |
| `pinnacle_excluded` | the six above | Enchantments that aren't needed, and only go up if an upgrade does something new for them. |
| `pinnacle_requires_soul_speed` | `true` | Boots need Soul Speed at its maximum for an upgrade. Off: they can go without it. |
| `pinnacle_density_floor` | `4` | Blocks a smash with Density VI counts as at least. |
| `pinnacle_beheading_percent` | `5` | Chance of a head with Beheading. |
| `fire_protection_lava_seconds` | `5` | How long Fire Protection V keeps lava and fire off you. |
| `fire_protection_lava_cooldown` | `60` | Seconds of rest after that. |
| `frost_walker_crust_seconds` | `4` | How long the crust on lava stays once you are away. |
| `silk_touch_pinnacle` | `true` | Upgrades can raise Silk Touch to II. |
| `auto_smelt_fortune` | `false` | Upgrades can raise Auto-Smelt, which then gives a share of Fortune IV's extra drops. |
| `auto_smelt_fortune_percent` | `50` | That share, 0 to 100. |
| `silk_touch_pinnacle_blocks` | the four above | What Silk Touch II picks up. Tags start with `#`. |
| `enchantment.<name>` | `true` | One switch for each [enchantment that comes with Temper](#enchantments-that-come-with-temper) and each new curse: `replanting`, `auto_smelt`, `frost`, `cleaving`, `reflect`, `spikes`, `brace`, `double_catch`, `long_cast`, `sear`, `cushion`, `swiftness`, `brittle`, `weight`, `hunger`, `recklessness`, `refusal`, `vampiric`. |
| `pinnacle.<name>` | `true` | One switch for each [upgrade that does something new](#upgrades-that-do-something-new): `butcher`, `beheading`, `sweeping_edge`, `knockback`, `fire_aspect`, `looting`, `bane_of_arthropods`, `density`, `breach`, `infinity`, `flame`, `punch`, `multishot`, `quick_charge`, `piercing`, `loyalty`, `riptide`, `channeling`, `efficiency`, `aqua_affinity`, `respiration`, `fire_protection`, `blast_protection`, `projectile_protection`, `thorns`, `feather_falling`, `depth_strider`, `frost_walker`, `soul_speed`, `swift_sneak`, `lure`, `luck_of_the_sea`. |

A repair rule names an item, a material and how many make a full repair. Tags start with `#`:

```json
"repair_overrides": [
  { "item": "minecraft:mace", "material": "minecraft:heavy_core", "units": 1 }
]
```

An entry with a mistake in it is left out. The log and `/temper reload` say which one and why.

Seven settings had other names before 0.5.4: `table_rework`, `bookshelf_placement`, `durability_rework`, `loot_rework`,
`no_anvil_books`, `guaranteed_drops` and `randomized_librarians`. A file that has them keeps its values and gets the new
names by itself, and `/temper settings` still takes the old ones. The [changelog](CHANGELOG.md) has the list.

Each player's own choices are on the "Just for You" page and in `config/temper-client.json`: `always_show_progress`,
`always_show_descriptions`, `maximum_stars`, `show_key_hint`, `progress_bar_width`, `level_up_notice`, `sounds`,
`particles`, `show_prior_work`, `swap_chooser` (`wheel` or `menu`), `disabled_descriptions` (`hide` leaves out the
descriptions of enchantments that are off or at rest), and the look of the settings screen (`settings_look`, `settings_light`,
`settings_accent`). The keys can be changed under Controls.

Temper has its own advancements tab, which leads through what can't be guessed. Advancements for features that are
switched off aren't shown.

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
- A book of something the item already has is always used up for progress at the table. With a grindstone nearby, any other
  book takes an enchantment off the item, and a second item receives one. Cursed bargains are off beside a book or a
  second item.
- Repairs by anvil, grindstone, kit, carried material and your own experience all count in an item's history. After a
  server crash the last few seconds of its counts can be missing.
- After you change a `pinnacle.` switch, take the item off and put it on again for its numbers to follow.
- Before removing Temper, let any crust on lava melt: a crust that is still there becomes air.

## Other mods

- **Tax Free Levels** works alongside. Upgrades cost what the first 30 levels take, wherever you stand.
- **Vanilla+ Features** works alongside. A chestplate keeps its enchantments, progress and upgrades when an elytra is
  joined to it and taken off again, and can level, swap and be upgraded while joined. With Unbreaking V, flying doesn't wear
  it at all. Its graves give everything back as it was, and armour held on by Curse of Binding stays on you.
  - From 1.3.2 on it leaves to Temper what both can do, so Temper's settings decide: lifting curses, clearing the repair
    cost with netherite scrap, and what repairs cost and are made with. Its Grind Enchantments is off beside Temper.
  - From 1.3.3 on it also leaves the anvil's price limit and Feather Falling on farmland to Temper 0.4.0, and Temper's
    Swiftness replaces its Swift Flight. Items with Swift Flight get Swiftness at the same level when an animal wears them,
    you carry them or you open the container they are in. With Swiftness switched off, or off for animal armour, they stay
    as they are.
  - Older versions still do these things themselves, whatever Temper's settings say. Use 1.3.3 beside Temper 0.4.0.
- **Mod Menu** is optional and opens the settings screen.
- Temper doesn't run beside Penchant or Menderman, because they change the same things. Fabric warns about Simple Smithing
  Overhaul for the same reason.

## Testing

Tested on Minecraft 26.4. The first two lines were run on 0.5.4, the rest on 0.4.0; each
[release](https://github.com/THENATHE/temper/releases) says what was run for it:

- 148 unit tests and 324 tests on a running server on 0.5.4.
- 288 tests on a running server on 0.4.0, run alone and together with Vanilla+ Features 1.3.3, Tax Free Levels 1.5.5 (its build for
  26.1) and Cloth Config. Earlier in this version's development an almost complete set also ran in vanilla's Mending mode
  and beside Vanilla+ Features 1.3.2.
- Vanilla+ Features 1.3.3's own 44 server tests beside this version, with the shared settings on and off.
- One client on OpenGL beside Vanilla+ Features 1.3.3, 69 checks: the table and a cursed bargain, tooltips with their names
  and descriptions, a broken item, a pinnacle upgrade, lifting a curse, clearing a repair cost, the anvil's price, moving
  enchantments, salvage, a field repair kit, swapping, feeding books, an item's history, the Gilded Upgrade, the
  advancements, and the settings screen in both looks, in a small window, on the title screen and as a guest on a server.
- A world from 0.3.0 opened on this version: its items, chests, creatures' gear and settings were as they had been.

Not tested: several players on one server, a separate client on a dedicated server, a Vulkan client, shader packs (the
Respiration upgrade's clear sight in particular), sounds, long play, balance, structures from other mods, and other mods
that change anvils, loot or enchantments. Built and tested by placing things, but not yet found in a generated world: the
Gilded Upgrade in a bastion, books in structures' shelves, cursed gear in chests, and a template in an ancient city or an End
city.

## Known faults

- Combining a fresh item with an upgraded one in an anvil starts the upgrade price again at the first cost.
- For players who aren't operators, a spawner picked up with Silk Touch II keeps only its kind of creature when it is placed
  in another world, or after a later Minecraft version changes how spawners are saved. Custom settings are lost, and a
  spawner of something without an ordinary spawn egg (a wither, or anything that isn't a mob) places empty.
- Swapping has no cooldown, and each swap plays a sound to players nearby.
- Anvil prices stop at 32,767 levels.
- Sear has one level, so a pinnacle upgrade can never pick it. Auto-Smelt can only be picked with `auto_smelt_fortune` on.
- Echo shards are cheap: a curse bought for 10 levels, or taken in a bargain, comes off again for one amethyst shard, which
  becomes an echo shard.
- With `pinnacle_per_item` above 0, a rainbow item can still say it is ready for an upgrade, because another one would move
  a level. Without a limit, switching off the last enchantment that hasn't been raised makes the name rainbow.
- On a chestplate joined with an elytra, the swap wheel lists only the chestplate's enchantments.
- Refusal and Curse of Binding cost little on an item with Unbreaking V, which never needs repair.
- With Multishot II on a bow, five arrows fly for one. With Reflect III, two blocking players can pass an arrow back and
  forth.
- Drops that fly back with a Loyalty IV trident can burn in lava on the way.
- An arrow can be credited to the wrong one of two bows that were swapped while it was in the air.
- A Swift Flight book in a chiseled bookshelf doesn't unlock Swiftness until someone takes it out.
- With `material_repair` off and `price_by_result` on, a material repair is priced by its result too.

## Credits

Temper is written from scratch. The ideas behind these parts come from other mods:

- **Penchant** by ThePotatoArchivist: levelling through use, choosing at the table and its bookshelf rules, moving
  enchantments onto books, anvils that refuse books, enchantments found by rarity, unidentified books from librarians,
  special gear that always drops, the durability rework.
- **Simple Smithing Overhaul** by pajic: pinnacle upgrades, broken items, netherite repaired with diamonds.
- **Swift Flight** by Jodek: a speed enchantment for the happy ghast's harness, which Swiftness widens to animal armour and
  elytra.
- **Tax Free Levels** by Fourmisain: Temper calls it to charge levels when it is installed.

No code, files, text or art from any of them is in Temper, and its names and numbers are its own.

Lifting curses comes from the author's own [Amethyst Curse Cleanser](https://github.com/THENATHE/amethyst-curse-cleanser) (MIT),
and clearing the repair cost with netherite scrap from the author's own Vanilla+ Features (MIT), both fitted to Temper.

The House look of the settings screen follows the menu styling of VoxelSprout UI, the library inside Buildprint and Sorted,
with written permission from its author, L4stIdi0t: its colours, measurements and the way its panels and controls are drawn
are closely modelled on that library. No files or assets from those mods are included.

## Licence

MIT, see [LICENSE](LICENSE).
