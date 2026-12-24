package com.warmod.mixin;

import com.warmod.war.WarTicker;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vuelve indestructible el estandarte de guerra tirado en el suelo. Todo lo que destruye un objeto
 * —fuego, lava, cactus, explosiones— pasa por {@code damage}, así que cortarlo ahí lo cubre de una
 * vez; lo demás evita que llegue a prenderse siquiera.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
   @Shadow
   public abstract ItemStack getItem();

   @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
   private void warmod$warBannerTakesNoDamage(ServerLevel world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      if (WarTicker.isWarBannerItem(this.getItem())) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
   private void warmod$warBannerDoesNotBurn(CallbackInfoReturnable<Boolean> cir) {
      if (WarTicker.isWarBannerItem(this.getItem())) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
   private void warmod$warBannerIgnoresBlast(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
      if (WarTicker.isWarBannerItem(this.getItem())) {
         cir.setReturnValue(true);
      }
   }
}
