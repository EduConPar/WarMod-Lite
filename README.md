# warMod lite

Cada carpeta es un proyecto de Gradle independiente para un loader y una versión de Minecraft.

| Carpeta | Versión del mod |
|---|---|
| `neoforge-1.21.1/` | 0.4.0-lite |
| `fabric-1.21.11/` | 0.4.0-lite |
| `fabric-26.1.2/` | 0.4.0-lite |

Compilar una versión:

    cd <carpeta>
    ./gradlew build

El jar queda en `<carpeta>/build/libs/`. Los jars publicados están en las Releases.
Los jars de `libs/` (dependencias de otros autores, solo para compilar) no están en git.
