package com.warmod.mixin;

import com.warmod.party.PartyService;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.waypoints.WaypointTransmitter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La barra de localización, solo con los de tu party (como en warMod de NeoForge, que la trae
 * dibujada a mano a la 1.21.1). En 1.21.11 la barra ya es de vanilla: basta con que un jugador no
 * conecte su punto con quien no es de su party. Las demás balizas (las de otros mobs) no se tocan.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityWaypointMixin {
   @Inject(method = "makeWaypointConnectionWith", at = @At("HEAD"), cancellable = true)
   private void warmod$onlyParty(ServerPlayer receiver, CallbackInfoReturnable<Optional<WaypointTransmitter.Connection>> cir) {
      if ((Object)this instanceof ServerPlayer source && source != receiver) {
         PartyService parties = PartyService.get();
         if (parties == null || !parties.sameParty(source.getUUID(), receiver.getUUID())) {
            cir.setReturnValue(Optional.empty());
         }
      }
   }
}
