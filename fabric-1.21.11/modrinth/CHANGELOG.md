# Changelog

## 0.3.5-lite

First release of warMod lite, the simplified edition of [warMod](https://modrinth.com/mod/warmod), for **Fabric 1.21.11** and **NeoForge 1.21.1**. Based on warMod 0.3.5.

### Compared with warMod 0.3.5 (NeoForge)
- Removed: paid territory protection, classes and skill trees, and the Epic Fight, Iron's Spellbooks, Sable, Cosmetic Armor and Streams integrations.
- Added: optional ender pearl and elytra limits while combat-tagged (`combatTagLimitsMobility`, on by default).

### Added (Fabric, compared with warMod 0.1.0 for Fabric)
- **Roles and permissions** for nation and company members.
- **Nation menus** (`/nation menu`) for territory, regions, colonies, guarantees, members, customisation and wars, with optional FancyMenu screens.
- **Wars of independence** for colonies and **separate fronts** when several nations attack the same defender (`/war battle front`).
- **War grace** for new nations (7 days, `nationWarGraceDays`).
- **War menus**, battle and event screens, and a title when you cross a border.
- **Mercenary companies** with a nexus entity, **contracts** and **in-game mail**.
- **Parties** with no friendly fire, a party-only locator bar and Simple Voice Chat groups.
- **Combat tag** for all PvP (20 s, logging out while tagged kills you), with optional ender pearl and elytra limits (`combatTagLimitsMobility`, on by default).
- **Calendar** with real month lengths, `/fecha`, daily announcements and the Dynmap season widget (moved here from SkipNight).
- **Signed books** and the **Camerapture** copy fix (moved here from SkipNight; `enableBookSignatures`, `cameraptureFixes`). The Camerapture fix is Fabric-only: the NeoForge 1.21.1 version of Camerapture doesn't track copies.
- Players at war can't hide on Dynmap.
- `/warmod reload` to reload the config.

### Changed
- A nation needs a **capital** to declare or receive a war.
- The war-only combat tag is replaced by the general combat tag above.

### Not included (NeoForge edition only)
- Paid territory protection, classes and skill trees, and integrations with NeoForge-only mods (Epic Fight, Iron's Spellbooks, Sable).

### Upgrading
- **From warMod (NeoForge) to warMod lite (NeoForge):** nations, wars, companies, mail and parties keep working; protection deposits, classes and skill trees are simply ignored.
- `data/warmod/state.json` from warMod 0.1.0 is loaded and saved without losing any data.
- The SkipNight 1.0 calendar (`data/skipnight/calendar.json`) and its settings (`config/skipnight.json`) are copied over on first start. Requires SkipNight 1.1 or newer if you keep SkipNight installed.
