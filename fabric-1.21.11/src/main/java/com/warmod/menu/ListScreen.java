package com.warmod.menu;

import com.warmod.domain.NationPermission;
import com.warmod.domain.Zone;
import com.warmod.i18n.Msg;
import com.warmod.state.WarState;
import com.warmod.war.RegionMap;
import com.warmod.war.RegionPainter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Las cuatro pantallas de listado —regiones, colonias, garantías y roles— comparten esqueleto:
 * una rejilla de fichas con una acción por clic. Tenerlas en una sola clase evita repetir cuatro
 * veces el mismo armazón de paginado, botón de volver y relleno.
 */
public class ListScreen extends ZoneScreen {
   public enum Kind {
      REGIONS,
      COLONIES,
      GUARANTEES
   }

   private static final int BACK = 45;
   private static final int NEW_REGION = 8;
   private static final int FIRST = 9;
   private static final int SLOTS = 27;

   private final Kind kind;
   private final List<String> keys = new ArrayList<>();

   public ListScreen(Kind kind) {
      this.kind = kind;
   }

   @Override
   public void build(NationMenu menu, Zone zone) {
      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      this.keys.clear();
      WarState state = menu.state();
      List<ItemStack> cards = new ArrayList<>();

      switch (this.kind) {
         case REGIONS -> {
            boolean atWar = state.isAtWar(zone.id);
            List<String> head = new ArrayList<>();
            head.add("§7" + zone.chunks.size() + " chunks repartidos en " + zone.regions.size() + " regiones");
            head.add("§7Capital: §f" + (zone.capitalRegion == null ? "sin fijar" : zone.capitalRegion));
            head.add("");
            head.add("§7La capital es lo que se juega en la guerra:");
            head.add("§7mientras el enemigo la tenga tomada, toda");
            head.add("§7tu gente pelea con §cDebilidad§7, y si la");
            head.add("§7pierdes del todo la sigue arrastrando hasta");
            head.add("§7que recuperes una región y la nombres capital.");
            head.add("");
            if (atWar) {
               head.add("§cEn guerra: no se toca el territorio,");
               head.add("§cni las regiones, ni la capital.");
            } else {
               head.add("§eClic en una región para seleccionarla");
               head.add("§eClic derecho para hacerla capital");
            }

            menu.container().setItem(4, Icons.titled(Items.FILLED_MAP, "§bRegiones de " + zone.displayName, head));

            if (!atWar) {
               menu.container().setItem(NEW_REGION, Icons.plusHead("§aNueva región",
               List.of("§7Se crea vacía y luego se llena:",
                  "§7selecciónala y pinta o usa el mapa.",
                  "",
                  "§8La primera que crees será la capital",
                  "§eClic para ponerle nombre")));
            }

            for (Entry<String, java.util.Set<Long>> e : zone.regions.entrySet()) {
               boolean capital = e.getKey().equals(zone.capitalRegion);
               boolean empty = e.getValue().isEmpty();
               this.keys.add(e.getKey());

               List<String> lore = new ArrayList<>();
               lore.add(empty ? "§8Todavía sin chunks" : "§7" + e.getValue().size() + " chunks");
               lore.add(capital ? "§6Es la capital" : "§8No es la capital");
               lore.add("");
               if (atWar) {
                  lore.add("§cEn guerra no se reparte territorio");
               } else {
                  lore.add("§eClic para abrir su mapa de chunks");
                  lore.add(capital ? "§8Ya es la capital" : "§eClic derecho para hacerla capital");
               }

               cards.add(Icons.titled(capital ? Items.GOLDEN_HELMET : (empty ? Items.PAPER : Items.MAP), (capital ? "§6★ " : "§f") + e.getKey(), lore));
            }
         }
         case COLONIES -> {
            // Siendo colonia, el apartado no puede quedarse en «0 colonias»: lo que interesa ver es
            // el bloque al que se pertenece, con la capital arriba y todas las hermanas debajo.
            Zone head = zone.isColony() ? state.zone(zone.parentZoneId).orElse(zone) : zone;
            boolean own = head.id.equals(zone.id);
            var registries = menu.player().level().registryAccess();

            menu.container().setItem(4, Icons.banner(head.banner, registries,
               (own ? "§6Colonias de " : "§6Capital: §f") + head.displayName,
               List.of("§7" + state.coloniesOf(head.id).size() + " colonias",
                  "§7" + head.chunks.size() + " chunks",
                  "",
                  own ? "§7Naciones que dependen de esta" : "§7La nación de la que dependes")));

            for (Zone colony : state.coloniesOf(head.id)) {
               boolean self = colony.id.equals(zone.id);
               this.keys.add(colony.id);
               List<String> lore = new ArrayList<>();
               lore.add("§7" + colony.chunks.size() + " chunks · " + colony.members.size() + " miembros");
               lore.add(self ? "§8Eres tú" : "§8Colonia de " + head.displayName);
               lore.add("");
               if (menu.state().canGovern(player(menu), colony)) {
                  lore.add("§eClic para administrarla");
                  lore.add("§cClic derecho para liberarla");
               } else {
                  lore.add("§8No la gobiernas");
               }

               cards.add(Icons.banner(colony.banner, registries, (self ? "§a" : "§f") + colony.displayName, lore));
            }
         }
         case GUARANTEES -> {
            var flags = menu.player().level().registryAccess();
            menu.container().setItem(4, Icons.of(Items.SHIELD, "§fGarantías",
               "§7Naciones cuya independencia proteges",
               "",
               "§7Si alguien le declara la guerra a una",
               "§7nación que garantizas, entras en esa",
               "§7guerra del lado del defensor sin tener",
               "§7que declarar nada: la garantía te mete",
               "§7sola en cuanto empieza.",
               "",
               "§8Garantizar no protege de tus propias guerras."));

            for (Zone target : state.guaranteedBy(zone.id)) {
               this.keys.add(target.id);
               cards.add(Icons.banner(target.banner, flags, "§f" + target.displayName,
                  List.of("§7" + target.chunks.size() + " chunks · " + target.members.size() + " miembros",
                     "§7Su independencia la garantizas tú",
                     "", "§cClic para retirar la garantía")));
            }
         }
      }

      for (int i = 0; i < cards.size() && i < SLOTS; i++) {
         menu.container().setItem(FIRST + i, cards.get(i));
      }

      menu.container().setItem(BACK, Icons.back());
   }

