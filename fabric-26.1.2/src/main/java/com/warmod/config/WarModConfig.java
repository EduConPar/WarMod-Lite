package com.warmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.warmod.WarMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuración única del mod (config/warmod.json). Reúne lo que antes estaban en dos ficheros
 * separados: los ajustes de warMod (idioma, ruta web de Dynmap) y los del calendario que venía de
 * SkipNight. Los campos son públicos y se leen/escriben por reflexión con Gson, así que añadir uno
 * nuevo aquí basta para que aparezca en el JSON; los que ya existan en el fichero del usuario se
 * conservan y los que falten se rellenan con el valor por defecto al guardar.
 *
 * <p>La mecánica de saltar la noche de SkipNight no se ha portado, así que sus ajustes
 * (enableSleepSkip, showSleepProgress, nightSkipDelayTicks, preventPhantomsOnSleep y sus mensajes)
 * ya no existen.
 */
public final class WarModConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   public static final String DEFAULT_LANGUAGE = "en_us";
   private static final String LEGACY_MSG_NEW_YEAR = "§d🎆 ¡Comienza el año %d!";
   public static final String DEFAULT_DYNMAP_WEB_PATH = "dynmap/web";

   // --- warMod ---
   public String language = DEFAULT_LANGUAGE;
   public String dynmapWebPath = DEFAULT_DYNMAP_WEB_PATH;

   // --- calendario ---
   public boolean enableCalendar = true;
   public boolean announceNewDay = true;
   /** Longitud del año cuando Serene Seasons no está instalado (calendario propio de respaldo). */
   public int fallbackYearLengthDays = 96;
   /**
    * Mantiene el ciclo de Serene Seasons pegado a la fecha del calendario.
    *
    * <p><b>Desactivado por defecto, y con motivo.</b> Al fijar el ciclo cada tick, el servidor movía
    * la posición de la estación a un ritmo distinto del que el cliente extrapola por su cuenta entre
    * sincronizaciones, así que los colores daban tirones y los chunks se repintaban a destiempo. Con
    * esto apagado, Serene Seasons avanza como siempre y los colores se comportan igual que antes de
    * separar el calendario del ciclo.
    *
    * <p>El precio de tenerlo apagado es que, como la fecha ahora va a 365 días y el ciclo a
    * 12 × subSeasonDuration, los dos se separan poco a poco. Para que no pase, lo que hay que ajustar
    * es la config de Serene Seasons para que su ciclo dure un año, no forzarlo desde aquí.
    */
   public boolean alignSeasonToCalendar = false;
   public boolean enableDynmapSeasonWidget = true;
   public boolean enableBookSignatures = true;
   /**
    * Arreglos para Camerapture (venían de SkipNight): las copias de fotos sacadas con mayúsculas
    * apuntan bien quién las copió y se apilan entre sí. Desde 26.1 los aplica el addon
    * warmod-lite-camerapture (warmod_camerapture): sin él esta opción no hace nada.
    */
   public boolean cameraptureFixes = true;
   public String msgNewDay = "§6📅 %s §7— §a%s §7(%s)";
   /**
    * El aviso de año nuevo ({@code %d} es el año). Vacío, sale el texto del idioma del servidor
    * ({@code warmod.calendar.new_year} en los ficheros de idioma).
    */
   public String msgNewYear = "";

   /**
    * Qué pantalla de FancyMenu sustituye a cada menú, por su clave: {@code "warmod:nacion/MainScreen":
    * "nacion"}. Una clave acabada en {@code *} vale para todas las que empiecen igual
    * ({@code "warmod:nacion/*"}). Para ver la clave de un menú: {@code /pantalla claves} y abrirlo.
    *
    * <p>Los menús que no salen aquí siguen siendo cofres. Ver {@code com.warmod.fancymenu.MenuMirror}.
    */
   public java.util.Map<String, String> fancyMenuScreens = new java.util.LinkedHashMap<>();
   /**
    * El libro de la compañía lo pinta el propio warMod, sin FancyMenu ni ningún archivo de diseño, a
    * quien tenga un cliente que sepa hacerlo. Con {@code false} manda lo que diga
    * {@code fancyMenuScreens}, como antes.
    */
   public boolean nativeBook = true;

   // --- combate entre jugadores ---
   /**
    * Segundos que dura la marca de combate tras un golpe entre jugadores. Desconectarse marcado mata
    * al personaje. 0 la desactiva.
    */
   public int combatTagSeconds = 20;
   /**
    * warMod lite: mientras dura la marca de combate, nada de escapar volando ni a perlazos. Las perlas
    * de ender tardan {@link #combatTagPearlCooldownSeconds} en recargar y no se pueden usar cohetes con
    * los élitros. Es lo que hacía la marca de guerra de warMod 0.1.0; en NeoForge no existe.
    */
   public boolean combatTagLimitsMobility = true;
   /** Recarga de la perla de ender, en segundos, mientras se está marcado (vanilla: 1). */
   public int combatTagPearlCooldownSeconds = 5;

   // --- protección de territorio ---
   /**
    * El apartado de protección: el depósito que paga una nación para que nadie de fuera pueda tocar
    * bloques en su territorio, su botón en el menú, y la protección de los campamentos y las naves de
    * las compañías. warMod lite lo trae apagado: el territorio no protege nada, como siempre en la lite.
    * El depósito que hubiera ni se gasta ni se pierde mientras está apagado.
    */
   public boolean territoryProtection = false;

   // --- naciones nuevas ---
   /** Días de reloj (no jugados) en que a una nación recién fundada no se le puede declarar la guerra ni puede declararla. */
   public double nationWarGraceDays = 7.0;
   /**
    * Protección de territorio gratis al fundar, en días para un solo chunk. Con más chunks dura menos
    * en proporción. Solo cuenta con {@link #territoryProtection} encendido.
    */
   public double nationStarterProtectionDays = 7.0;

   // --- compañías de mercenarios ---
   /** Días sin que nadie de una compañía se conecte antes de que se disuelva sola. */
   public int companyInactivityDays = 14;
   /** Vida del nexo. Se lee al registrar la entidad: cambiarla pide reiniciar. */
   public double nexusHealth = 500.0;
   /** Horas para volver a plantar el nexo tras retirarlo a propósito, antes de que la compañía se disuelva. */
   public double nexusRelocateHours = 48.0;
   /** Horas para volver a plantarlo si se lo han roto. */
   public double nexusDestroyedHours = 96.0;
   /** Horas que pasan desde que se planta hasta que se puede volver a mover. */
   public double nexusMoveCooldownHours = 48.0;
   /** Como mucho un aviso de «están atacando el nexo» cada tantos segundos por compañía. */
   public int nexusAlertSeconds = 30;
   /**
    * Segundos sin golpes que tiene que pasar el nexo para que su almacén se vuelva a abrir. Un golpe
    * cierra el almacén a quien lo tenga abierto: desde el menú se abre desde cualquier sitio, y si no,
    * se vaciaría en pleno asalto.
    */
   public int nexusStorageAttackLockSeconds = 30;
   /** Segundos que el nexo puede estar encerrado, sin salida al exterior, antes de que su campamento o nave pierdan la protección. */
   public int nexusEnclosedGraceSeconds = 30;

   // --- correo ---
   /** Días que se guarda un mensaje desde que lo vieron todos sus destinatarios. */
   public double mailSeenDays = 7.0;
   /** Días que se guarda como mucho un mensaje que nadie lee. 0 para guardarlo hasta que se lea. */
   public double mailMaxAgeDays = 60.0;

   // --- contratos ---
   /** Días que se espera a una permanencia sin fondos antes de darla por terminada. */
   public double contractGraceDays = 3.0;
   /** Días que se guardan los contratos ya cerrados, para consultarlos. */
   public double contractHistoryDays = 30.0;

   // --- color de estación en cliente ---
   public boolean gradualSeasonColorRefresh = true;
   public int seasonColorRefreshBatchSize = 12;
   public int seasonColorRefreshIntervalTicks = 5;

   public WarModConfig() {
   }

   public WarModConfig(String language) {
      this.language = language;
   }

   public String language() {
      return this.language;
   }

   public String dynmapWebPath() {
      return this.dynmapWebPath;
   }

   /** Opciones que en Fabric vivían en {@code config/skipnight.json} y ahora son de warMod lite. */
   private static final String[] SKIPNIGHT_KEYS = {
      "enableCalendar", "announceNewDay", "fallbackYearLengthDays", "alignSeasonToCalendar", "enableDynmapSeasonWidget",
      "enableBookSignatures", "msgNewDay", "msgNewYear", "gradualSeasonColorRefresh", "seasonColorRefreshBatchSize",
      "seasonColorRefreshIntervalTicks"
   };

   /**
    * Copia a la config de warMod las opciones del calendario que el servidor tenía en SkipNight 1.0, para
    * que pasar de SkipNight a warMod lite no cambie nada: ni los mensajes personalizados ni, sobre todo,
    * {@code alignSeasonToCalendar}, que en SkipNight venía activado y aquí no.
    */
   private static WarModConfig inheritSkipNightCalendar(Path configDir, WarModConfig config) {
      for (String name : new String[]{"skipnight-1.0.json", "skipnight.json"}) {
         Path legacy = configDir.resolve(name);
         if (!Files.exists(legacy)) {
            continue;
         }

         try {
            com.google.gson.JsonObject old = com.google.gson.JsonParser.parseString(Files.readString(legacy, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!old.has("enableCalendar")) {
               continue;
            }

            com.google.gson.JsonObject merged = GSON.toJsonTree(config).getAsJsonObject();
            for (String key : SKIPNIGHT_KEYS) {
               if (old.has(key)) {
                  merged.add(key, old.get(key));
               }
            }

            // SkipNight lo tenía activado por defecto y warMod no: si su fichero no lo dice, el
            // servidor lo estaba usando activado, y así se queda.
            if (!old.has("alignSeasonToCalendar")) {
               merged.addProperty("alignSeasonToCalendar", true);
            }

            com.warmod.WarMod.LOGGER.info("Config del calendario heredada de {}", legacy);
            return GSON.fromJson(merged, WarModConfig.class);
         } catch (IOException | RuntimeException e) {
            com.warmod.WarMod.LOGGER.error("No se pudo leer {}; el calendario usa su config por defecto", legacy, e);
         }
      }

      return config;
   }

   public static WarModConfig load(Path configDir) throws IOException {
      Path file = configDir.resolve("warmod.json");
      WarModConfig config = new WarModConfig();
      com.google.gson.JsonObject raw = new com.google.gson.JsonObject();
      if (Files.exists(file)) {
         String text = Files.readString(file, StandardCharsets.UTF_8);
         WarModConfig loaded = GSON.fromJson(text, WarModConfig.class);
         if (loaded != null) {
            config = loaded;
         }

         com.google.gson.JsonElement parsed = com.google.gson.JsonParser.parseString(text);
         if (parsed.isJsonObject()) {
            raw = parsed.getAsJsonObject();
         }
      }

      // Si el calendario aún no tiene config propia aquí, se hereda la que tenía SkipNight 1.0.
      if (!raw.has("enableCalendar")) {
         config = inheritSkipNightCalendar(configDir, config);
      }

      if (config.language == null || config.language.isBlank()) {
         config.language = DEFAULT_LANGUAGE;
      }

      // Hasta la 0.3.6 el aviso de año nuevo venía escrito en español en la config. Si sigue el de
      // entonces, se vacía para que salga en el idioma del servidor.
      if (config.msgNewYear == null || config.msgNewYear.equals(LEGACY_MSG_NEW_YEAR)) {
         config.msgNewYear = "";
      }

      if (config.dynmapWebPath == null || config.dynmapWebPath.isBlank()) {
         config.dynmapWebPath = DEFAULT_DYNMAP_WEB_PATH;
      }

      config.file = file;
      config.save(file);
      return config;
   }

   /** Dónde se cargó, para poder reescribirla sin que quien la toca tenga que saberlo. */
   private transient Path file;

   /** Reescribe el fichero con los valores actuales. Lo usa el comando que mueve la rueda. */
   public void saveInPlace() {
      if (this.file == null) {
         return;
      }

      try {
         this.save(this.file);
      } catch (IOException e) {
         WarMod.LOGGER.error("No se pudo guardar la config", e);
      }
   }

   private void save(Path file) throws IOException {
      Files.createDirectories(file.getParent());
      Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
   }
}
