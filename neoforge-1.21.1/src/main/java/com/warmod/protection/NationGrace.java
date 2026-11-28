package com.warmod.protection;

import com.warmod.domain.Zone;

/**
 * Lo que recibe una nación al fundarse: una semana de reloj sin guerras (ni contra ella ni suyas).
 * La gracia cuenta tiempo real, esté o no conectado nadie.
 *
 * <p>warMod lite: la protección de territorio gratis de la versión completa no existe aquí, porque
 * la lite no tiene protección de territorio.
 */
public final class NationGrace {
   private static final long MILLIS_PER_DAY = 24L * 60L * 60L * 1000L;

   private NationGrace() {
   }

   // Copiados de la config al cargarla. Aquí y no leídos de WarMod.config porque tocar la clase WarMod
   // arrastra las de Minecraft, y WarState (que funda las naciones) se prueba sin ellas.
   private static volatile double graceDays = 7.0;

   public static void configure(double warGraceDays) {
      graceDays = warGraceDays;
   }

   private static double graceDays() {
      return graceDays;
   }

   /** Se llama al registrar una nación nueva, venga de un comando o de una compañía. */
   public static void onFounded(Zone zone, long now) {
      zone.foundedAt = now;
   }

   /** Milisegundos de gracia contra la guerra que le quedan, o 0. */
   public static long graceLeftMillis(Zone zone) {
      if (zone == null || zone.foundedAt <= 0L) {
         return 0L;
      }

      long end = zone.foundedAt + (long)(graceDays() * MILLIS_PER_DAY);
      return Math.max(0L, end - System.currentTimeMillis());
   }

   public static boolean inGrace(Zone zone) {
      return graceLeftMillis(zone) > 0L;
   }

   /** La gracia que queda, en días, para escribirla con {@code formatDays}. */
   public static double graceDaysLeft(Zone zone) {
      return graceLeftMillis(zone) / (double)MILLIS_PER_DAY;
   }
}
