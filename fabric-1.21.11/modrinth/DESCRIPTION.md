# warMod lite

**Player-run nations drawn on your Dynmap: territory, factions, colonies and scheduled wars with banner captures — plus mercenary companies, parties, a combat tag and a real in-game calendar.**

warMod lite is a **simplified edition of [warMod](https://modrinth.com/mod/warmod)**, available for **Fabric 1.21.11** and **NeoForge 1.21.1**. It keeps warMod's full political and war system and leaves out its heaviest parts:

| | [warMod](https://modrinth.com/mod/warmod) | warMod lite |
|---|---|---|
| Nations, factions, colonies, wars | ✔ | ✔ |
| Mercenary companies, contracts, mail | ✔ | ✔ |
| Parties, combat tag, calendar | ✔ | ✔ |
| Paid territory protection | ✔ | ✘ |
| Classes and skill trees | ✔ | ✘ |
| Epic Fight, Iron's Spellbooks and Sable integrations | ✔ | ✘ |
| Loaders | NeoForge 1.21.1 | Fabric 1.21.11, NeoForge 1.21.1 |

Pick warMod lite if you want the nations-and-war gameplay without an RPG layer on top, or if you play on Fabric. New features land in warMod first and are brought over to lite.

## Nations

- **Nations live on Dynmap.** Every nation is a Dynmap area marker, so the map is the political map. Borders, colours and banners show up on the web map, with switchable *Normal / Regions / Factions* views.
- **Territory by chunks and regions.** Claim chunks from an in-chat map, split the nation into named regions and pick a **capital**. Losing your capital in a war weakens your people until it is liberated.
- **Leaders, members and roles.** Invite and kick members, promote leaders and give each member a role with its own permissions (members, customisation, mail, contracts, colonies…).
- **Factions.** Alliances of nations with their own colour and banner, which fight wars together.
- **Colonies.** A nation can make another its colony. Colonies follow their capital's faction and wars — until they declare a **war of independence**.
- **Guarantees of independence.** If a guaranteed nation is attacked, its guarantor joins the war on its side.
- **Grace for new nations.** Newly founded nations can't declare or receive wars for 7 days (configurable).
- **Chest menus.** `/nation menu` opens a full menu for everything above. Vanilla-style chests, optionally replaced by FancyMenu screens.

## War

- **Declare war** between nations or factions. Several attackers can open separate **fronts** against the same defender. Both sides need a capital.
- **Scheduled battles.** An admin schedules each battle: start time, length, regions at stake and capture time.
- **War banners.** Each side gets one indestructible war banner. Plant it inside an enemy region to start a capture; defenders standing inside pause it, and breaking the banner resets it. Captured regions are assigned afterwards, and defenders can win them back.
- **Fair respawns.** Dying in a battle keeps your inventory, and the respawn wait grows with your side's deaths. While waiting you spectate your allies.
- **Contribution points and peace.** Captures, kills, broken banners and held ground give points; the winner opens peace negotiations with a leaderboard.
- **War chronicles.** Every war keeps a record of its battles, deaths and events, which can be printed as a book. Wars can also be practice runs with no real consequences.
- **No hiding.** Players at war can't hide themselves on Dynmap.

## Combat tag

Hitting another player tags both of you for 20 seconds. **Logging out while tagged kills you.** While tagged, ender pearls take 5 s to recharge and rockets can't be used with elytra (both configurable).

## Mercenary companies, contracts and mail

- **Companies** are groups of mercenaries with a **nexus**: a banner-shaped entity that holds the company's storage and is its respawn point. If the nexus is destroyed, the company has 4 days to plant a new one or it disbands.
- **Contracts** let nations hire companies.
- **In-game mail** between players, nations and companies.

## Parties

`/party` groups up to six players: no friendly fire, a locator bar that shows only your party (on Fabric it's the vanilla one; on NeoForge 1.21.1, which has none, warMod draws it), and with Simple Voice Chat each party gets its own private voice group.

## Calendar

A real calendar with real month lengths and leap years, shown on Dynmap next to the clock, with a message every new day and year. `/fecha` shows the date and `/fecha set` changes it. With Serene Seasons, the seasons can follow the calendar date.

## Small extras

- **Signed books** remember who signed them and when, and can be copied in a crafting grid with plain books.
- **Camerapture fix** (Fabric): copied photos record who copied them and stack properly (only when Camerapture is installed).

## Requirements

| | Fabric | NeoForge |
|---|---|---|
| Minecraft | 1.21.11 | 1.21.1 |
| Loader | Fabric Loader 0.19+ and Fabric API | NeoForge 21.1 |
| Dynmap (required) | Dynmap for Fabric 1.21.11 | Dynmap for NeoForge 1.21.1 (Dynmap has no official NeoForge build; use a NeoForge port) |
| Optional | Serene Seasons, Serene Seasons Water Color Addon, Simple Voice Chat, FancyMenu, Camerapture | Serene Seasons, Serene Seasons Water Color Addon, Simple Voice Chat, FancyMenu |

Install on both the server and the client.

## Upgrading

- **From warMod 0.1.0 (Fabric):** nations, factions, wars and war history load as they are; nothing in `data/warmod/state.json` is lost.
- **From SkipNight 1.0:** the calendar date and its settings are carried over automatically. Update SkipNight to 1.1 or newer.
- **From warMod (NeoForge):** nations, wars, companies, mail and parties keep working. Protection deposits, classes and skill trees are ignored, so add-ons that need warMod's classes need the full [warMod](https://modrinth.com/mod/warmod).

All settings live in `config/warmod.json`; `/warmod reload` reloads it without a restart.

warMod lite and [warMod](https://modrinth.com/mod/warmod) share the same mod id: install one or the other, not both.
