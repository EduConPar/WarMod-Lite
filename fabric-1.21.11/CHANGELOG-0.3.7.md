# warMod lite 0.3.7-lite (Fabric 1.21.11)

The Fabric edition catches up with NeoForge: this version brings the 0.3.6 translation and the 0.3.7 fix. Both loaders are now on the same version.

## English and Spanish (from 0.3.6)
- **Every menu is now translated**: nations, regions and capital, colonies and guarantees, members and roles, customization and banners, mercenary companies (camp, nexus, members, roles, mail, customization), contracts and offers, the war chronicle, battles and events, mail, and the example menus.
- **The calendar speaks the server's language too**: month and season names, `/fecha`, the date on the Dynmap season widget ("March 5, 2026"), and the signature on signed books.
- Permission names, role colors, contract end reasons and default role names (Leader, Member, Mercenary) are translated as well.
- The language is still the one in `config/warmod.json` (`"language": "en_us"` or `"es_es"`), as before. The texts are in the mod's `en_us.json` and `es_es.json`, so you can adjust them with a resource pack.

## Fixes (0.3.7)
- **The new-year announcement now follows the server's language.** It used to come in Spanish whatever the `language` in `config/warmod.json` was. It now uses the mod's language files ("Year 2027 begins!" in English).
- `msgNewYear` is now empty by default, which means "use the language file". If your config still has the old Spanish text, it's cleared on startup. A text you wrote yourself is kept and used as before.

## Notes
- Names you already gave to roles, nations and companies don't change. Default roles created before this version keep their Spanish names until you rename them.
- No other config changes.
