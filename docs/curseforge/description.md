# Everyone's Loot

![Everyone's Loot](TITLE_IMAGE_URL)

Per-player loot containers, extra loot for structure chests and a loot table check, for Minecraft 1.21.1 on Fabric and NeoForge.

The first player on a server should not be the only one who ever finds anything. With Everyone's Loot, every player who opens a loot chest gets their own loot from it.

## What it does

**Every player gets their own loot.** A chest, barrel, shulker box, minecart with chest, decorated pot, suspicious sand or gravel, or elytra item frame that has a loot table gets a separate inventory per player, rolled from that loot table. Teams can share inventories.

**Loot comes back.** After three days a player's loot of a container is rolled again, three times by default, and then the container decays for that player only. Intervals, counts and exceptions are configurable, and containers can also refresh or decay for everyone.

**Structure chests get a few extra stacks.** Rules in data packs select loot tables, mostly chests of vanilla and modded structures. When such a table is rolled, a few stacks from other loot tables are added. The original loot is never removed, and any data pack can add its own pools and rules.

**Banned items stay out of loot.** Ban items or item tags in the config. If you use Item Obliterator, the items it disables are removed as well. Stacks that another mod adds after a loot table has rolled are only filtered in the mod's own containers.

**A loot table check.** `/everyonesloot verify` reads the loot tables, structure templates and worldgen files of your whole pack and writes a report to `logs/everyonesloot/`, grouped by the mod responsible: tables that did not load, references to tables that do not exist, entries for banned items, tables that can never produce anything. `/everyonesloot check` and `/everyonesloot locate` help you find the container in question.

## The containers

Every container has two looks: sealed (dark timber, brass and a teal gem) until you have looted it, and spent (grey timber, dark iron and an empty socket) afterwards. What you see is your own state; another player still sees it sealed until they have looted it themselves. All textures are original pixel art.

## Requirements

- Minecraft 1.21.1, Java 21
- Fabric: Fabric Loader 0.17.0+, Fabric API, Cloth Config API
- NeoForge: 21.1.195+
- Optional: Mod Menu, Jade, Item Obliterator
- Install it on the server and on every client

## Coming from Lootr?

Make a backup and swap the jar. Containers, every player's inventory, data packs and your config are converted automatically on the first start. The command `/lootr` is now `/everyonesloot`. A world that has been opened with Everyone's Loot cannot go back.

## Commands and config

All commands start with `/everyonesloot` and need operator permission. The config is `config/everyonesloot.json` on Fabric (also in Mod Menu) and `config/everyonesloot-common.toml` / `everyonesloot-client.toml` on NeoForge. The full list is in the [README](https://github.com/navrelis/EveryonesLoot#readme).

## Known limits

- Loot viewers do not show the extra stacks, because they read loot tables statically.
- Item bans do not look inside bundles or shulker box items.

## Source, issues, licence

[Source code](https://github.com/navrelis/EveryonesLoot) and [issue tracker](https://github.com/navrelis/EveryonesLoot/issues). MIT licence. Based on [Lootr](https://github.com/LootrMinecraft/Lootr) by Noobanidus.
