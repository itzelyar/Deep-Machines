# Deep Machines

A Minecraft mod for **Forge 26.2** (Java 25): machines that work for you, and a submarine and diving gear for the deep ocean.
Works in single player and on servers (everybody needs the mod).

## How to start
1. Craft a **Machine Frame** (iron, copper, redstone). It is in every machine.
2. Craft a **Generator** and put coal in it.
3. Connect machines with **Power Cable**, or put them right next to the generator.
4. All recipes are in the recipe book when you have a Machine Frame.

## Machines
| Machine | What it does |
|---|---|
| Generator | Burns coal (or anything that burns) and makes power |
| Drill | Digs a 5x5 hole down to the bedrock and keeps the ores. Put a chest or a conveyor belt next to it. The button in its menu makes it keep everything |
| Conveyor Belt | Carries items (and you) into chests and machines. It can climb up one block |
| Crusher | Two dusts from every ore, so twice as many ingots. Things it can't crush just go through |
| Workshop | Builds the big things below out of your items and a lot of power |
| Pump | Put it under water: it makes a dry place around it to build a base. Without power the water comes back! |
| Submarine Charger | Fills the battery of submarines close to it |

## From the workshop
| Thing | What it does |
|---|---|
| Submarine | Right-click on water. W = drive where you look, Space = up, E = chest (inside), Shift = get out. Coal in your hand + right-click = more battery, iron = repair. Sneak + right-click with an empty hand = take it with you |
| Submarine Drill Arm | Right-click your submarine with it. Inside: right-click = on/off |
| Torpedo Launcher | Right-click your submarine with it. Inside: left-click = shoot. Torpedoes go into the submarine's chest |
| Submarine Armor Plates | Twice the health and more armor |
| Diving Helmet | You see in the dark water |
| Air Tank | 10 minutes of air, fills up again above water |
| Diving Leggings | You dig fast under water |
| Flippers | You swim almost twice as fast |
| Harpoon Gun | Pulls enemies to you. Sneak and shoot at a block: it pulls you there |
| Farm Robot | Harvests and plants again, and brings everything to the nearest chest. Right-click it: this place is its home. Sneak + right-click: take it back |
| Speed Upgrade | For drills, crushers and pumps, up to 4 in each |

**Titanium** for the best things is only under the ocean.

## Settings
`config/deepmachines-common.toml`: power, speed of the machines, size of drill holes and pumps, damage.

## Build it
Every push builds the jar with GitHub Actions: *Actions* tab, newest run, download `deepmachines-jar`.
