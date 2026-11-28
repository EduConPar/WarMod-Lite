package com.warmod.protection;

import com.warmod.domain.NationPermission;
import com.warmod.domain.Organization;
import com.warmod.domain.Zone;
import com.warmod.state.WarState;
import java.util.UUID;

/**
 * Quién puede hacer qué dentro de una nación o una compañía, según su rol.
 *
 * <p>warMod lite: de la clase de NeoForge solo queda la parte de permisos, que usan los menús, el
 * correo, los contratos y las compañías. El depósito de hierro, la protección de territorio y la
 * protección gratis de las naciones nuevas no existen en la versión lite.
 */
public final class Protection {
   private Protection() {
   }

   /**
    * Igual que {@link #hasPermission(Zone, UUID, NationPermission)}, pero contando también a quien
    * gobierna la zona desde fuera: los líderes de una capital administran sus colonias sin ser
    * miembros de ellas.
    */
   public static boolean hasPermission(WarState state, Zone zone, UUID player, NationPermission permission) {
      return state.canGovern(player, zone) || hasPermission(zone, player, permission);
   }

   /**
    * Lo mismo para cualquier organización, preguntando por el id del permiso. Es lo que usan las
    * pantallas compartidas de miembros y roles, que no saben si están ante una nación o una compañía.
    */
   public static boolean hasPermission(WarState state, Organization org, UUID player, String permissionId) {
      return state.canGovern(player, org) || org.hasPermission(player, permissionId);
   }

   /**
    * Permisos de un miembro, que salen del rol que lleve. Quien no sea de la nación no tiene ninguno,
    * y quien no tenga rol asignado lleva el de base.
    */
   public static boolean hasPermission(Zone zone, UUID player, NationPermission permission) {
      if (zone.leaders.contains(player)) {
         return true;
      }

      return zone.isInhabitant(player) && zone.roleOf(player).has(permission);
   }
}
