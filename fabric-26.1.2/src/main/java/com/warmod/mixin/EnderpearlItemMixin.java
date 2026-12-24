package com.warmod.mixin;

import com.warmod.WarMod;
import com.warmod.combat.CombatTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Alarga la recarga de la perla de ender mientras el jugador está marcado en combate, para que no pueda
 * encadenar perlas y escaparse (opción {@code combatTagLimitsMobility}). Se sobrescribe justo después
 * de que vanilla ponga la suya, que es dentro de este mismo método: hacerlo antes no serviría de nada.
 */
@Mixin(EnderpearlItem.class)
public abstract class EnderpearlItemMixin {
   @Inject(method = "use", at = @At("RETURN"))
   private void warmod$slowPearlsInCombat(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (WarMod.config != null
         && WarMod.config.combatTagLimitsMobility
         && player instanceof ServerPlayer
         && CombatTag.get().isTagged(player.getUUID())) {
         player.getCooldowns().addCooldown(BuiltInRegistries.ITEM.getKey(Items.ENDER_PEARL), Math.max(0, WarMod.config.combatTagPearlCooldownSeconds) * 20);
      }
   }
}
