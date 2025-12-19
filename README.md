# AntiXrayMining

**Author:** nxxyasi  
**Version:** 1.0.0  
**Minecraft:** 1.21.10 (Paper)

## Description

AntiXrayMining is an alternative anti-cheat solution for X-Ray protection. The plugin disguises ores as regular stone until a player gets within a certain distance.

### How It Works

1. All ores in loaded chunks appear as stone (or deepslate/netherrack) to players
2. When a player approaches within 4 blocks — the ore is revealed
3. When moving away from the ore — it becomes hidden again

### Advantages

- **Cheaters can't see ores from afar** — even with X-Ray, only stone is visible
- **Fair gameplay** — legitimate players see ores normally when mining
- **Low overhead** — uses client-side packets, doesn't modify actual blocks
- **Folia-compatible** — supports multi-threaded servers

## Installation

1. Download `anti-xray-mining-1.0.0.jar`
2. Place it in your Paper server's `plugins/` folder
3. Restart the server
4. Configure `config.yml` as needed

## Configuration

```yaml
# Distance in blocks at which ores become visible
reveal-distance: 4

# Check interval (in ticks, 20 = 1 second)
check-interval: 5

# Disguise block (STONE, DEEPSLATE, NETHERRACK, END_STONE)
disguise-block: STONE

# Which ores to hide
hidden-ores:
  DIAMOND_ORE: true
  DEEPSLATE_DIAMOND_ORE: true
  # ... and others

# Worlds where the plugin is active (empty = all worlds)
enabled-worlds: []

# Debug mode
debug: false
```

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/antixray reload` | Reload configuration | `antixraymining.admin` |
| `/antixray status` | Show plugin status | `antixraymining.admin` |

## Permissions

- `antixraymining.admin` — access to admin commands (default: op)

## Requirements

- Paper 1.21.10+
- Java 21+

## Building

```bash
mvn clean package
```

The compiled JAR will be in `target/anti-xray-mining-1.0.0.jar`

## License

MIT License © nxxyasi
