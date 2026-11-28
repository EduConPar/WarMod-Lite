package com.warmod.menu;

import com.warmod.domain.NationPermission;
import com.warmod.domain.Zone;
import com.warmod.protection.Protection;
import com.warmod.state.WarState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** La portada del menú: el resumen de la nación y la puerta a cada apartado. */
public class MainScreen extends ZoneScreen {
   static final int INFO = 4;
   static final int PROTECTION = 20;
   static final int REGIONS = 21;
   static final int COLONIES = 22;
   static final int GUARANTEES = 23;
   static final int MEMBERS = 24;
   static final int CUSTOMIZE = 31;
   static final int MAIL = 32;
   static final int CONTRACTS = 30;
   static final int MERCENARIES = 33;
   static final int BACK = 45;

   @Override
   public void build(NationMenu menu, Zone zone) {
      WarState state = menu.state();
      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      menu.container().setItem(INFO, infoIcon(menu, zone));

      // Solo aparece cuando se ha entrado desde otra nación: para el dueño del menú, esta es la
      // pantalla de inicio y no hay adónde volver.
      menu.origin()
         .ifPresent(
            origin -> menu.container()
               .setItem(BACK, Icons.of(Items.ARROW, "§7← Volver a " + origin.displayName,
                  "§7Estás administrando " + zone.displayName,
                  "§7desde " + origin.displayName + ".",
                  "", "§eClic para volver a sus colonias"))
         );

      menu.container()
         .setItem(REGIONS, Icons.of(Items.FILLED_MAP, "§bRegiones y territorio",
            "§7" + zone.chunks.size() + " chunks · " + zone.regions.size() + " regiones",
            "§7Capital: " + (zone.capitalRegion == null ? "sin fijar" : zone.capitalRegion),
            "", "§eClic para ver y elegir capital"));

      String colonyLine = zone.isColony()
         ? state.zone(zone.parentZoneId).map(c -> "§7Colonia de §f" + c.displayName).orElse("§7Colonia")
         : "§7" + state.coloniesOf(zone.id).size() + " colonias · §7Nación independiente";
      if (Protection.hasPermission(state, zone, menu.player().getUUID(), NationPermission.COLONIES_VIEW)) {
      menu.container()
         .setItem(COLONIES, Icons.of(Items.LEAD, "§6Colonias",
            colonyLine,
            zone.isColony() ? "§7Verás la capital y el resto de colonias" : "§7Naciones que dependen de esta",
            "", "§eClic para gestionarlas"));
      }

      if (Protection.hasPermission(state, zone, menu.player().getUUID(), NationPermission.GUARANTEES_VIEW)) {
         menu.container()
            .setItem(GUARANTEES, Icons.of(Items.SHIELD, "§fGarantías",
               "§7Proteges la independencia de otras naciones",
               "", "§eClic para verlas"));
      }

      if (Protection.hasPermission(state, zone, menu.player().getUUID(), NationPermission.MEMBERS_VIEW)) {
      menu.container()
         .setItem(MEMBERS, Icons.of(Items.PLAYER_HEAD, "§dJugadores y roles",
            "§7" + (zone.leaders.size() + zone.members.size()) + " personas · " + zone.roles.size() + " roles",
            "§7Quién es quién y qué puede hacer cada uno",
            "", "§eClic para verlos"));
      }

      if (Protection.hasPermission(state, zone, menu.player().getUUID(), NationPermission.CUSTOMIZE)) {
      menu.container()
         .setItem(CUSTOMIZE, Icons.of(Items.PAINTING, "§5Personalización",
            "§7Nombre, colores y estandarte",
            "", "§eClic para cambiarlos"));
      }

      if (Protection.hasPermission(state, zone, menu.player().getUUID(), NationPermission.MAIL)) {
         menu.container().setItem(MAIL, mailIcon(zone.id, com.warmod.mail.MailAddress.Kind.NATION));
      }

      if (com.warmod.contract.ContractService.get().canContractFor(menu.player().getUUID(), zone)) {
         menu.container().setItem(CONTRACTS, contractsIcon(state, state.contracts().ofNation(zone.id), com.warmod.domain.Contract.Side.NATION));
      }

      menu.container().setItem(MERCENARIES, Icons.of(Items.IRON_SWORD, "§6Mercenarios",
         "§7" + state.companies().all().size() + " compañías en el servidor",
         "§7Ver quiénes son y escribirles",
         "", "§eClic para verlas"));
   }

