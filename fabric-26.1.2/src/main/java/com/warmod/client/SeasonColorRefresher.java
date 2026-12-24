package com.warmod.client;

import com.warmod.WarMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.ChunkPos;

/**
 * Serene Seasons hornea los colores de hierba, hojas y agua en la malla de cada chunk al
 * construirla, así que sin algo que la reconstruya el mundo seguiría con el color de la última vez.
 * {@code SeasonHandlerClientMixin} ya quitó el disparador de Serene Seasons (un {@code reload()}
 * completo una vez por subestación: el fogonazo). Esto lo sustituye por un goteo constante de
 * reconstrucciones repartidas por todas las columnas cargadas a lo largo de unos minutos, para que el
 * color vaya cambiando sin un momento de reconstrucción masiva.
 *
 * <p>Va por {@link LevelRenderer#setBlocksDirty}, la misma llamada que hace el juego con cualquier
 * cambio de bloque. Importa porque Sodium sustituye el renderizador de chunks de vanilla y la lista
 * de secciones visibles queda vacía con él; en cambio sí engancha esta llamada y la pasa a su propio
 * renderizador, así que funciona con y sin Sodium. (Viene de SkipNight, que lo resolvió primero.)
 */
public final class SeasonColorRefresher {
   /** Secciones aproximadas por columna de chunk, para pasar el presupuesto de secciones a columnas. */
   private static final int SECTIONS_PER_COLUMN = 24;

   private int ticksUntilRefresh;
   private int cursor;

   public void tick(Minecraft client) {
      if (!WarMod.sereneSeasonsLoaded || WarMod.config == null || !WarMod.config.gradualSeasonColorRefresh) {
         return;
      }

      if (--this.ticksUntilRefresh > 0) {
         return;
      }

      this.ticksUntilRefresh = Math.max(1, WarMod.config.seasonColorRefreshIntervalTicks);
      this.refreshBatch(client);
   }

   private void refreshBatch(Minecraft client) {
      LevelRenderer renderer = client.levelRenderer;
      ClientLevel level = client.level;
      if (level == null || renderer == null || client.player == null) {
         this.cursor = 0;
         return;
      }

      int radius = client.options.getEffectiveRenderDistance();
      int side = radius * 2 + 1;
      int total = side * side;
      if (this.cursor >= total) {
         this.cursor = 0;
      }

      // seasonColorRefreshBatchSize sigue contando secciones por tanda; se pasa a columnas.
      int columns = Math.min(Math.max(1, Math.max(1, WarMod.config.seasonColorRefreshBatchSize) / SECTIONS_PER_COLUMN), total);
      ChunkPos center = client.player.chunkPosition();
      int minY = level.getMinY();
      int maxY = level.getMaxY();

      for (int i = 0; i < columns; i++) {
         int blockX = (center.x() - radius + this.cursor % side) << 4;
         int blockZ = (center.z() - radius + this.cursor / side) << 4;
         // Un bloque hacia dentro para no reconstruir de paso las columnas vecinas.
         renderer.setBlocksDirty(blockX + 1, minY, blockZ + 1, blockX + 14, maxY, blockZ + 14);
         this.cursor = (this.cursor + 1) % total;
      }
   }
}
