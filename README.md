# SkyEMI

Hypixel SkyBlock recipes in [EMI](https://modrinth.com/mod/pf-emi) (Fabric, Minecraft 26.2).

SkyEMI loads the community [NEU repo](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) once per game session and shows every SkyBlock item and how to get it in EMI.

## Features
- SkyBlock crafting, Forge, NPC shops, trades, Kat upgrades, mob drops, essence upgrades, reforges and more as EMI recipe categories.
- Items compared by SkyBlock ID; collapsible item families in the sidebar.
- "Have" counts from everything you own: inventory, sacks, ender chest and backpacks, wardrobe, equipment, pets, hunting box and forge, remembered per SkyBlock profile from the menus you open.
- `#` tag search for SkyBlock tags, and a calculator in the search bar.
- Recipe-tree defaults tuned for SkyBlock.
- Supplies item stacks and counts to [Shardsmith](https://github.com/Rippanda12/shardsmith), [SkyGarden](https://github.com/Rippanda12/skygarden) and [SkyStorage](https://github.com/Rippanda12/skystorage).

## Install
Requires Fabric Loader, [Fabric API](https://modrinth.com/mod/fabric-api) and [PF-EMI](https://modrinth.com/mod/pf-emi) (`pf-emi 2.0.0+26.2`). Download the jar from [Releases](../../releases).

## Build
```bash
./gradlew build
```
JDK 25. Output: `build/libs/skyemi-<version>.jar`.
