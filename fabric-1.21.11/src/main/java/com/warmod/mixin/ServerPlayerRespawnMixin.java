package com.warmod.mixin;

import com.warmod.company.CompanyService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El {@code PlayerRespawnPositionEvent} de NeoForge en Fabric: sin cama ni ancla, un mercenario
 * reaparece en el nexo de su compañía. Se corrige el destino que vanilla acaba de calcular.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRespawnMixin {
   @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("RETURN"), cancellable = true)
   private void warmod$respawnAtNexus(boolean keepInventory, TeleportTransition.PostTeleportTransition post,
      CallbackInfoReturnable<TeleportTransition> cir) {
      CompanyService companies = CompanyService.get();
      if (companies != null && cir.getReturnValue() != null) {
         cir.setReturnValue(companies.onRespawnPosition((ServerPlayer)(Object)this, cir.getReturnValue()));
      }
   }
}
