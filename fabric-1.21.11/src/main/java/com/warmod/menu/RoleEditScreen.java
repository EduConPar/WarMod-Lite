package com.warmod.menu;

import com.warmod.domain.Organization;
import com.warmod.domain.Permission;
import com.warmod.domain.NationRole;
import com.warmod.i18n.Msg;
import com.warmod.protection.Protection;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Un rol por dentro: su objeto, su nombre, su color y sus permisos.
 *
 * <p>Los permisos van en dos bloques con su rótulo. Arriba el día a día, que es lo que lleva
 * cualquiera; abajo la administración, que es lo que se reparte con cuentagotas. Verlos mezclados
 * obligaba a leerlos uno a uno para saber cuál de los dos estabas dando.
 *
 * <p>Subir y bajar el rol se hace desde la lista, con los dos clics del ratón: aquí no hay flechas.
 */
public class RoleEditScreen implements MenuScreen {
   private static final int ROLE = 4;
   private static final int NAME = 2;
   private static final int COLOR = 6;
   private static final int DESCRIPTION = 8;
   /** Lo que cabe en el cuadro de texto, y en una línea del libro. */
   private static final int DESCRIPTION_MAX = 50;
   private static final int EVERYDAY_LABEL = 18;
   private static final int EVERYDAY_FIRST = 19;
   private static final int ADMIN_LABEL = 27;
   private static final int ADMIN_FIRST = 28;
   private static final int ADMIN_SECOND = 37;
   private static final int ADMIN_PER_ROW = 8;
   private static final int BACK = 45;
   private static final int DELETE = 53;

   private final String roleId;

   public RoleEditScreen(String roleId) {
      this.roleId = roleId;
   }

   @Override
   public void build(NationMenu menu, Organization org) {
      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      NationRole role = org.roles().get(this.roleId);
      if (role == null) {
         menu.show(new RolesScreen());
         return;
      }

      menu.container().setItem(ROLE, Icons.titled(Icons.roleItem(role), role.coloured(),
         List.of("§8Posición " + (role.rank + 1) + " de " + org.roles().size(),
            "§7" + role.permissions.size() + " permisos encendidos",
            "",
            role.isBuiltin() ? "§8Es un rol de base: no se puede borrar" : "§7Rol propio de " + NationMenu.theNoun(org),
            "",
            "§eClic con un objeto en la mano para usarlo de icono",
            "§7Clic derecho para dejar el de siempre")));

      menu.container().setItem(NAME, Icons.of(Items.NAME_TAG, "§fNombre",
         "§7Ahora: " + role.coloured(),
         "", "§eClic para cambiarlo"));
      menu.container().setItem(COLOR, Icons.of(Items.CYAN_DYE, "§fColor",
         "§7Ahora: §" + role.color + "el de este texto",
         "", "§eClic para elegir otro"));

      menu.container().setItem(DESCRIPTION, Icons.of(Items.BOOK, "§fDescripción",
         role.description == null ? "§8Sin descripción" : "§7" + role.description,
         "", "§eClic para escribirla", "§7Clic derecho para quitarla"));

      if (!role.isBuiltin()) {
         menu.container().setItem(DELETE, Icons.minusHead("§cBorrar el rol",
            List.of("§7Quien lo lleve pasa a Miembro.", "", "§cClic para borrarlo")));
      }

      menu.container().setItem(EVERYDAY_LABEL, Icons.of(Items.WOODEN_PICKAXE, "§aDía a día",
         "§7Lo que lleva cualquiera de " + NationMenu.theNoun(org),
         "§7para poder vivir en ella."));
      List<? extends Permission> everyday = Permission.everyday(org.permissionCatalog());
      for (int i = 0; i < everyday.size(); i++) {
         menu.container().setItem(EVERYDAY_FIRST + i, toggle(role, everyday.get(i)));
      }

      menu.container().setItem(ADMIN_LABEL, Icons.of(Items.NETHERITE_INGOT, "§6Administración",
         "§7Lo que decide por los demás.",
         "§7Se reparte con cuentagotas."));
      List<? extends Permission> admin = Permission.administration(org.permissionCatalog());
      for (int i = 0; i < admin.size(); i++) {
         menu.container().setItem(adminSlot(i), toggle(role, admin.get(i)));
      }

      menu.container().setItem(BACK, Icons.back());
   }

