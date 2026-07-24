# ZPvPToggle

A lightweight Minecraft plugin that allows players to toggle their PvP status on and off. Players can only engage in PvP when both parties have PvP enabled.

![ZPvPToggle](https://img.shields.io/badge/Minecraft-PvP%20Toggle-red)
![API Version](https://img.shields.io/badge/API-26.2-blue)
![Folia Support](https://img.shields.io/badge/Folia-Supported-green)

> **This build:** `1.9.1-crafted` — a patched fork targeting **Minecraft 26.2 / Java 25**. The
> Kotlin runtime is now bundled into the jar, so **MCKotlin is no longer required**. See
> [Pet protection behaviour](#pet-protection-behaviour) for an important behaviour change.

## Features

- **Toggle PvP**: Players can enable or disable their PvP status
- **Visual Indicators**: Customizable particle rings show which players have PvP enabled
- **Cooldowns:** Configurable cooldown for toggling PvP after a player enters PvP combat.
- **Custom Indicators:** Players can choose their own indicators. Access to indicators is permission-based.
- **Admin Controls**: Staff can toggle PvP for other players
- **Fully Customizable**: All messages and particle effects can be configured
- **Folia Support**: Works with Folia server software
- **Permissions-Based**: Granular permission system for different commands
<!-- - **MariaDB and SQLite supported.** -->

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/pvp` | Toggle your PvP status | zpvptoggle.user |
| `/pvp toggle` | Toggle your PvP status | zpvptoggle.user |
| `/pvp on` | Enable your PvP status | zpvptoggle.user |
| `/pvp off` | Disable your PvP status | zpvptoggle.user |
| `/pvp hide` | Hide PvP particle indicators | zpvptoggle.user |
| `/pvp show` | Show PvP particle indicators | zpvptoggle.user |
| `/pvp indicator <indicator>` | Change your PvP indicator | zpvptoggle.indicator.<indicator> |
| `/pvp help` | Display the help message | zpvptoggle.user |
| `/pvp reload` | Reload plugin configuration | zpvptoggle.admin |
| `/pvp <player>` | Toggle PvP for another player | zpvptoggle.admin |
| `/pvp bypass <player>` | Toggle PvP Bypass status for you or another player | zpvptoggle.admin |

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `zpvptoggle.user` | Allows players to toggle their own PvP status | true |
| `zpvptoggle.indicator.<indicator>` | Give access to specific indicators. | multiple |
| `zpvptoggle.admin` | Allows staff to toggle PvP status for other players | op |

## Configuration

### config.yml
```yaml
# Whether to disable PvP when a player dies
disable-pvp-on-death: true
# Whether to show a warning message when a player first toggles PvP
warning-message-enabled: true
# Whether to apply pvp-toggle protections to pets of players too
protect-pets: true
# Duration of the cooldown for players toggling pvp or since their last pvp interaction
pvp-cooldown: 10.0

particle-indicator:
  # Interval in ticks to show the ring of particles. 20 ticks = 1 second.
  interval-ticks: 60
  # Maximum distance (in blocks) at which players can see PvP indicators.
  max-view-distance: 32
  # The default indicator to use (must match one of the keys in the indicators section)
  default-indicator: default
  # Define multiple particle ring indicators
  indicators:
    # Default ring - red circle around feet
    default: 
      type: DUST
      points: 32
      random-particle-positions: false
      radius: 0.8
      y-offset: 0.1
      interval: 5
      random-offset-vertical: 0.0
      random-offset-horizontal: 0.0
      speed: 0.01
      color: RED
      dust-size: 1.0
```

## Pet protection behaviour

When `protect-pets` is enabled, a tamed pet inherits its owner's PvP flag:

- Pets are protected (or not) **based purely on their owner's PvP setting**, regardless of how far
  away the owner is or whether the owner is online. The previous 32-block "owner must be nearby"
  rule has been **removed**.
- A pet whose owner has PvP **off** cannot be harmed by other players, but **can still be damaged by
  mobs and the environment** (e.g. a zombie can still hurt your wolf).
- **Tamed-but-ownerless mobs** — camels (which vanilla always spawns tamed with no owner),
  skeleton-trap horses, and similar — are treated as **ordinary mobs**: fully damageable, with the
  plugin never interfering.

Only genuinely player-sourced damage is ever gated by PvP status.

## Compatibility

- Paper 26.2
- Folia-compatible
- Java 25 (server runtime)

## Dependencies

- None. The Kotlin runtime is bundled into the plugin jar (MCKotlin is no longer required).

## Installation

1. Download the latest version of ZPvPToggle from [Modrinth](https://modrinth.com/plugin/zpvptoggle/versions).
2. Place the downloaded `.jar` file into your server's `plugins/` folder.
3. Restart your server.
4. Configure the plugin to your liking by editing the `.yml` files in the `plugins/ZPvPtoggle/` folder.

