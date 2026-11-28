package com.warmod.protection;

import com.warmod.i18n.Msg;

/**
 * warMod lite: de los costes de protección solo queda cómo se escribe una duración en días, que se
 * sigue usando para la gracia contra la guerra de las naciones nuevas.
 */
public final class ProtectionCosts {
   private ProtectionCosts() {
   }

   public static String formatDays(double days) {
      if (days <= 0.0) {
         return "0 h";
      }

      long totalMinutes = (long)Math.floor(days * 24.0 * 60.0);
      long d = totalMinutes / (24 * 60);
      long h = totalMinutes % (24 * 60) / 60;
      if (d > 0) {
         return h > 0 ? d + Msg.raw("warmod.ui.protection_costs.2") + h + " h" : d + Msg.raw("warmod.ui.protection_costs.3");
      }

      return h > 0 ? h + " h" : Msg.raw("warmod.ui.protection_costs.4");
   }
}
