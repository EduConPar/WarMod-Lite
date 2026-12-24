package com.warmod.company;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Las naves de Create Aeronautics vistas desde warMod.
 *
 * <p>warMod lite: Sable (las físicas de Aeronautics) solo existe en NeoForge, así que aquí nunca hay
 * naves y todo está en el mundo. Se mantiene la misma interfaz que en NeoForge para que el resto del
 * código de compañías sea idéntico.
 */
public final class Ships {
   private Ships() {
   }

   public static boolean enabled() {
      return false;
   }

   public static UUID shipAt(Level level, BlockPos pos) {
      return null;
   }

   public static UUID shipOf(Entity entity) {
      return null;
   }

   public static Vec3 worldPosition(Entity entity) {
      return entity.position();
   }

   public static Vec3 toShip(Level level, UUID ship, Vec3 world) {
      return null;
   }

   public static UUID shipBelow(Level level, Vec3 feet) {
      return null;
   }

   public static int[] localBounds(Level level, UUID ship) {
      return null;
   }

   public static double distanceSq(Level level, Vec3 a, Vec3 b) {
      return a.distanceToSqr(b);
   }
}
