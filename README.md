# Everyone's Loot

Everyone's Loot is a mod for Minecraft 1.21.1 on Fabric and NeoForge. Every player gets their own loot from a loot
chest, so nobody misses out because someone else was there first.

## What it does

- **Per-player loot.** Chests, trapped chests, barrels, shulker boxes, minecarts with chests, decorated pots,
  suspicious sand and gravel and the elytra item frame get a separate inventory for each player, rolled from the
  container's loot table. Teams can share one.
- **Personal cycle.** A player's loot of a container is rolled again after an interval (72 hours, 3 times by default),
  then the container decays for that player only. Containers can also refresh or decay for everyone.
- **Extra loot in structures.** Data pack rules add a few stacks from other loot tables to structure chests. The
  original loot is never removed, and you can add your own pools and rules in
  `data/<namespace>/everyonesloot/integrated_loot/{pool,rule}/`.
- **Item bans.** Items and item tags from the config, and the items Item Obliterator disables, are kept out of loot.
- **Loot table check.** `/everyonesloot verify` checks the loot tables of the whole pack and writes a report to
  `logs/everyonesloot/`.

## Requirements

| Loader | Needed |
|---|---|
| Fabric | Fabric Loader 0.17.0+, Fabric API 0.100.3+, Cloth Config 15.0.127+ |
| NeoForge | NeoForge 21.1.195+ |

Minecraft 1.21.1 and Java 21. Mod Menu, Jade and Item Obliterator are optional.

## Install

Put `everyonesloot-<loader>-1.21.1-<version>.jar` into `mods/`, on the server and on every client. The default
settings work as they are.

## Coming from Lootr or Lootr Remastered

Both used the mod id `lootr`. Make a backup, remove the old jar, put Everyone's Loot in its place and start the game.
The conversion is automatic:

- Blocks, entities, items, stats and advancements with `lootr:` ids are read as `everyonesloot:`.
- The world's saved data in `data/lootr` (containers and every player's inventory) is moved to `data/everyonesloot`.
- Data packs that use `lootr:` ids or files below `data/lootr` keep working.
- The config is copied from `config/lootr.json` or `config/lootr-*.toml` to the matching `everyonesloot` file.
- The command `/lootr` is now `/everyonesloot`.

A world that has been opened with Everyone's Loot cannot go back to the old mod.

## Commands

All commands need permission level 2.

| Command | What it does |
|---|---|
| `/everyonesloot <chest\|trapped_chest\|barrel\|shulker_box\|pot\|sand\|gravel> [<loot_table>]` | Places a loot container. |
| `/everyonesloot cart [<loot_table>]`, `item_frame [<loot_table>]` | Summons a loot minecart or item frame. |
| `/everyonesloot check [<pos>]` | Describes the container you look at or the one at `pos`. |
| `/everyonesloot locate table <loot_table> [<radius>]`, `locate structure <structure> [<radius>]` | Finds containers by loot table or in a structure. |
| `/everyonesloot verify`, `verify rolls <count>`, `verify structures` | Runs the loot table check, with sample rolls, or lists structures with problem containers. |
| `/everyonesloot integrated <loot_table>`, `integrated stats` | Explains the extra loot of a table, or shows counters. |
| `/everyonesloot cycle info [<player>]`, `cycle reset <player>`, `cycle expire <player>` | Shows or changes a player's personal cycle in a container. |
| `/everyonesloot id`, `openers <x> <y> <z>` | Shows the container's UUID or who has opened it. |
| `/everyonesloot open_as <player>`, `open_as_uuid <uuid>` | Opens a player's inventory in the container you stand on. |
| `/everyonesloot clear <player>`, `cclear <entities>` | Deletes stored inventories of players. |
| `/everyonesloot refresh`, `decay` | Sets the container you stand on to refresh or decay. |
| `/everyonesloot cull` | Deletes saved data of containers nobody has opened. |
| `/everyonesloot custom-chest <pos>`, `custom-area <from> <to>`, `custom-map <dimension>` | Turns containers with hand-placed items into per-player containers. |
| `/everyonesloot force_chunk`, `force_radius <radius>`, `force_all` | Queues loaded block entities for conversion. |

## Configuration

Fabric: `config/everyonesloot.json`, also editable through Mod Menu. NeoForge: `config/everyonesloot-common.toml` and
`config/everyonesloot-client.toml`, also editable in the mods screen.

The main sections are `conversion`, `breaking`, `lists`, `decay`, `refresh`, `personal_cycle`, `team`, `item_bans`,
`integrated_loot` and the client options. Each option is described in the config screen.

## Known limits

- Loot viewers read loot tables statically and do not show the extra stacks.
- The ban filter covers what a loot table itself rolls. Stacks another mod adds after the roll are not filtered,
  except in this mod's own containers. The contents of bundles and shulker box items are not checked.
- On a dedicated Fabric server, changes to the config file need a restart.

## Building

```
./build-all.ps1
```

builds both loaders. The game tests run with `gradlew runGametest` in `fabric/` and `gradlew runGameTestServer` in `neoforge/`.

## Licence

MIT, see [LICENSE](LICENSE) and [LICENSE_ASSETS.txt](LICENSE_ASSETS.txt). Credits: [CREDITS.md](CREDITS.md).
