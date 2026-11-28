package com.warmod.menu;

import com.warmod.company.CompanyService;
import com.warmod.domain.Company;
import com.warmod.domain.CompanyPermission;
import com.warmod.domain.Organization;
import com.warmod.protection.Protection;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/**
 * El campamento: dónde está el nexo, plantarlo, retirarlo para moverlo y, cuando toque, asentarse como
 * nación. Es también el apartado «campamento» del libro de la compañía ({@link CompanyBook}): las
 * casillas de vida, coordenadas y estado son las que el libro enseña en la página derecha, y el
 * estandarte va en la de información para pintar el nexo en la izquierda.
 *
 * <p>Retirar y evolucionar piden un segundo clic: las dos cosas son difíciles de deshacer, y un clic
 * suelto se da sin querer. Mientras esperan, el botón es una barrera «¿Seguro?».
 */
public class CompanyNexusScreen implements MenuScreen {
   /** El nombre de la compañía, con su color de relleno y su contorno, para el título del libro. */
   static final int TITLE = 4;
   static final int INFO = 13;
   static final int HEALTH = 21;
   static final int COORDS = 22;
   static final int STATUS = 23;
   static final int PLACE = 29;
   static final int PICK_UP = 31;
   static final int EVOLVE = 33;
   private static final int BACK = 45;

   /** Qué botón está esperando confirmación, o -1. */
   private int armed = -1;
   /** Si ya sonó la página al abrir el apartado. */
   private boolean opened;

   @Override
   public String fancyMenuKey() {
      return "libro/campamento";
   }

   @Override
   public void build(NationMenu menu, Organization org) {
      if (!(org instanceof Company company)) {
         return;
      }

      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      if (!this.opened) {
         this.opened = true;
         CompanyBook.pageTurn(menu.player());
      }

      CompanyBook.tabs(menu, company);
      menu.container().setItem(TITLE, title(menu, company));
      long now = System.currentTimeMillis();
      var entity = CompanyService.get().findEntity(menu.player().level().getServer(), company);
      List<String> info = new ArrayList<>();
      if (company.nexus != null) {
         info.add("§7Plantado en §f" + CompanyService.coords(company.nexus));
         info.add("§8" + company.nexus.dimension);
         entity.ifPresent(e -> info.add("§7Vida: §c" + (int)Math.ceil(e.getHealth()) + "§7/" + (int)e.getMaxHealth()));
         info.add(now >= company.moveCooldownUntil
            ? "§aSe puede mover ya"
            : "§7Se podrá mover en §f" + CompanyService.remaining(company.moveCooldownUntil, now));
         info.add("");
         info.add("§7Protege los 3×3 chunks de alrededor");
      } else {
         info.add(company.nexusDestroyed ? "§cOs rompieron el nexo" : "§7Sin nexo plantado");
         if (company.relocateDeadline > 0L) {
            info.add("§7Plantadlo antes de §f" + CompanyService.remaining(company.relocateDeadline, now));
            info.add("§7o la compañía se disolverá");
         }
      }

      menu.container().setItem(INFO, CompanyBook.withNexusBanner(
         Icons.of(Items.LODESTONE, "§6Nexo del campamento", info.toArray(String[]::new)), company));

      // Para el libro, una cosa por casilla, con el texto en el nombre.
      if (company.nexus != null) {
         boolean demo = DemoMenu.is(menu.state());
         String health = entity.map(e -> (int)Math.ceil(e.getHealth()) + "/" + (int)e.getMaxHealth()).orElse(demo ? "150/200" : "?");
         // Para la barra del libro, el porcentaje de vida; sin el nexo cargado, la barra queda vacía.
         String percent = entity.map(e -> String.valueOf(Math.round(100.0F * e.getHealth() / Math.max(1.0F, e.getMaxHealth())))).orElse(demo ? "75" : "0");
         menu.container().setItem(HEALTH, com.warmod.fancymenu.MenuMirror.withScreenText(Icons.of(Items.RED_DYE, "§4♥ §r" + health,
            entity.isPresent() || demo ? "§7Vida del nexo" : "§7El nexo no está cargado: nadie anda cerca"), percent));
         menu.container().setItem(COORDS, Icons.of(Items.COMPASS,
            "X " + (int)Math.floor(company.nexus.x) + "  Y " + (int)Math.floor(company.nexus.y) + "  Z " + (int)Math.floor(company.nexus.z),
            "§8" + company.nexus.dimension));
      }

      menu.container().setItem(STATUS, Icons.of(Items.CLOCK, status(company, now)));

      boolean canMoveIt = Protection.hasPermission(menu.state(), company, menu.player().getUUID(), CompanyPermission.NEXUS.id());
      if (canMoveIt && company.nexus == null) {
         menu.container().setItem(PLACE, Icons.of(Items.WHITE_BANNER, "§aPlantar aquí",
            "§7Clava el nexo donde estás ahora",
            "§7No puede pisar chunks de una nación",
            "§7ni el campamento de otra compañía",
            "", "§eClic para plantarlo"));
      }

      if (canMoveIt && company.nexus != null) {
         boolean armed = this.armed == PICK_UP;
         String time = CompanyService.remaining(now + (long)(com.warmod.WarMod.config.nexusRelocateHours * 3_600_000L), now);
         var item = Icons.of(armed ? Items.BARRIER : Items.BARREL, armed ? "§c¿Seguro?" : "§eMover el nexo",
            "§7Lo retiras con el almacén intacto",
            "§7y tendréis §f" + time + "§7 para plantarlo",
            "",
            armed ? "§cClic otra vez para retirarlo" : "§eClic para retirarlo");
         // El panel de confirmación del libro.
         menu.container().setItem(PICK_UP, armed ? com.warmod.fancymenu.MenuMirror.withScreenText(item,
            "Retiras el nexo con el almacén intacto y tendréis " + time + " para plantarlo en otro sitio. "
               + "Si no lo plantáis a tiempo, la compañía se disolverá.") : item);
      }

      // Sin permiso, el botón se ve apagado.
      if (!canMoveIt) {
         menu.container().setItem(company.nexus == null ? PLACE : PICK_UP,
            Icons.disabled(company.nexus == null ? "Plantar" : "Mover", "Tu rol no puede mover el nexo"));
      }

      boolean canSettle = Protection.hasPermission(menu.state(), company, menu.player().getUUID(), CompanyPermission.COMPANY.id());
      if (company.nexus != null && !canSettle) {
         menu.container().setItem(EVOLVE, Icons.disabled("Nación", "Tu rol no puede asentar la compañía"));
      }

      if (company.nexus != null && canSettle) {
         boolean armed = this.armed == EVOLVE;
         var item = Icons.of(armed ? Items.BARRIER : Items.BELL, armed ? "§c¿Seguro?" : "§bAsentarse como nación",
            "§7La compañía se convierte en nación",
            "§7y reclama los 9 chunks del campamento",
            "§7El almacén queda en un cofre doble",
            "",
            armed ? "§cClic otra vez para asentarse" : "§eClic para asentarse");
         menu.container().setItem(EVOLVE, armed ? com.warmod.fancymenu.MenuMirror.withScreenText(item,
            "La compañía se convierte en nación y reclama los 9 chunks del campamento. "
               + "El almacén queda en un cofre doble. No se puede deshacer.") : item);
      }

      menu.container().setItem(BACK, Icons.back());
   }

