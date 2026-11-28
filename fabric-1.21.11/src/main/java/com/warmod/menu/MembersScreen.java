package com.warmod.menu;

import com.warmod.domain.Organization;
import com.warmod.domain.Permission;
import com.warmod.domain.NationRole;
import com.warmod.i18n.Msg;
import com.warmod.protection.Protection;
import com.warmod.state.WarState;
import com.warmod.util.PlayerNames;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * La gente de la nación: una cabeza por cada uno, con el nombre que se le lee en el chat y el rol
 * que lleva.
 *
 * <p>Ascender y degradar no son dos acciones distintas de cambiar el rol, son la misma, así que el
 * clic abre la lista de roles que quien mira puede repartir. Y solo se reparten los que están por
 * debajo del suyo: nadie se asciende a sí mismo ni toca a un igual.
 */
public class MembersScreen implements MenuScreen {
   private static final int BACK = 45;
   private static final int ROLES = 53;
   private static final int FIRST = 9;
   private static final int SLOTS = 27;

   private final List<UUID> shown = new ArrayList<>();

   @Override
   public void build(NationMenu menu, Organization org) {
      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      this.shown.clear();
      MinecraftServer server = menu.player().level().getServer();
      boolean canManage = Protection.hasPermission(menu.state(), org, menu.player().getUUID(), Permission.MEMBERS_MANAGE);

      menu.container().setItem(4, Icons.of(Items.PLAYER_HEAD, "§bGente de " + org.displayName(),
         "§7" + (org.leaders().size() + org.members().size()) + " en total",
         "§7" + org.leaders().size() + " con el rol de líder",
         "",
         canManage ? "§eClic para cambiarle el rol a alguien" : "§8Solo puedes mirar",
         canManage ? "§cClic derecho para expulsarlo" : ""));

      if (Protection.hasPermission(menu.state(), org, menu.player().getUUID(), Permission.ROLES)) {
         menu.container().setItem(ROLES, Icons.of(Items.WRITABLE_BOOK, "§dRoles",
            "§7Crear roles, repartir permisos",
            "§7y ordenar la jerarquía",
            "", "§eClic para abrirlos"));
      }

      List<ItemStack> cards = new ArrayList<>();
      for (UUID id : org.leaders()) {
         this.add(cards, menu, org, server, id, canManage);
      }

      for (UUID id : org.members()) {
         this.add(cards, menu, org, server, id, canManage);
      }

      for (int i = 0; i < cards.size() && i < SLOTS; i++) {
         menu.container().setItem(FIRST + i, cards.get(i));
      }

      menu.container().setItem(BACK, Icons.back());
   }

   private void add(List<ItemStack> cards, NationMenu menu, Organization org, MinecraftServer server, UUID id, boolean canManage) {
      if (cards.size() >= SLOTS) {
         return;
      }

      this.shown.add(id);
      NationRole role = org.roleOf(id);
      boolean online = server != null && server.getPlayerList().getPlayer(id) != null;
      List<String> lore = new ArrayList<>();
      lore.add("§7Rol: " + role.coloured());
      lore.add(online ? "§aConectado" : "§8Desconectado");
      lore.add("");
      if (!canManage) {
         lore.add("§8No puedes cambiarle nada");
      } else if (!this.outranks(menu, org, id)) {
         lore.add("§8Su rol no está por debajo del tuyo");
      } else {
         lore.add("§eClic para cambiarle el rol");
         lore.add("§cClic derecho para expulsarlo");
      }

      cards.add(Icons.playerHead(id, PlayerNames.chatName(server, id), lore));
   }

   /** ¿Manda quien mira sobre este otro? Solo se toca a quien lleva un rol más bajo. */
   private boolean outranks(NationMenu menu, Organization org, UUID target) {
      UUID viewer = menu.player().getUUID();
      if (viewer.equals(target)) {
         return false;
      }

      // Quien gobierna desde la capital manda sobre toda la colonia.
      if (!org.isInhabitant(viewer) && menu.state().canGovern(viewer, org)) {
         return true;
      }

      return org.roleOf(viewer).rank < org.roleOf(target).rank;
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (slot == BACK) {
         menu.show(menu.home());
         return;
      }

      if (slot == ROLES) {
         if (Protection.hasPermission(menu.state(), org, player.getUUID(), Permission.ROLES)) {
            menu.show(new RolesScreen());
         }

         return;
      }

      int index = slot - FIRST;
      if (index < 0 || index >= this.shown.size()) {
         return;
      }

      UUID target = this.shown.get(index);
      if (!Protection.hasPermission(menu.state(), org, player.getUUID(), Permission.MEMBERS_MANAGE) || !this.outranks(menu, org, target)) {
         return;
      }

      if (button == 1) {
         WarState.KickResult result = menu.state().kick(org, target);
         MinecraftServer server = player.level().getServer();
         if (result == WarState.KickResult.OK) {
            player.sendSystemMessage(Msg.ok("warmod.nation.kick.ok", PlayerNames.plain(server, target), org.displayName()));
         } else if (result == WarState.KickResult.MERCENARY) {
            player.sendSystemMessage(Msg.err("warmod.contract.err.mercenary_kick", PlayerNames.plain(server, target)));
         } else if (result == WarState.KickResult.IS_LEADER) {
            player.sendSystemMessage(Msg.err("warmod.nation.kick.is_leader", PlayerNames.plain(server, target)));
         }

         menu.refresh();
         return;
      }

      menu.show(new RolePickScreen(target));
   }
}