   private static int adminSlot(int index) {
      return index < ADMIN_PER_ROW ? ADMIN_FIRST + index : ADMIN_SECOND + (index - ADMIN_PER_ROW);
   }

   private static ItemStack toggle(NationRole role, Permission permission) {
      boolean on = role.has(permission);
      return Icons.of(on ? Items.LIME_DYE : Items.GRAY_DYE, (on ? "§a✔ " : "§8✘ ") + permission.label(),
         on ? "§7Lo tiene" : "§8No lo tiene",
         "", "§eClic para cambiarlo");
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (slot == BACK) {
         menu.show(new RolesScreen());
         return;
      }

      NationRole role = org.roles().get(this.roleId);
      if (role == null || !Protection.hasPermission(menu.state(), org, player.getUUID(), Permission.ROLES)) {
         menu.show(new RolesScreen());
         return;
      }

      // El rol propio y los de encima no se tocan, y el líder no se toca nunca.
      if (role.isLeader() || role.rank <= RolesScreen.viewerRank(menu, org)) {
         player.sendSystemMessage(Msg.err("warmod.nation.role.err.above"));
         menu.show(new RolesScreen());
         return;
      }

      if (slot == ROLE) {
         this.setIcon(menu, role, button, player);
         return;
      }

      if (slot == COLOR) {
         menu.show(new RoleColorScreen(this.roleId));
         return;
      }

      if (slot == DESCRIPTION) {
         if (button == 1) {
            role.description = null;
            menu.state().markChanged();
            menu.refresh();
            return;
         }

         var state = menu.state();
         var painter = menu.painter();
         String origin = menu.originId();
         String id = this.roleId;
         Runnable back = () -> NationMenu.open(state, painter, player, org, new RoleEditScreen(id), origin);
         TextPrompt.open(player, "Descripción del rol", role.description == null ? "" : role.description,
            List.of("§7Para qué es el rol, en una frase"), text -> {
               String trimmed = text.trim();
               NationRole current = org.roles().get(id);
               if (current != null) {
                  current.description = trimmed.isEmpty() ? null
                     : trimmed.length() > DESCRIPTION_MAX ? trimmed.substring(0, DESCRIPTION_MAX) : trimmed;
                  state.markChanged();
               }

               back.run();
            }, back);
         return;
      }

      if (slot == DELETE && !role.isBuiltin()) {
         menu.state().deleteRole(org, role.id);
         player.sendSystemMessage(Msg.ok("warmod.nation.role.deleted", role.displayName));
         menu.show(new RolesScreen());
         return;
      }

      if (slot == NAME) {
         var state = menu.state();
         var painter = menu.painter();
         String origin = menu.originId();
         String id = this.roleId;
         Runnable back = () -> NationMenu.open(state, painter, player, org, new RoleEditScreen(id), origin);
         TextPrompt.open(player, "Nombre del rol", role.displayName, List.of("§7Escribe el nombre nuevo"), name -> {
            if (!state.renameRole(org, id, name)) {
               player.sendSystemMessage(Msg.err("warmod.nation.role.create.err", name.trim()));
            }

            back.run();
         }, back);
         return;
      }

      Permission picked = permissionAt(org, slot);
      if (picked != null) {
         menu.state().toggleRolePermission(org, role.id, picked);
         menu.refresh();
      }
   }

   /** El objeto del rol sale de lo que el jugador lleve en la mano, que es lo más directo. */
   private void setIcon(NationMenu menu, NationRole role, int button, ServerPlayer player) {
      if (button == 1) {
         role.icon = null;
         menu.state().markChanged();
         menu.refresh();
         return;
      }

      ItemStack held = player.getMainHandItem();
      if (held.isEmpty()) {
         player.sendSystemMessage(Msg.err("warmod.nation.role.icon.empty_hand"));
         return;
      }

      role.icon = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
      menu.state().markChanged();
      menu.refresh();
   }

   private static Permission permissionAt(Organization org, int slot) {
      List<? extends Permission> everyday = Permission.everyday(org.permissionCatalog());
      int index = slot - EVERYDAY_FIRST;
      if (index >= 0 && index < everyday.size()) {
         return everyday.get(index);
      }

      List<? extends Permission> admin = Permission.administration(org.permissionCatalog());
      for (int i = 0; i < admin.size(); i++) {
         if (adminSlot(i) == slot) {
            return admin.get(i);
         }
      }

      return null;
   }
}
