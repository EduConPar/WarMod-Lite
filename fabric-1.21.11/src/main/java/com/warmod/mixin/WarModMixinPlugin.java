package com.warmod.mixin;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Serene Seasons es una dependencia opcional (ver "suggests" en fabric.mod.json). Los mixins que
 * apuntan a sus clases no se pueden aplicar nunca si el mod no está instalado, porque la clase
 * objetivo no existiría. Esto lo decide con la lista de mods de FabricLoader en vez de depender del
 * orden de carga de clases.
 *
 * <p>Antes también gateaba los mixins de Camerapture; ese compat se eliminó al portar a 26.1, porque
 * su PictureItem ya no tiene el concepto de "copiado por" al que se enganchaba.
 * when the mod isn't installed, since the target class wouldn't exist. This gates them
 * on FabricLoader's mod list instead of relying on classloading order.
 */
public class WarModMixinPlugin implements IMixinConfigPlugin {
   @Override
   public void onLoad(String mixinPackage) {
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      // Serene Seasons es opcional: sus clases solo existen si está instalado.
      if (targetClassName.startsWith("sereneseasons.")) {
         return FabricLoader.getInstance().isModLoaded("sereneseasons");
      }

      // Camerapture también es opcional.
      if (targetClassName.startsWith("me.chrr.camerapture.")) {
         return FabricLoader.getInstance().isModLoaded("camerapture");
      }

      return true;
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
