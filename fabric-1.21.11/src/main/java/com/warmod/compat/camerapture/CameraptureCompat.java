package com.warmod.compat.camerapture;

import com.warmod.WarMod;
import me.chrr.camerapture.item.PictureItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Arreglos de warMod lite para Camerapture (venían de SkipNight). Camerapture marca sus fotos con
 * «copiada por» igual que warMod los libros firmados, y tiene el mismo fallo de vanilla: al sacar con
 * mayúsculas varias copias de la mesa de crafteo, la pila se reparte por el inventario antes de que
 * llegue a apuntarse quién las copió. Los mixins de crafteo de warMod rellenan el copiador antes de
 * ese reparto; esto se lo pasa también a las fotos.
 *
 * <p>Esta clase usa tipos de Camerapture: solo se puede tocar si {@link #enabled()} es true.
 */
public final class CameraptureCompat {
   private CameraptureCompat() {
   }

   /** Camerapture está instalado y la opción {@code cameraptureFixes} activada. */
   public static boolean enabled() {
      return WarMod.cameraptureLoaded && WarMod.config != null && WarMod.config.cameraptureFixes;
   }

   public static void fillPendingCopier(ItemStack stack, Player player) {
      PictureItem.fillPendingCopier(stack, player);
   }
}
