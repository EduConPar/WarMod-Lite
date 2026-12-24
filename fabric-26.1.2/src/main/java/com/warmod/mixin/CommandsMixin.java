package com.warmod.mixin;

import com.mojang.brigadier.ParseResults;
import com.warmod.WarMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El {@code CommandEvent} de NeoForge en Fabric: antes de ejecutar cualquier comando, warMod puede
 * cortarlo. Hoy solo lo usa {@link com.warmod.war.WarMapVisibility} para impedir {@code /dynmap hide}
 * a quien está en guerra.
 */
@Mixin(Commands.class)
public abstract class CommandsMixin {
   @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
   private void warmod$beforeCommand(ParseResults<CommandSourceStack> parse, String command, CallbackInfo ci) {
      if (WarMod.dynmapLoaded && WarMod.mapVisibility != null && WarMod.mapVisibility.onCommand(parse)) {
         ci.cancel();
      }
   }
}
