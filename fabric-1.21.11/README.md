# warMod lite: Fabric 1.21.11

La versión para Fabric 1.21.11 del warMod de NeoForge 1.21.1 (`../../Neoforge 1.21.1/warmod`), que es
la **referencia**: cualquier cambio se hace allí primero y se trae aquí.

## Qué lleva y qué no

Lleva lo mismo que la de NeoForge (naciones sobre Dynmap, chunks, regiones, colonias, facciones,
guerras, roles y permisos, compañías de mercenarios, contratos, correo, parties, marca de combate,
calendario y `/fecha`, firmas de libros, widget de estaciones de Dynmap, menús y FancyMenu) **menos**:

| Fuera | Por qué |
|---|---|
| Protección de territorio (depósito de hierro, `BlockGuard`, protección gratis de naciones nuevas) | Decisión de la versión lite. Los **permisos por rol** sí están (`protection/Protection` solo guarda esa parte). |
| Fronteras cerradas al enemigo en guerra (`EnemyBorders`) | En NeoForge solo actúan con la protección activa: sin protección nunca hacen nada. |
| Clases y árboles de habilidades | Decisión de la versión lite. |
| Epic Fight, Iron's Spellbooks, Sable, Cosmetic Armor, Streams | Solo existen en NeoForge. |
| Barra de localización de la party dibujada a mano | En 1.21.11 es de vanilla: `LivingEntityWaypointMixin` la limita a la party. |

## Diferencias de plataforma (para portar cambios)

- Nombres de Mojang en los dos lados (`loom.officialMojangMappings()`), así que el código es casi
  idéntico. Lo que cambia es la API de 1.21.1 → 1.21.11 (la tabla de `PORTING.md` de NeoForge, al
  revés) y los eventos de NeoForge → Fabric API.
- Eventos sin equivalente en Fabric, hechos con mixins: `CommandsMixin` (CommandEvent),
  `ServerPlayerRespawnMixin` (PlayerRespawnPositionEvent), `ServerPlayerMenuMixin`
  (PlayerContainerEvent Open/Close).
- Loom 1.19.3 + Gradle 9.8.1 con el daemon en Java 25 (lo pide FancyMenu y Simple Voice Chat); el
  mod sigue saliendo para Java 21. **Quien compile contra este jar (bounty lite) necesita Loom 1.19.**

## Datos al actualizar (Fabric)

- `data/warmod/state.json` de warMod 0.1.0 se lee y se vuelve a guardar sin perder nada
  (`LegacyStateRoundTripTest`; con el mundo real: `./gradlew test -PlegacyState=/ruta/state.json`).
- El calendario de SkipNight (`data/skipnight/calendar.json`) se copia a `data/warmod/` la primera vez.
- La config del calendario de `config/skipnight.json` (SkipNight 1.0) se hereda en `config/warmod.json`.

## Compilar y probar

```sh
./gradlew build          # jar en build/libs, con los tests
./gradlew runServer      # servidor de pruebas con Dynmap y Serene Seasons oficial
./gradlew runServer -PextraMods=/ruta/bounty-lite.jar,/ruta/skipnight.jar   # junto con otros mods
```
