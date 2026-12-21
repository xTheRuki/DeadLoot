<div align="center">

# ☠️ DeadLoot

**A modern, lightweight, and dependency-free death loot chest plugin for Paper 1.21+.**

When a player dies, their items are safely stored inside a loot chest with a live floating hologram, optional owner protection timer, ambient particles, sound effects, and automatic cleanup.

[![Java](https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Paper](https://img.shields.io/badge/Paper-1.21.4+-blue?style=for-the-badge)](https://papermc.io/)
[![Build](https://github.com/xTheRuki/DeadLoot/actions/workflows/build.yml/badge.svg)](https://github.com/xTheRuki/DeadLoot/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)](LICENSE)

</div>

---

## ✨ Features

- **📦 Automatic Death Loot Chests** — Stores dropped items in a safely placed chest at the player's death location (supports **double chests** when dropping more than 27 items).
- **👻 Native TextDisplay Holograms** — Live floating holograms above every chest showing owner, item count, lock status, and expiration countdown. **Zero external dependencies.**
- **🔒 Owner Protection Timer** — Optionally lock chests for the owner for a configurable duration before anyone else can loot them.
- **🛡️ Grief Protection** — Blocks explosions, pistons, hoppers, and unauthorized breaking while active.
- **🧹 Auto-Cleanup & Expiration** — Automatically removes chests when emptied or expired (with configurable item drop or delete behavior).
- **✨ Sound & Particle Effects** — Customizable spawn/open/remove sounds and ambient particles around active chests.
- **🎨 MiniMessage Formatting** — Rich gradients and colors across all messages and hologram lines via `messages.yml`.
- **💾 Persistent Storage** — Active loot chests survive server restarts via automatic `data.yml` persistence.
- **⚙️ Full Admin Control** — Built-in `/deadloot` command with tab completion to reload, list, teleport to, and remove active chests.

---

## 📋 Requirements

- **Server:** Paper, Purpur, or Pufferfish **1.21+**
- **Java:** **21** or newer

---

## 🚀 Installation

1. Download the latest `DeadLoot-*.jar` from the **GitHub Actions** artifacts (or build it yourself below).
2. Place the `.jar` file into your server's `plugins/` folder.
3. Restart your server.
4. Customize `plugins/DeadLoot/config.yml` and `plugins/DeadLoot/messages.yml` to your liking, then run `/deadloot reload`.

---

## ⌨️ Commands

Aliases: `/dl`, `/loot`

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/deadloot reload` | Reloads `config.yml` and `messages.yml` | `deadloot.reload` |
| `/deadloot list` | Lists all active loot chests with coordinates | `deadloot.list` |
| `/deadloot tp <id>` | Teleports to a specific loot chest | `deadloot.tp` |
| `/deadloot remove <id>` | Removes a specific loot chest (drops items) | `deadloot.remove` |

---

## 🔑 Permissions

| Permission | Description | Default |
| :--- | :--- | :--- |
| `deadloot.use` | Allows creating a loot chest upon death | `true` |
| `deadloot.admin` | Grants all admin permissions & bypasses | `op` |
| `deadloot.bypass` | Open or break protected loot chests | `op` |
| `deadloot.reload` | Use `/deadloot reload` | `op` |
| `deadloot.list` | Use `/deadloot list` | `op` |
| `deadloot.tp` | Use `/deadloot tp <id>` | `op` |
| `deadloot.remove` | Use `/deadloot remove <id>` | `op` |

---

## ⚙️ Configuration Overview

```yaml
chest:
  allow-double-chest: true
  remove-when-empty: true
  expire-seconds: 600
  drop-items-on-expire: true
  protect-from-grief: true
  disabled-worlds: []

protection:
  owner-only-seconds: 60
  owner-can-break: true

hologram:
  enabled: true
  y-offset: 1.45
  lines:
    - "<gradient:#ff6b6b:#feca57><bold>☠ {owner}'s Loot</bold></gradient>"
    - "<gray>Items: <white>{items}</white> <dark_gray>|</dark_gray> {status}"
    - "<gray>Expires in: <aqua>{expire}</aqua>"
```

See [`src/main/resources/config.yml`](src/main/resources/config.yml) and [`src/main/resources/messages.yml`](src/main/resources/messages.yml) for all options and placeholders.

---

## 🛠️ Building from Source

```bash
git clone https://github.com/xTheRuki/DeadLoot.git
cd DeadLoot
gradle build
```

The compiled JAR will be output to `build/libs/DeadLoot-1.0.0.jar`.

---

## 📂 Project Structure

```text
src/main/java/com/theruki/deadloot/
├── DeadLootPlugin.java          # Main plugin lifecycle
├── command/
│   └── DeadLootCommand.java     # /deadloot command & tab completer
├── config/
│   └── ConfigManager.java       # Typed config & MiniMessage loader
├── listener/
│   ├── ChestListener.java       # Protection, opening, auto-cleanup
│   └── DeathListener.java       # PlayerDeathEvent handler
├── manager/
│   ├── HologramManager.java     # Native TextDisplay holograms
│   └── LootChestManager.java    # Creation, expiration, persistence
├── model/
│   └── LootChest.java           # Loot chest domain model
└── util/
    └── LocationUtil.java        # Safe placement & duration helpers
```

---

## 📄 License

Distributed under the **MIT License**. See [LICENSE](LICENSE) for more information.
