package com.warmod.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.warmod.state.WarState;
import com.warmod.state.WarStateStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Pasar de warMod 0.1.0 (Fabric) a warMod lite no puede perder datos: se carga un state.json real de
 * la versión anterior, se vuelve a guardar y se comprueba que todo valor que había sigue estando, con
 * el mismo contenido. Lo que la versión nueva añade (campos nuevos) se permite; lo que quita, no.
 *
 * <p>El fichero se indica con {@code -Dwarmod.legacyState=/ruta/state.json}; sin él, se salta.
 */
class LegacyStateRoundTripTest {
   @Test
   void noSePierdeNada() throws Exception {
      String path = System.getProperty("warmod.legacyState");
      Assumptions.assumeTrue(path != null && Files.exists(Path.of(path)), "sin warmod.legacyState");

      Path dir = Files.createTempDirectory("warmod-roundtrip");
      Path copy = dir.resolve("state.json");
      Files.copy(Path.of(path), copy);

      WarState state = new WarState();
      WarStateStorage storage = new WarStateStorage(copy);
      storage.load(state);
      storage.save(state);

      JsonElement before = JsonParser.parseString(Files.readString(Path.of(path)));
      JsonElement after = JsonParser.parseString(Files.readString(copy));
      List<String> lost = new ArrayList<>();
      compare("", before, after, lost);
      lost.forEach(System.out::println);
      System.out.println("PERDIDOS: " + lost.size());
      assertTrue(lost.isEmpty(), "Se pierden " + lost.size() + " valores, el primero: " + (lost.isEmpty() ? "" : lost.get(0)));
   }

   private static void compare(String at, JsonElement before, JsonElement after, List<String> lost) {
      if (after == null || after.isJsonNull()) {
         if (before != null && !before.isJsonNull() && !isEmpty(before)) {
            lost.add(at + " = " + abbreviate(before));
         }
         return;
      }

      if (before.isJsonObject() && after.isJsonObject()) {
         JsonObject b = before.getAsJsonObject();
         JsonObject a = after.getAsJsonObject();
         for (String key : b.keySet()) {
            compare(at + "." + key, b.get(key), a.get(key), lost);
         }
      } else if (before.isJsonArray() && after.isJsonArray()) {
         JsonArray b = before.getAsJsonArray();
         JsonArray a = after.getAsJsonArray();
         if (b.size() != a.size()) {
            lost.add(at + " tenía " + b.size() + " elementos y ahora " + a.size());
            return;
         }
         for (int i = 0; i < b.size(); i++) {
            compare(at + "[" + i + "]", b.get(i), a.get(i), lost);
         }
      } else if (!before.equals(after)) {
         // Números que solo cambian de forma (1 frente a 1.0) no cuentan.
         if (before.isJsonPrimitive() && after.isJsonPrimitive() && before.getAsJsonPrimitive().isNumber()
            && after.getAsJsonPrimitive().isNumber() && before.getAsDouble() == after.getAsDouble()) {
            return;
         }
         lost.add(at + ": " + abbreviate(before) + " -> " + abbreviate(after));
      }
   }

   private static boolean isEmpty(JsonElement e) {
      return (e.isJsonArray() && e.getAsJsonArray().isEmpty()) || (e.isJsonObject() && e.getAsJsonObject().isEmpty())
         || (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && !e.getAsBoolean());
   }

   private static String abbreviate(JsonElement e) {
      String s = e.toString();
      return s.length() > 120 ? s.substring(0, 120) + "…" : s;
   }
}
