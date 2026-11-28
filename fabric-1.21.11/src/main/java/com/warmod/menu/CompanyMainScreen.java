package com.warmod.menu;

import com.warmod.domain.Company;
import com.warmod.domain.Organization;
import com.warmod.domain.Permission;
import com.warmod.protection.Protection;
import com.warmod.state.WarState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * La portada del menú de una compañía: su estandarte y la puerta a cada apartado.
 *
 * <p>Se irán sumando casillas con cada fase —nexo, correo, contratos—; de momento lleva lo que ya existe.
 */
public class CompanyMainScreen implements MenuScreen {
   static final int INFO = 4;
   static final int NEXUS = 20;
   static final int MEMBERS = 22;
   static final int CUSTOMIZE = 24;
   static final int MAIL = 31;
   static final int CONTRACTS = 30;
   static final int STORAGE = 32;

   @Override
   public void build(NationMenu menu, Organization org) {
      if (!(org instanceof Company company)) {
         return;
      }

      WarState state = menu.state();
      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      menu.container().setItem(INFO, infoIcon(menu, company));

      menu.container()
         .setItem(NEXUS, Icons.of(Items.LODESTONE, "§6Campamento",
            company.nexus != null ? "§7Nexo en §f" + com.warmod.company.CompanyService.coords(company.nexus) : "§cSin nexo plantado",
            "§7Plantar, retirar o asentarse como nación",
            "", "§eClic para verlo"));

      if (Protection.hasPermission(state, company, menu.player().getUUID(), Permission.MEMBERS_VIEW)) {
         menu.container()
            .setItem(MEMBERS, Icons.of(Items.PLAYER_HEAD, "§dMercenarios y roles",
               "§7" + company.everyone().size() + " personas · " + company.roles.size() + " roles",
               "§7Quién es quién y qué puede hacer cada uno",
               "", "§eClic para verlos"));
      }

      if (Protection.hasPermission(state, company, menu.player().getUUID(), Permission.CUSTOMIZE)) {
         menu.container()
            .setItem(CUSTOMIZE, Icons.of(Items.PAINTING, "§5Personalización",
               "§7Nombre y estandarte",
               "", "§eClic para cambiarlos"));
      }

      if (Protection.hasPermission(state, company, menu.player().getUUID(), com.warmod.domain.CompanyPermission.MAIL.id())) {
         menu.container().setItem(MAIL, MainScreen.mailIcon(company.id, com.warmod.mail.MailAddress.Kind.COMPANY));
      }

      if (com.warmod.contract.ContractService.get().canContractFor(menu.player().getUUID(), company)) {
         menu.container().setItem(CONTRACTS, MainScreen.contractsIcon(state, state.contracts().ofCompany(company.id), com.warmod.domain.Contract.Side.COMPANY));
      }

      menu.container().setItem(STORAGE, CompanyBook.storageTab(menu.player(), company));
   }

   private static ItemStack infoIcon(NationMenu menu, Company company) {
      List<String> lore = new ArrayList<>();
      lore.add("§8Compañía de mercenarios · " + company.id);
      lore.add("");
      lore.add("§7Líderes: §f" + company.leaders.size() + "  §7Miembros: §f" + company.members.size());
      return Icons.banner(company.banner, menu.player().level().registryAccess(), "§f" + company.displayName, lore);
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (!(org instanceof Company company)) {
         return;
      }

      WarState state = menu.state();
      switch (slot) {
         case NEXUS -> menu.show(new CompanyNexusScreen());
         case STORAGE -> {
            if (!DemoMenu.blocked(state, player)) {
               com.warmod.company.CompanyService.get().openStorage(player, company);
            }
         }
         case CONTRACTS -> {
            if (com.warmod.contract.ContractService.get().canContractFor(player.getUUID(), company) && !DemoMenu.blocked(state, player)) {
               var painter = menu.painter();
               ContractsMenu.open(player, state, company, () -> NationMenu.open(state, painter, player, company));
            }
         }
         case MAIL -> {
            if (Protection.hasPermission(state, company, player.getUUID(), com.warmod.domain.CompanyPermission.MAIL.id())
               && !DemoMenu.blocked(state, player)) {
               MainScreen.openMail(menu, player, company, com.warmod.mail.MailAddress.Kind.COMPANY);
            }
         }
         case MEMBERS -> {
            if (Protection.hasPermission(state, company, player.getUUID(), Permission.MEMBERS_VIEW)) {
               menu.show(new MembersScreen());
            }
         }
         case CUSTOMIZE -> {
            if (Protection.hasPermission(state, company, player.getUUID(), Permission.CUSTOMIZE)) {
               menu.show(new CompanyCustomizeScreen());
            }
         }
         default -> {
         }
      }
   }
}
