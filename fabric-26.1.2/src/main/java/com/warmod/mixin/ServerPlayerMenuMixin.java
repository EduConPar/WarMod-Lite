package com.warmod.mixin;

import com.warmod.fancymenu.MenuMirror;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Los {@code PlayerContainerEvent.Open} y {@code Close} de NeoForge en Fabric, en los mismos puntos
 * donde NeoForge los dispara: al terminar de preparar un menú recién abierto y al cerrarlo.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMenuMixin {
   @Inject(method = "initMenu", at = @At("TAIL"))
   private void warmod$menuOpened(AbstractContainerMenu menu, CallbackInfo ci) {
      MenuMirror.onOpen((ServerPlayer)(Object)this, menu);
   }

   @Inject(method = "doCloseContainer", at = @At("HEAD"))
   private void warmod$menuClosed(CallbackInfo ci) {
      MenuMirror.onClose((ServerPlayer)(Object)this);
   }
}
