package com.warmod.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.warmod.config.WarModConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Pasar de SkipNight 1.0 + warMod 0.1.0 a warMod lite conserva la config del calendario. */
class SkipNightConfigMigrationTest {
   @Test
   void heredaLaConfigDelCalendarioDeSkipNight() throws Exception {
      Path dir = Files.createTempDirectory("warmod-config");
      Files.writeString(dir.resolve("warmod.json"), "{\"language\": \"es_es\", \"dynmapWebPath\": \"web/dynmap\"}");
      Files.writeString(dir.resolve("skipnight.json"),
         "{\"enableSleepSkip\": true, \"enableCalendar\": true, \"alignSeasonToCalendar\": true, \"msgNewDay\": \"HOY %s %s %s\", \"enableBookSignatures\": false}");

      WarModConfig config = WarModConfig.load(dir);
      assertEquals("es_es", config.language);
      assertEquals("web/dynmap", config.dynmapWebPath);
      assertTrue(config.alignSeasonToCalendar);
      assertEquals("HOY %s %s %s", config.msgNewDay);
      assertEquals(false, config.enableBookSignatures);

      // Una vez guardada en warmod.json, cambiar skipnight.json ya no la toca.
      Files.writeString(dir.resolve("skipnight.json"), "{\"enableCalendar\": true, \"alignSeasonToCalendar\": false}");
      assertTrue(WarModConfig.load(dir).alignSeasonToCalendar);
   }

   @Test
   void sinLaClaveSeQuedaComoEnSkipNightActivado() throws Exception {
      Path dir = Files.createTempDirectory("warmod-config");
      Files.writeString(dir.resolve("skipnight-1.0.json"), "{\"enableCalendar\": true}");
      assertTrue(WarModConfig.load(dir).alignSeasonToCalendar);
   }
}
