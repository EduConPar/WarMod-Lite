package com.warmod.menu;

import com.warmod.domain.Organization;
import com.warmod.domain.Permission;
import com.warmod.domain.NationRole;
import com.warmod.i18n.Msg;
import com.warmod.protection.Protection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Los roles de la nación, de arriba abajo.
 *
 * <p>El orden de la lista <i>es</i> la jerarquía, así que se enseña tal cual y se mueve con clic
 * derecho e izquierdo del ratón sobre los propios roles. El líder abre la lista y no se mueve de
 * ahí: es el rango cero y nadie se le pone encima.
 */
public class RolesScreen implements MenuScreen {
   private static final int BACK = 45;
   private static final int NEW_ROLE = 8;
   private static final int FIRST = 9;
   private static final int SLOTS = 27;

   private final List<String> shown = new ArrayList<>();

   @Override
   public void build(NationMenu menu, Organization org) {
      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      this.shown.clear();
      int viewerRank = viewerRank(menu, org);

      menu.container().setItem(4, Icons.of(Items.WRITABLE_BOOK, "§dRoles de " + org.displayName(),
         "§7" + org.roles().size() + " roles, de arriba abajo",
         "",
         "§7Cuanto más arriba, más manda. Solo tocas",
         "§7los que están por debajo del tuyo: ni el",
         "§7propio ni ninguno de encima.",
         "",
         "§8El líder lo puede todo y no se edita ni se borra.",
         "§8El miembro no se borra, pero sus permisos sí se cambian."));

      menu.container().setItem(NEW_ROLE, Icons.plusHead("§aNuevo rol",
         List.of("§7Nace abajo del todo y sin permisos.",
            "§7Súbelo y repártele lo que quieras.",
            "", "§eClic para ponerle nombre")));

      List<ItemStack> cards = new ArrayList<>();
      for (NationRole role : org.rolesByRank()) {
         this.shown.add(role.id);
         boolean editable = role.rank > viewerRank && !role.isLeader();
         List<String> lore = new ArrayList<>();
         lore.add("§8Posición " + (role.rank + 1) + " de " + org.roles().size());
         lore.add("§7" + countWith(org, role) + " con este rol");
         lore.add("§7" + (role.isLeader() ? org.permissionCatalog().size() : role.permissions.size()) + " permisos");
         lore.add("");
         if (role.isLeader()) {
            lore.add("§8El líder lo puede todo: no se edita");
         } else if (!editable) {
            lore.add("§8No está por debajo de tu rol");
         } else {
            lore.add("§eClic para editarlo");
            lore.add("§eMayúsculas + clic para subirlo un puesto");
            lore.add("§eMayúsculas + clic derecho para bajarlo");
         }

         cards.add(Icons.titled(Icons.roleItem(role), role.coloured(), lore));
      }

      for (int i = 0; i < cards.size() && i < SLOTS; i++) {
         menu.container().setItem(FIRST + i, cards.get(i));
      }

      menu.container().setItem(BACK, Icons.back());
   }

   private static int countWith(Organization org, NationRole role) {
      if (role.isLeader()) {
         return org.leaders().size();
      }

      int n = 0;
      for (UUID id : org.members()) {
         if (org.roleOf(id).id.equals(role.id)) {
            n++;
         }
      }

      return n;
   }

   static int viewerRank(NationMenu menu, Organization org) {
      UUID viewer = menu.player().getUUID();
      if (!org.isInhabitant(viewer) && menu.state().canGovern(viewer, org)) {
         return 0;
      }

      return org.roleOf(viewer).rank;
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (slot == BACK) {
         // Una compañía vuelve a los miembros de su libro.
         menu.show(org instanceof com.warmod.domain.Company ? new CompanyMembersScreen() : new MembersScreen());
         return;
      }

      if (!Protection.hasPermission(menu.state(), org, player.getUUID(), Permission.ROLES)) {
         return;
      }

      if (slot == NEW_ROLE) {
         var state = menu.state();
         var painter = menu.painter();
         String origin = menu.originId();
         Runnable back = () -> NationMenu.open(state, painter, player, org, new RolesScreen(), origin);
         TextPrompt.open(player, "Nombre del rol", "", List.of("§7Escribe cómo se llamará", "§7y recoge el resultado"), name -> {
            if (state.createRole(org, name).isEmpty()) {
               player.sendSystemMessage(Msg.err("warmod.nation.role.create.err", name.trim()));
            } else {
               player.sendSystemMessage(Msg.ok("warmod.nation.role.create.ok", name.trim()));
            }

            back.run();
         }, back);
         return;
      }

      int index = slot - FIRST;
      if (index < 0 || index >= this.shown.size()) {
         return;
      }

      NationRole role = org.roles().get(this.shown.get(index));
      if (role == null || role.isLeader() || role.rank <= viewerRank(menu, org)) {
         return;
      }

      // Editar es lo que se hace al entrar aquí, así que se queda con el clic a secas. Mover pide
      // mayúsculas: es un ajuste fino y así no se cambia la jerarquía sin querer al abrir un rol.
      if (input != ClickType.QUICK_MOVE) {
         menu.show(new RoleEditScreen(role.id));
         return;
      }

      menu.state().moveRole(org, role.id, button == 0);
      menu.refresh();
   }
}
