[简体中文](readme.md) | English
# Observer 2.1.2

Observer is a client-side Fabric mod for Minecraft Java Edition 26.3. It uses commands to search for blocks, entities, biomes, and structure candidates currently loaded on the client, continuously updating results, rendering highlights, and providing camera navigation.

## 2.1.2 Update

Optimizes lava lake, amethyst geode, and dungeon detection to reduce repeated scans; improves scan scheduling, structure instance tracking, and highlight ordering. Fixes result counts during chunk unloads, duplicate notifications, and background task recovery.

## Installation

1. Prepare Minecraft Java Edition **26.3**, Java **25**, Fabric Loader **0.19.5**, and Fabric API **0.161.0+26.3**.
2. Download `observer-2.1.2.jar` from the corresponding Release linked at the bottom, place it into your game instance's `mods` folder, and install Fabric API as well.
3. Ensure there is only one copy of Observer in the `mods` folder, then launch the game and enter a world.

You do not need to put the source code folder into the game. The mod only reads data actually received by the client and does not access the world seed, server-side structure starting points, or unloaded chunks; it cannot replace a world-wide structure locator. Structure detection may treat player-built structures as candidates.

## Usage

Press the chat key in-game to open the input box and try the following commands:

```mcfunction
/obs block diamond_ore
/obs structure mineshaft
/obs feature amethyst_geode
/obs entity creeper
/obs biome cherry_grove
/obs list
```

Each query runs continuously until cleared; running the exact same command again will not create a duplicate query. If no results appear, you can walk around to load more chunks, though only currently loaded areas can be searched.

`/obs list` displays active queries and their scan progress. Click a query name to view its current results. The chat list displays 8 targets per page; clicking a target line immediately rotates your camera toward the target and displays navigation info without auto-walking or teleporting. Entity navigation tracks moving entities.

```mcfunction
/obs page 1 2
/obs clear structure mineshaft
/obs clear
```

The first command views page 2 of query ID 1; the second clears the specified query; the last clears all queries, active navigation, and highlights added by Observer.

## Commands & Tab Completion

| Command | Description |
|---|---|
| `/obs structure <name>` | Structure candidates, e.g., `village`, `mineshaft`, `shipwreck` |
| `/obs feature <name>` | Features: `amethyst_geode`, `dungeon`, `lava_lake`, `fossil` |
| `/obs block <name>` | Exact block type, including all block states of that type |
| `/obs entity <name>` | Living entity types currently received by the client |
| `/obs biome <name>` | Biome sampling; one matching chunk corresponds to one result |
| `/obs list` | View active queries and scan status |
| `/obs clear <category> <name>` | Clear the specified query |
| `/obs clear` | Clear all queries |
| `/obs page <page>` | View the specified page of the most recently created query |
| `/obs page <query_id> <page>` | View the specified page of the specified query |

Press `Tab` after typing a name to autocomplete words.

Structures support both specific variants and unified queries such as `village`, `ocean_ruin`, `mineshaft`, `ruined_portal`, and `shipwreck`. Use `Tab` to view other available names.

## Result Semantics

- Results are sorted by 3D distance from the player to the navigation point. The total match count differs from the retained result count: by default, up to the 4,096 closest results are kept, and up to 512 boxes are rendered.
- Blocks match exact types (`diamond_ore` does not include `deepslate_diamond_ore`). Structures and features are heuristic candidates; their bounding boxes and counts do not equal server-side generation records.
- The biome count represents the number of matching chunks, not the number of contiguous biome regions. Underground biomes can also be searched.
- Chat updates are automatically reported only when entries are added, removed, or replaced; player movement or entity wandering will not spam chat merely due to distance changes.
- Blocks use cyan boxes, and structures/features use red boxes (thicker and brighter when closer, fainter when farther); entities use the vanilla glowing outline.
- Switching dimensions preserves query intent and rebuilds results; disconnecting from a world clears all queries. Clearing Observer does not remove vanilla glowing effects applied to entities by the server.
- In-game messages support Simplified Chinese and English, following the game language; command names and registry IDs are not translated.

## Configuration

Generated at `config/observer.json` in your game instance after the first launch. Restart the game after making changes. Default values:

```json
{
  "scanBudgetMillis": 2.0,
  "maxSectionsPerTick": 128,
  "maxResults": 4096,
  "maxRenderBoxes": 512,
  "maxQueries": 16,
  "refreshMillis": 500
}
```

## Building from Source

Install JDK 25, set `JAVA_HOME`, and navigate to the repository root:

```powershell
.\gradlew.bat assemble
```

On Linux/macOS, run `sh ./gradlew assemble`. The first build requires an internet connection to download Gradle, Fabric, and Minecraft compilation dependencies; this repository does not bundle offline dependencies. The output JAR will be located at `build/libs/observer-2.1.2.jar`.

## Downloads & Compatible Versions

[Minecraft 26.3：Observer v2.1.2](https://github.com/mm-wly/Observer-a-Minecraft-Client-Mod/releases/tag/v2.1.2)

Please download the JAR file from the corresponding Release.

## Future Plans

Adding a feature to invert the climate noise field from known biome and terrain data to predict and navigate toward unexplored biomes, which is currently in the technical exploration phase. While a U-Net architecture achieved great success on this task, I hope to find a high-performance non-learning approach to make cross-version migration easier and lower the barrier to using the mod.
