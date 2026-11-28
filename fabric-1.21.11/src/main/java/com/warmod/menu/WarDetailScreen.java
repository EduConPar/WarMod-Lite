package com.warmod.menu;

import com.warmod.domain.WarRecord;
import com.warmod.domain.Zone;
import com.warmod.i18n.Msg;
import com.warmod.war.WarChronicle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Una guerra por dentro: quién contra quién, por qué, qué batallas hubo y qué pasó.
 *
 * <p>Los dos bandos van arriba y enfrentados, cada uno con su estandarte y el atacante marcado: es
 * lo primero que se quiere saber de una guerra y no debería haber que leerlo en una lista. Debajo,
 * las batallas en fila —una por batalla, con sus muertos— y los eventos en el tooltip de la crónica.
 *
 * <p>El libro tiene su propio hueco porque es el único sitio del menú del que sale algo: si un
 * administrador subió una crónica escrita, se la lleva; si no, se lleva la plantilla generada para
 * escribirla y pedir que la suban.
 */
public class WarDetailScreen implements WarScreen {
   private static final int ATTACKER = 11;
   private static final int VERSUS = 13;
   private static final int DEFENDER = 15;
   private static final int CASUS = 22;
   private static final int BATTLES = 30;
   private static final int EVENTS = 32;
   private static final int BOOK = 40;
   private static final int BACK = 45;

   private final String warId;
   private final int fromPage;

   public WarDetailScreen(String warId, int fromPage) {
      this.warId = warId;
      this.fromPage = fromPage;
   }

