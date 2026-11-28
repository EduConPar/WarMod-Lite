package com.warmod.mixin;

import com.warmod.war.WarTicker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Saca de la lista de bajas de una explosión el estandarte de una captura en curso y los bloques que
 * lo sostienen.
 *
 * <p>Se filtra aquí, en la lista que devuelve {@code getBlocksToDestroy}, y no en el
 * {@code canDestroyBlock} de cada comportamiento de explosión, por dos motivos: es el único punto por
 * el que pasan todas las explosiones, venga la lógica de donde venga, y de esa misma lista sale
 * también el fuego que dejan las explosiones incendiarias, así que impide de paso que el estandarte
 * arda.
 */
@Mixin(ServerExplosion.class)
public abstract class ExplosionImplMixin {
   @Shadow
   @Final
   private ServerLevel level;

   @Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
   private void warmod$spareCaptureBanner(CallbackInfoReturnable<List<BlockPos>> cir) {
      List<BlockPos> doomed = cir.getReturnValue();
      if (doomed != null && !doomed.isEmpty()) {
         List<BlockPos> kept = new ArrayList<>(doomed.size());
         boolean spared = false;

         for (BlockPos pos : doomed) {
            if (WarTicker.isProtectedBannerBlock(this.level, pos)) {
               spared = true;
            } else {
               kept.add(pos);
            }
         }

         if (spared) {
            cir.setReturnValue(kept);
         }
      }
   }
}