   /** El botón del correo de una organización, con lo que tenga sin leer. */
   static ItemStack mailIcon(String id, com.warmod.mail.MailAddress.Kind kind) {
      com.warmod.mail.MailService mail = com.warmod.mail.MailService.get();
      String key = new com.warmod.mail.MailAddress(kind, id).key();
      long unread = mail.book().threadsFor(java.util.Set.of(key)).stream().mapToLong(t -> t.unreadCount(key)).sum();
      return Icons.of(unread > 0 ? Items.WRITABLE_BOOK : Items.BOOK, "§6Correo",
         unread > 0 ? "§e" + unread + " mensajes sin leer" : "§7Nada sin leer",
         "§7Hilos con jugadores, naciones,",
         "§7facciones y compañías",
         "", "§eClic para abrirlo");
   }

   /** El botón de contratos, con lo que esté esperando respuesta. */
   static ItemStack contractsIcon(WarState state, List<com.warmod.domain.Contract> contracts, com.warmod.domain.Contract.Side side) {
      long waiting = contracts.stream().filter(c -> c.status == com.warmod.domain.Contract.Status.NEGOTIATING && c.turn() == side).count();
      long active = contracts.stream().filter(c -> c.status == com.warmod.domain.Contract.Status.ACTIVE).count();
      return Icons.of(waiting > 0 ? Items.WRITABLE_BOOK : Items.MAP, "§6Contratos",
         waiting > 0 ? "§e" + waiting + " ofertas esperan respuesta" : "§7Nada esperando respuesta",
         "§7" + active + " en vigor",
         "", "§eClic para verlos");
   }

   /** Abre el buzón de una organización, con vuelta a su menú. */
   static void openMail(NationMenu menu, ServerPlayer player, com.warmod.domain.Organization org, com.warmod.mail.MailAddress.Kind kind) {
      WarState state = menu.state();
      var painter = menu.painter();
      MailMenu.open(player, List.of(new com.warmod.mail.MailAddress(kind, org.id())), "Correo · " + org.displayName(),
         () -> NationMenu.open(state, painter, player, org));
   }

   /** El estandarte de la nación con todo lo que diría {@code /nation info} en el tooltip. */
   private ItemStack infoIcon(NationMenu menu, Zone zone) {
      WarState state = menu.state();
      List<String> lore = new ArrayList<>();
      lore.add("§8" + zone.id);
      lore.add("");
      lore.add("§7Capital: §f" + (zone.capitalRegion == null ? "sin fijar" : zone.capitalRegion));
      lore.add("§7Territorio: §f" + zone.chunks.size() + " chunks §7en §f" + zone.regions.size() + " regiones");
      lore.add("§7Líderes: §f" + zone.leaders.size() + "  §7Miembros: §f" + zone.members.size());

      if (zone.factionId != null) {
         state.faction(zone.factionId).ifPresent(f -> lore.add("§7Facción: §f" + f.displayName));
      }

      if (zone.isColony()) {
         state.zone(zone.parentZoneId).ifPresent(c -> lore.add("§7Colonia de: §f" + c.displayName));
      }

      int colonies = state.coloniesOf(zone.id).size();
      if (colonies > 0) {
         lore.add("§7Colonias: §f" + colonies);
      }

      lore.add("");
      if (zone.isAbandoned()) {
         lore.add("§cAbandonada §7— nadie la gobierna");
      }

      return Icons.banner(zone.banner, menu.player().level().registryAccess(), "§f" + zone.displayName, lore);
   }

   @Override
   public void onClick(NationMenu menu, Zone zone, int slot, int button, ClickType input, ServerPlayer player) {
      WarState state = menu.state();
      if (slot == BACK) {
         menu.origin().ifPresent(origin -> NationMenu.open(state, menu.painter(), player, origin, new ListScreen(ListScreen.Kind.COLONIES)));
         return;
      }

      switch (slot) {
         case REGIONS -> menu.show(new ListScreen(ListScreen.Kind.REGIONS));
         case COLONIES -> menu.show(new ListScreen(ListScreen.Kind.COLONIES));
         case GUARANTEES -> menu.show(new ListScreen(ListScreen.Kind.GUARANTEES));
         case MEMBERS -> menu.show(new MembersScreen());
         case CUSTOMIZE -> menu.show(new CustomizeScreen());
         case CONTRACTS -> {
            if (com.warmod.contract.ContractService.get().canContractFor(player.getUUID(), zone) && !DemoMenu.blocked(state, player)) {
               var painter = menu.painter();
               ContractsMenu.open(player, state, zone, () -> NationMenu.open(state, painter, player, zone));
            }
         }
         case MERCENARIES -> {
            if (DemoMenu.blocked(state, player)) {
               return;
            }

            var painter = menu.painter();
            MercenariesMenu.open(player, state, zone, () -> NationMenu.open(state, painter, player, zone));
         }
         case MAIL -> {
            if (Protection.hasPermission(state, zone, player.getUUID(), NationPermission.MAIL) && !DemoMenu.blocked(state, player)) {
               openMail(menu, player, zone, com.warmod.mail.MailAddress.Kind.NATION);
            }
         }
         default -> {
         }
      }
   }
}