   @Override
   public void onClick(NationMenu menu, Zone zone, int slot, int button, ClickType input, ServerPlayer player) {
      if (slot == BACK) {
         menu.show(new MainScreen());
         return;
      }

      if (slot == NEW_REGION && this.kind == Kind.REGIONS) {
         if (menu.state().isAtWar(zone.id)) {
            player.sendSystemMessage(Msg.err("warmod.nation.err.at_war", zone.displayName));
         } else if (Protectionable(menu, zone, player, NationPermission.REGIONS)) {
            WarState state = menu.state();
            RegionPainter painter = menu.painter();
            String origin = menu.originId();
            TextPrompt.open(
               player,
               "Nombre de la región",
               "",
               List.of("§7Escribe cómo se llamará", "§7y recoge el resultado"),
               name -> {
                  if (state.createRegion(zone, name)) {
                     player.sendSystemMessage(Msg.ok("warmod.nation.region.create.ok", name.trim(), zone.displayName));
                     if (name.trim().equals(zone.capitalRegion)) {
                        player.sendSystemMessage(Msg.info("warmod.nation.region.create.capital", name.trim()));
                     }
                  } else {
                     player.sendSystemMessage(Msg.err("warmod.nation.region.create.err", name.trim()));
                  }

                  NationMenu.open(state, painter, player, zone, new ListScreen(Kind.REGIONS), origin);
               },
               () -> NationMenu.open(state, painter, player, zone, new ListScreen(Kind.REGIONS), origin)
            );
         }

         return;
      }

      int index = slot - FIRST;
      if (index < 0 || index >= this.keys.size()) {
         return;
      }

      String key = this.keys.get(index);
      switch (this.kind) {
         case REGIONS -> {
            if (menu.state().isAtWar(zone.id)) {
               player.sendSystemMessage(Msg.err("warmod.nation.err.at_war", zone.displayName));
            } else if (button == 1) {
               if (Protectionable(menu, zone, player, NationPermission.CUSTOMIZE)) {
                  menu.state().setCapitalRegion(zone, key);
                  menu.refresh();
               }
            } else if (Protectionable(menu, zone, player, NationPermission.REGIONS) && !DemoMenu.blocked(menu.state(), player)) {
               // Seleccionar una región abre su mapa y nada más: los chunks se eligen pulsando en el
               // mapa, uno a uno. El pincel pinta todo lo que se pisa, que es otra cosa y hay que
               // pedirla aparte con /nation region paint. Se cierra el cofre porque el mapa sale en
               // el chat y con el menú delante no se lee.
               player.closeContainer();
               RegionMap.send(menu.state(), player, zone, key);
            }
         }
         case COLONIES -> menu.state().zone(key).ifPresent(colony -> {
            if (!menu.state().canGovern(player.getUUID(), colony)
               || !Protectionable(menu, zone, player, NationPermission.COLONIES_MANAGE)) {
               return;
            }

            if (button == 1) {
               menu.state().zone(colony.parentZoneId).ifPresent(capital -> {
                  menu.state().detachColony(capital, colony);
                  player.sendSystemMessage(Msg.ok("warmod.nation.colony.detach.ok", colony.displayName, capital.displayName));
                  notify(player, colony.leaders, Msg.info("warmod.nation.colony.detach.ok", colony.displayName, capital.displayName));
               });
               menu.refresh();
            } else {
               // Administrar una colonia no obliga a estar dentro de ella: se abre su propio menú,
               // recordando de dónde se vino para que haya por dónde volver.
               NationMenu.open(menu.state(), menu.painter(), player, colony, new MainScreen(), zone.id);
            }
         });
         case GUARANTEES -> {
            if (Protectionable(menu, zone, player, NationPermission.GUARANTEES_MANAGE)) {
               menu.state().zone(key).ifPresent(target -> {
                  if (menu.state().removeGuarantee(zone, target) == WarState.GuaranteeResult.OK) {
                     player.sendSystemMessage(Msg.ok("warmod.nation.guarantee.removed", zone.displayName, target.displayName));
                     // Quien deja de estar garantizado tiene que enterarse: es lo que decide si su
                     // independencia sigue cubierta o no.
                     notify(player, target.leaders, Msg.info("warmod.nation.guarantee.removed_notice", zone.displayName, target.displayName));
                  }
               });
               menu.refresh();
            }
         }
      }
   }

   /** El dueño del menú, para poder mirar permisos mientras se pintan las fichas. */
   private static java.util.UUID player(NationMenu menu) {
      return menu.player().getUUID();
   }

   private static void notify(ServerPlayer from, java.util.Collection<java.util.UUID> ids, net.minecraft.network.chat.Component message) {
      net.minecraft.server.MinecraftServer server = from.level().getServer();
      if (server == null) {
         return;
      }

      for (java.util.UUID id : ids) {
         ServerPlayer target = server.getPlayerList().getPlayer(id);
         if (target != null) {
            target.sendSystemMessage(message);
         }
      }
   }

   private static boolean Protectionable(NationMenu menu, Zone zone, ServerPlayer player, NationPermission permission) {
      return com.warmod.protection.Protection.hasPermission(menu.state(), zone, player.getUUID(), permission);
   }

   /**
    * Las acciones que necesitan escribir texto no caben en un cofre, así que el menú deja el comando
    * preparado en el chat en vez de fingir que puede pedirlo.
    */
   static Component suggest(String label, String command) {
      return Component.literal("§e" + label + ": ")
         .append(Component.literal("§f" + command).withStyle(s -> s.withUnderlined(true).withClickEvent(new SuggestCommand(command))));
   }
}