   @Override
   public void build(WarMenu menu) {
      for (int i = 0; i < WarMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      WarRecord record = menu.state().historyOf(this.warId).orElse(null);
      if (record == null) {
         menu.show(new WarListScreen(this.fromPage));
         return;
      }

      RegistryAccess registries = menu.player().level().registryAccess();
      boolean ongoing = record.endedAt == 0L;

      menu.container().setItem(4, Icons.of(Items.WRITTEN_BOOK, (ongoing ? "§c" : "§6") + record.name,
         ongoing ? "§c▶ En curso" : "§8Terminada",
         "§7Empezó: §f" + WarChronicle.formatWhen(record.startedAtServerDate, record.startedAt),
         ongoing ? "§8—" : "§7Acabó: §f" + WarChronicle.formatWhen(record.endedAtServerDate, record.endedAt),
         "",
         record.winner != null && !record.winner.isBlank() ? "§6Venció: §f" + record.winner : "§8Sin vencedor declarado",
         "§7" + record.totalDeaths + " muertos en total"));

      menu.container().setItem(ATTACKER, side(menu, registries, record.attackerId, record.attackerName, true, record));
      menu.container().setItem(DEFENDER, side(menu, registries, record.defenderId, record.defenderName, false, record));
      menu.container().setItem(VERSUS, Icons.of(Items.IRON_SWORD, "§7contra",
         record.independence ? "§6Guerra de independencia" : "§8Guerra entre naciones",
         record.independence ? "§7Una colonia contra su capital" : ""));

      menu.container().setItem(CASUS, Icons.titled(Items.PAPER, "§eCasus belli", casusLore(record)));

      menu.container().setItem(BATTLES, battlesIcon(record));
      menu.container().setItem(EVENTS, eventsIcon(record));
      menu.container().setItem(BOOK, bookIcon(record));
      menu.container().setItem(BACK, Icons.back());
   }

   private static ItemStack battlesIcon(WarRecord record) {
      List<String> lore = new ArrayList<>();
      lore.add("§7" + record.battles.size() + (record.battles.size() == 1 ? " batalla" : " batallas"));
      lore.add("§c" + record.totalDeaths + " muertos en total");
      if (!record.battles.isEmpty()) {
         WarRecord.BattleRecord worst = record.battles.stream()
            .max(java.util.Comparator.comparingInt(WarBattlesScreen::intensity))
            .orElse(null);
         if (worst != null) {
            lore.add("");
            lore.add("§7La peor: §f" + (worst.name == null || worst.name.isBlank() ? "sin nombre" : worst.name));
         }
      }

      lore.add("");
      lore.add(record.battles.isEmpty() ? "§8Todavía no se ha peleado ninguna" : "§eClic para verlas una a una");
      return Icons.titled(Items.NETHERITE_SWORD, "§cBatallas", lore);
   }

   private static ItemStack eventsIcon(WarRecord record) {
      List<String> lore = new ArrayList<>();
      lore.add("§7" + record.events.size() + " sucesos anotados");
      lore.add("§7más las " + record.battles.size() + " batallas, en su día");
      lore.add("");
      lore.add(record.events.isEmpty() && record.battles.isEmpty()
         ? "§8No se anotó nada"
         : "§eClic para leerlo día a día");
      return Icons.titled(Items.BOOKSHELF, "§bLo que pasó", lore);
   }

   private static ItemStack side(WarMenu menu, RegistryAccess registries, String id, String name, boolean attacker, WarRecord record) {
      Zone zone = id == null ? null : menu.state().zone(id).orElse(null);
      List<String> lore = new ArrayList<>();
      lore.add(attacker ? "§cAtacante" : "§aDefensor");
      lore.add(attacker ? "§7Declaró la guerra" : "§7Se defendió");
      if (zone == null) {
         lore.add("");
         lore.add("§8Esta nación ya no existe");
      } else {
         lore.add("");
         lore.add("§7" + zone.chunks.size() + " chunks · " + zone.members.size() + " miembros");
      }

      if (!record.participants.isEmpty()) {
         lore.add("");
         lore.add("§8Participaron: " + String.join(", ", record.participants));
      }

      String title = (attacker ? "§c" : "§a") + (name == null ? "?" : name);
      return zone != null
         ? Icons.banner(zone.banner, registries, title, lore)
         : Icons.titled(attacker ? Items.RED_BANNER : Items.GREEN_BANNER, title, lore);
   }

   private static List<String> casusLore(WarRecord record) {
      List<String> lore = new ArrayList<>();
      if (record.casusBelli == null || record.casusBelli.isBlank()) {
         lore.add("§8No se anotó ninguno");
         return lore;
      }

      lore.add("§7El motivo con el que se declaró:");
      lore.add("");
      // El motivo lo escribe quien declara y puede ser largo: se parte para que quepa en el tooltip.
      for (String piece : wrap(record.casusBelli, 42)) {
         lore.add("§f" + piece);
      }

      return lore;
   }





   private static ItemStack bookIcon(WarRecord record) {
      if (record.book != null) {
         return Icons.of(Items.WRITTEN_BOOK, "§6« " + record.book.title + " »",
            "§7Escrita por §f" + record.book.author,
            "§7" + record.book.pages.size() + " páginas",
            "",
            "§eClic para llevarte una copia");
      }

      return Icons.of(Items.WRITABLE_BOOK, "§7Sin crónica escrita",
         "§7Nadie ha escrito todavía la historia",
         "§7de esta guerra.",
         "",
         "§eClic para llevarte una plantilla",
         "§7con el resumen ya volcado. Escríbela",
         "§7y pídele a un administrador que la suba",
         "§8con /war history " + record.warId + " upload");
   }

   /** Parte un texto largo por palabras, para que quepa en las líneas del tooltip. */
   private static List<String> wrap(String text, int width) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      for (String word : text.split("\\s+")) {
         if (line.length() > 0 && line.length() + 1 + word.length() > width) {
            out.add(line.toString());
            line.setLength(0);
         }

         if (line.length() > 0) {
            line.append(' ');
         }

         line.append(word);
      }

      if (line.length() > 0) {
         out.add(line.toString());
      }

      return out;
   }

   @Override
   public void onClick(WarMenu menu, int slot, int button, ClickType input, ServerPlayer player) {
      if (slot == BACK) {
         menu.show(new WarListScreen(this.fromPage));
         return;
      }

      if (slot == BATTLES) {
         menu.show(new WarBattlesScreen(this.warId, this.fromPage));
         return;
      }

      if (slot == EVENTS) {
         menu.show(new WarEventsScreen(this.warId, this.fromPage));
         return;
      }

      if (slot != BOOK) {
         return;
      }

      WarRecord record = menu.state().historyOf(this.warId).orElse(null);
      if (record == null) {
         menu.show(new WarListScreen(this.fromPage));
         return;
      }

      if (record.book != null) {
         WarChronicle.giveOrDrop(player, WarChronicle.writtenBook(record.book));
         player.sendSystemMessage(Msg.ok("warmod.war.history.book.taken", record.book.title));
         return;
      }

      WarChronicle.giveHistoryBook(player, record, WarChronicle.renderHistory(record));
      player.sendSystemMessage(Msg.ok("warmod.war.history.printed", record.name));
      player.sendSystemMessage(Msg.info("warmod.war.history.book.ask_admin", record.warId));
   }
}
