package com.warmod.menu;

import com.warmod.domain.Company;
import com.warmod.domain.Organization;
import com.warmod.domain.Permission;
import com.warmod.i18n.Msg;
import com.warmod.protection.Protection;
import com.warmod.state.CompanyBook;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Nombre, colores y estandarte de una compañía.
 *
 * <p>Es la hermana pequeña de {@link CustomizeScreen}, con la misma paleta. Una compañía no se pinta en
 * el mapa: sus colores son los de su nombre en el libro (relleno) y su contorno (borde), y los de sus
 * miembros en el correo. El estandarte se lee igual que el de una nación.
 */
public class CompanyCustomizeScreen implements MenuScreen {
   private static final int NAME = 4;
   private static final int BANNER = 49;
   private static final int BACK = 45;
   private static final int FILL_ROW = 10;
   private static final int BORDER_ROW = 28;
   private static final int FILL_HEX = FILL_ROW + 8;
   private static final int BORDER_HEX = BORDER_ROW + 8;

   @Override
   public void build(NationMenu menu, Organization org) {
      if (!(org instanceof Company company)) {
         return;
      }

      for (int i = 0; i < NationMenu.SIZE; i++) {
         menu.container().setItem(i, Icons.filler());
      }

      menu.container().setItem(NAME, Icons.of(Items.NAME_TAG, "§f" + company.displayName,
         "§7El nombre de la compañía",
         "", "§eClic para cambiarlo"));
      menu.container().setItem(FILL_ROW - 1, Icons.of(Items.PAINTING, "§dColor de relleno",
         "§7El de su nombre en el libro y el de",
         "§7sus miembros en el correo",
         "§7Ahora: §f" + CustomizeScreen.hex(company.fillColor)));
      menu.container().setItem(BORDER_ROW - 1, Icons.of(Items.ITEM_FRAME, "§dColor del borde",
         "§7El contorno de su nombre en el libro",
         "§7Ahora: §f" + CustomizeScreen.hex(company.color)));
      menu.container().setItem(FILL_HEX, Icons.of(Items.WRITABLE_BOOK, "§dRelleno exacto",
         "§7Escribe el hexadecimal, sin la almohadilla",
         "§7Ahora: §f" + CustomizeScreen.hex(company.fillColor),
         "", "§eClic para escribirlo"));
      menu.container().setItem(BORDER_HEX, Icons.of(Items.WRITABLE_BOOK, "§dBorde exacto",
         "§7Escribe el hexadecimal, sin la almohadilla",
         "§7Ahora: §f" + CustomizeScreen.hex(company.color),
         "", "§eClic para escribirlo"));
      for (int i = 0; i < CustomizeScreen.PALETTE.length && i < 16; i++) {
         menu.container().setItem(FILL_ROW + i % 8 + (i / 8) * 9, CustomizeScreen.wool(CustomizeScreen.PALETTE[i], "relleno"));
         menu.container().setItem(BORDER_ROW + i % 8 + (i / 8) * 9, CustomizeScreen.wool(CustomizeScreen.PALETTE[i], "borde"));
      }

      menu.container().setItem(BANNER, Icons.banner(company.banner, menu.player().level().registryAccess(), "§6Estandarte",
         List.of(company.banner == null ? "§7Sin estandarte" : "§7Estandarte fijado",
            "",
            "§eClic con un estandarte en la mano",
            "§7Clic derecho para quitarlo")));
      menu.container().setItem(BACK, Icons.back());
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (!(org instanceof Company company)) {
         return;
      }

      if (slot == BACK) {
         menu.show(menu.home());
         return;
      }

      if (!Protection.hasPermission(menu.state(), company, player.getUUID(), Permission.CUSTOMIZE)) {
         return;
      }

      if (slot == NAME) {
         var state = menu.state();
         var painter = menu.painter();
         Runnable back = () -> NationMenu.open(state, painter, player, company, new CompanyCustomizeScreen());
         TextPrompt.open(player, "Nombre de la compañía", company.displayName, List.of("§7Escribe el nombre nuevo"), name -> {
            CompanyBook.Result result = state.companies().rename(company, name);
            if (result == CompanyBook.Result.OK) {
               player.sendSystemMessage(Msg.ok("warmod.company.renamed", name.trim()));
            } else {
               player.sendSystemMessage(Msg.err("warmod.company.create.err.name_taken", name.trim()));
            }

            back.run();
         }, back);
         return;
      }

      if (slot == FILL_HEX || slot == BORDER_HEX) {
         boolean fill = slot == FILL_HEX;
         var state = menu.state();
         var painter = menu.painter();
         Runnable back = () -> NationMenu.open(state, painter, player, company, new CompanyCustomizeScreen());
         TextPrompt.open(player, fill ? "Color de relleno" : "Color del borde", CustomizeScreen.hexDigits(fill ? company.fillColor : company.color),
            List.of("§7Seis dígitos hexadecimales", "§7por ejemplo FF8800"), text -> {
               java.util.OptionalInt parsed = com.warmod.dynmap.ColorUtil.parse(text);
               if (parsed.isEmpty()) {
                  player.sendSystemMessage(Msg.err("warmod.err.bad_color", text));
               } else {
                  setColor(state, company, fill, parsed.getAsInt());
                  player.sendSystemMessage(Msg.ok(fill ? "warmod.nation.color.fill.ok" : "warmod.nation.color.border.ok",
                     company.displayName, com.warmod.dynmap.ColorUtil.toHex(parsed.getAsInt())));
               }

               back.run();
            }, back);
         return;
      }

      net.minecraft.world.item.DyeColor picked = CustomizeScreen.paletteAt(slot, FILL_ROW);
      boolean fill = picked != null;
      if (picked == null) {
         picked = CustomizeScreen.paletteAt(slot, BORDER_ROW);
      }

      if (picked != null) {
         setColor(menu.state(), company, fill, picked.getTextureDiffuseColor() & 0xFFFFFF);
         menu.refresh();
         return;
      }

      if (slot == BANNER) {
         ItemStack held = player.getMainHandItem();
         if (button == 1) {
            company.banner = null;
         } else if (held.getItem() instanceof BannerItem bannerItem) {
            company.banner = CustomizeScreen.bannerFrom(held, bannerItem);
         } else {
            player.sendSystemMessage(Msg.err("warmod.company.banner.empty_hand"));
            return;
         }

         menu.state().markChanged();
         menu.refresh();
      }
   }

   private static void setColor(com.warmod.state.WarState state, Company company, boolean fill, int rgb) {
      if (fill) {
         company.fillColor = rgb;
      } else {
         company.color = rgb;
      }

      state.markChanged();
   }
}
