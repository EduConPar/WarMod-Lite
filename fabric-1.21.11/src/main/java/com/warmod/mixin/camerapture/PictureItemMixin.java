package com.warmod.mixin.camerapture;

import com.warmod.compat.camerapture.CameraptureCompat;
import com.warmod.util.RealDates;
import me.chrr.camerapture.Camerapture;
import me.chrr.camerapture.item.PictureItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * La receta de copiar fotos de Camerapture pone en cada copia la hora exacta en milisegundos, así que
 * dos copias hechas con unos milisegundos de diferencia (al sacarlas con mayúsculas) no se apilan. Se
 * redondea al minuto, que es lo único que enseña su tooltip: las copias del mismo minuto quedan
 * idénticas. Lo mismo que hace warMod con sus libros firmados. Venía de SkipNight.
 *
 * <p>Solo se aplica con Camerapture instalado (ver {@code WarModMixinPlugin}) y con la opción
 * {@code cameraptureFixes} activada.
 */
@Mixin(PictureItem.class)
public abstract class PictureItemMixin {
   @Inject(method = "markCopied", at = @At("TAIL"))
   private static void warmod$truncateCopiedTimestamp(ItemStack stack, CallbackInfo ci) {
      if (!CameraptureCompat.enabled()) {
         return;
      }

      PictureItem.PictureData data = PictureItem.getPictureData(stack);
      if (data != null) {
         stack.set(
            Camerapture.PICTURE_DATA,
            new PictureItem.PictureData(
               data.id(), data.creator(), data.timestamp(), data.gameDate(),
               data.copiedBy(), RealDates.truncateToMinute(data.copiedTimestamp()), data.copiedGameDate()
            )
         );
      }
   }
}