   /** El estandarte con el nombre de la compañía en su color de relleno, y el de borde para el contorno. */
   private static net.minecraft.world.item.ItemStack title(NationMenu menu, Company company) {
      var stack = Icons.banner(company.banner, menu.player().level().registryAccess(), company.displayName, List.of("§7Compañía de mercenarios"));
      Integer fill = CompanyBook.fill(company);
      Integer border = CompanyBook.border(company);
      stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(company.displayName)
         .withStyle(style -> style.withItalic(false).withColor(fill == null ? 0x4A1A5E : fill)));
      if (border != null) {
         net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack,
            tag -> tag.putInt(CompanyBook.OUTLINE, border));
      }

      return stack;
   }

   /** Si se puede mover y, si no, cuánto falta; sin nexo, cuánto queda para plantarlo. */
   private static String status(Company company, long now) {
      if (company.nexus != null) {
         return now >= company.moveCooldownUntil
            ? "Se puede mover"
            : "Se podrá mover en " + CompanyService.remaining(company.moveCooldownUntil, now);
      }

      if (company.relocateDeadline > 0L) {
         return "Plantadlo antes de " + CompanyService.remaining(company.relocateDeadline, now);
      }

      return company.nexusDestroyed ? "Os rompieron el nexo" : "Sin nexo plantado";
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (!(org instanceof Company company)) {
         return;
      }

      if (CompanyBook.tabClick(menu, company, slot, player, this)) {
         return;
      }

      switch (slot) {
         case BACK -> menu.show(menu.home());
         case PLACE -> {
            this.armed = -1;
            if (DemoMenu.blocked(menu.state(), player)) {
               menu.refresh();
            } else if (company.nexus == null && CompanyService.get().place(player, company)) {
               player.closeContainer();
            } else {
               menu.refresh();
            }
         }
         case PICK_UP, EVOLVE -> {
            if (this.armed != slot) {
               this.armed = slot;
               menu.refresh();
               return;
            }

            this.armed = -1;
            if (DemoMenu.blocked(menu.state(), player)) {
               menu.refresh();
               return;
            }

            boolean done = slot == PICK_UP
               ? company.nexus != null && CompanyService.get().pickUp(player, company)
               : CompanyService.get().evolve(player, company);
            if (done && slot == EVOLVE) {
               player.closeContainer();
            } else {
               menu.refresh();
            }
         }
         default -> {
            if (this.armed != -1) {
               this.armed = -1;
               menu.refresh();
            }
         }
      }
   }
}
