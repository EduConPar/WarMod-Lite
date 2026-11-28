package com.warmod.menu;

import com.warmod.domain.Company;
import com.warmod.domain.CompanyPermission;
import com.warmod.domain.NationRole;
import com.warmod.domain.Organization;
import com.warmod.domain.Permission;
import com.warmod.dynmap.ColorUtil;
import com.warmod.fancymenu.MenuMirror;
import com.warmod.i18n.Msg;
import com.warmod.protection.Protection;
import com.warmod.state.WarState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/**
 * Los roles de la compañía como apartado del libro ({@code warmod:compania/libro/roles}), al que se
 * llega con «Gestionar roles» desde los miembros.
 *
 * <p>A la derecha, los roles de arriba abajo, que es la jerarquía. Se reordena arrastrando las filas:
 * el libro manda {@code /pantalla texto mover <fila> <hueco>}, con la fila y el hueco contados desde
 * arriba de la página. A la izquierda, el editor del rol elegido, que trabaja sobre un borrador: el
 * nombre, el color, los permisos y la descripción cambian el borrador, y solo «Guardar» los pasa al rol.
 * «Crear rol» abre el borrador de uno nuevo, que no existe hasta que se guarda.
 *
 * <p>Los cuadros del libro mandan lo escrito al dejarlos ({@code rolnombre}, {@code roldesc} y
 * {@code rolcolor}, ver MenuMirrorClient), y la rueda de color al soltarla.
 *
 * <p>Solo se toca lo que está por debajo del rol propio, como en {@link RolesScreen}: el líder y los
 * roles de encima se ven, pero con todo apagado.
 */
public class CompanyRolesScreen implements MenuScreen {
   /** La fila elegida: polvo de piedra luminosa, con el número de fila de cantidad. */
   static final int SELECTED_ROW = 0;
   static final int NAME = 1;
   /** El color del borrador: el nombre del objeto va en ese color y dice su hexadecimal. */
   static final int COLOR = 2;
   static final int INFO = 3;
   /** Qué hay en la hoja izquierda: un rol (libro y pluma), uno nuevo (libro) o nada. */
   static final int MODE = 4;
   /** Con un pincel aquí, la hoja izquierda es para elegir el color. */
   static final int COLOR_MODE = 5;
   /** Con unos barrotes aquí, el rol se ve pero no se toca; el nombre dice por qué. */
   static final int LOCK = 6;
   static final int[] EVERYDAY = {9, 10, 11, 12, 13};
   static final int[] ADMIN = {18, 19, 20, 21, 22, 23, 24, 25};
   static final int DESCRIPTION = 27;
   static final int SAVE = 30;
   static final int DELETE = 32;
   static final int[] ROWS = {36, 37, 38, 39, 40, 41, 42, 43};
   static final int LIST_PREV = 45;
   static final int CREATE = 46;
   static final int LIST_NEXT = 47;
   /** Cancelar el panel de borrar. Cualquier clic que no sea borrar también lo cierra. */
   static final int CANCEL = 48;
   static final int NAME_MAX = 24;
   static final int DESCRIPTION_MAX = 50;
   /** En el {@code custom_data} de una fila: se puede arrastrar. El libro solo deja coger esas. */
   public static final String DRAGGABLE = "warmod_arrastrable";
   /** Un permiso encendido lleva 2 de cantidad, y uno apagado 1: así lo distingue el libro. */
   static final int ON = 2;
   static final int OFF = 1;

   /** El icono de cada permiso hasta que el libro tenga los suyos, y lo que hace, en una frase. */
   private static final Map<String, Item> ICONS = Map.ofEntries(
      Map.entry(Permission.MEMBERS_VIEW, Items.ENDER_EYE),
      Map.entry(Permission.MEMBERS_MANAGE, Items.IRON_DOOR),
      Map.entry(CompanyPermission.BUILD.id(), Items.BRICKS),
      Map.entry(CompanyPermission.CONTAINERS.id(), Items.CHEST),
      Map.entry(CompanyPermission.STORAGE.id(), Items.BARREL),
      Map.entry(Permission.INVITES, Items.PAPER),
      Map.entry(Permission.ROLES, Items.NAME_TAG),
      Map.entry(Permission.CUSTOMIZE, Items.PAINTING),
      Map.entry(CompanyPermission.MAIL.id(), Items.FEATHER),
      Map.entry(CompanyPermission.CONTRACTS.id(), Items.MAP),
      Map.entry(CompanyPermission.NEXUS.id(), Items.LODESTONE),
      Map.entry(CompanyPermission.COMPANY.id(), Items.BELL)
   );
   private static final Map<String, String> HELP = Map.ofEntries(
      Map.entry(Permission.MEMBERS_VIEW, "Ver quién hay y la ficha de cada uno"),
      Map.entry(Permission.MEMBERS_MANAGE, "Cambiar el rol de otros y expulsarlos"),
      Map.entry(CompanyPermission.BUILD.id(), "Construir y romper en el campamento"),
      Map.entry(CompanyPermission.CONTAINERS.id(), "Abrir cofres y demás en el campamento"),
      Map.entry(CompanyPermission.STORAGE.id(), "Meter y sacar del almacén del nexo"),
      Map.entry(Permission.INVITES, "Invitar gente a la compañía"),
      Map.entry(Permission.ROLES, "Crear, editar y ordenar roles"),
      Map.entry(Permission.CUSTOMIZE, "Cambiar el nombre, los colores y el estandarte"),
      Map.entry(CompanyPermission.MAIL.id(), "Leer y escribir el correo de la compañía"),
      Map.entry(CompanyPermission.CONTRACTS.id(), "Ofrecer, aceptar y cerrar contratos"),
      Map.entry(CompanyPermission.NEXUS.id(), "Plantar y mover el nexo"),
      Map.entry(CompanyPermission.COMPANY.id(), "Disolverla o convertirla en nación")
   );

   /** El rol elegido, o null. Con {@link #creating}, el borrador es de uno que aún no existe. */
   private String selected;
   private boolean creating;
   private Draft draft;
   private boolean pickingColor;
   private boolean armedDelete;
   private int page;
   private int pages = 1;
   private final List<String> shown = new ArrayList<>();
   private boolean opened;

   /** Lo que se está editando, que no toca el rol hasta «Guardar». */
   private static final class Draft {
      String name;
      int rgb;
      String description;
      Set<String> permissions;

      Draft(String name, int rgb, String description, Set<String> permissions) {
         this.name = name;
         this.rgb = rgb;
         this.description = description;
         this.permissions = new HashSet<>(permissions);
      }

      static Draft of(NationRole role) {
         return new Draft(role.displayName, role.rgb(), role.description, role.permissions);
      }

      boolean differs(NationRole role) {
         return !this.name.equals(role.displayName)
            || this.rgb != role.rgb()
            || !Objects.equals(this.description, role.description)
            || !this.permissions.equals(role.permissions);
      }
   }

   @Override
   public String fancyMenuKey() {
      return "libro/roles";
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
      if (this.selected != null && !company.roles().containsKey(this.selected)) {
         this.selected = null;
         this.draft = null;
         this.armedDelete = false;
         this.pickingColor = false;
      }

      this.list(menu, company);
      if (this.draft != null) {
         this.editor(menu, company);
      }
   }

   /** La lista de la derecha, de ocho en ocho. */
   private void list(NationMenu menu, Company company) {
      List<NationRole> roles = company.rolesByRank();
      this.pages = Math.max(1, (roles.size() + ROWS.length - 1) / ROWS.length);
      this.page = Math.min(this.page, this.pages - 1);
      int from = this.page * ROWS.length;
      this.shown.clear();
      int viewerRank = RolesScreen.viewerRank(menu, company);
      boolean canManage = canManage(menu, company);
      for (int i = 0; i < ROWS.length && from + i < roles.size(); i++) {
         NationRole role = roles.get(from + i);
         this.shown.add(role.id);
         int count = holders(company, role);
         ItemStack row = Icons.of(Icons.roleItem(role), Component.literal(role.displayName).withStyle(s -> s.withItalic(false).withColor(role.rgb())),
            "§7" + count + (count == 1 ? " lleva este rol" : " llevan este rol"),
            role.description == null ? "§8Sin descripción" : "§7" + role.description);
         if (canManage && movable(role, viewerRank)) {
            CustomData.update(DataComponents.CUSTOM_DATA, row, tag -> tag.putBoolean(DRAGGABLE, true));
         }

         menu.container().setItem(ROWS[i], row);
         if (!this.creating && role.id.equals(this.selected)) {
            ItemStack marker = Icons.of(Items.GLOWSTONE_DUST, "§fElegido: " + role.displayName);
            marker.setCount(i + 1);
            menu.container().setItem(SELECTED_ROW, marker);
         }
      }

      // Las filas sin rol, vacías: con el cristal de relleno, el libro las contaría como filas.
      for (int i = this.shown.size(); i < ROWS.length; i++) {
         menu.container().setItem(ROWS[i], ItemStack.EMPTY);
      }

      if (this.page > 0) {
         menu.container().setItem(LIST_PREV, Icons.of(Items.ARROW, "§fRoles de arriba"));
      }

      if (this.page < this.pages - 1) {
         menu.container().setItem(LIST_NEXT, Icons.of(Items.ARROW, "§fRoles de abajo"));
      }

      menu.container().setItem(CREATE, canManage
         ? Icons.of(Items.WRITABLE_BOOK, "§aCrear rol", "§7Nace abajo del todo", "§7y no existe hasta que lo guardes")
         : Icons.disabled("Crear rol", "Tu rol no puede gestionar roles"));
   }

   /** El editor de la izquierda, sobre el borrador. */
   private void editor(NationMenu menu, Company company) {
      NationRole role = this.creating ? null : company.roles().get(this.selected);
      String locked = this.lockReason(menu, company, role);
      boolean editable = locked == null;
      Draft d = this.draft;

      menu.container().setItem(MODE, this.creating
         ? Icons.of(Items.BOOK, "§fRol nuevo", "§7Aún no está guardado")
         : Icons.of(Items.WRITABLE_BOOK, "§fEditando " + role.displayName));
      menu.container().setItem(NAME, variable(Icons.of(Items.NAME_TAG,
         Component.literal(d.name).withStyle(s -> s.withItalic(false).withColor(d.rgb)), "§7El nombre del rol"), "pantalla_texto_rolnombre"));
      menu.container().setItem(COLOR, variable(Icons.of(Items.WHITE_DYE,
         Component.literal(String.format("%06X", d.rgb & 0xFFFFFF)).withStyle(s -> s.withItalic(false).withColor(d.rgb)),
         "§7El color del rol", "", editable ? "§eClic para elegirlo" : "§8" + locked), "pantalla_texto_rolcolor"));
      menu.container().setItem(INFO, Icons.of(Items.PAPER, this.creating ? "Rol nuevo, sin guardar" : info(company, role)));
      if (!editable) {
         menu.container().setItem(LOCK, Icons.of(Items.IRON_BARS, locked));
      }

      if (this.pickingColor && editable) {
         menu.container().setItem(COLOR_MODE, Icons.of(Items.BRUSH, "§fEligiendo color"));
      }

      boolean leader = role != null && role.isLeader();
      List<? extends Permission> everyday = Permission.everyday(company.permissionCatalog());
      for (int i = 0; i < everyday.size() && i < EVERYDAY.length; i++) {
         menu.container().setItem(EVERYDAY[i], toggle(everyday.get(i), leader || d.permissions.contains(everyday.get(i).id()), editable));
      }

      List<? extends Permission> admin = Permission.administration(company.permissionCatalog());
      for (int i = 0; i < admin.size() && i < ADMIN.length; i++) {
         menu.container().setItem(ADMIN[i], toggle(admin.get(i), leader || d.permissions.contains(admin.get(i).id()), editable));
      }

      menu.container().setItem(DESCRIPTION, variable(Icons.of(Items.PAPER, d.description == null ? "" : d.description,
         "§7Para qué es el rol, en una frase"), "pantalla_texto_roldesc"));

      boolean changed = this.creating || role != null && d.differs(role);
      menu.container().setItem(SAVE, editable && changed
         ? Icons.of(Items.LIME_DYE, "§aGuardar", this.creating ? "§7Crea el rol" : "§7Pasa los cambios al rol")
         : Icons.disabled("Guardar", !editable ? locked : "No hay cambios que guardar"));

      if (this.creating) {
         menu.container().setItem(DELETE, Icons.of(Items.RED_DYE, "§cDescartar", "§7El rol nuevo no se guarda"));
      } else if (!editable) {
         menu.container().setItem(DELETE, Icons.disabled("Eliminar", locked));
      } else if (role.isBuiltin()) {
         menu.container().setItem(DELETE, Icons.disabled("Eliminar", "Es un rol de base: no se puede borrar"));
      } else {
         int count = holders(company, role);
         ItemStack delete = Icons.of(this.armedDelete ? Items.BARRIER : Items.RED_DYE, this.armedDelete ? "§c¿Seguro?" : "§cEliminar",
            "§7Quien lo lleve pasa a Miembro");
         // El panel de confirmación del libro.
         menu.container().setItem(DELETE, this.armedDelete ? MenuMirror.withScreenText(delete,
            "El rol " + role.displayName + " desaparece" + (count == 0 ? "." : ", y " + (count == 1 ? "quien lo lleva pasa" : "los " + count + " que lo llevan pasan")
               + " a Miembro.") + " No se puede deshacer.") : delete);
      }
   }

   /** Por qué no se puede tocar ese rol, o null si se puede. */
   private String lockReason(NationMenu menu, Company company, NationRole role) {
      if (!canManage(menu, company)) {
         return "Tu rol no puede gestionar roles";
      }

      if (role == null) {
         return null;
      }

      if (role.isLeader()) {
         return "El líder lo puede todo";
      }

      return role.rank <= RolesScreen.viewerRank(menu, company) ? "No está por debajo de tu rol" : null;
   }

   private static boolean canManage(NationMenu menu, Company company) {
      return Protection.hasPermission(menu.state(), company, menu.player().getUUID(), Permission.ROLES);
   }

   /** Se puede arrastrar: ni el líder, ni el de mercenario, ni el propio o uno de encima. */
   private static boolean movable(NationRole role, int viewerRank) {
      return !role.isLeader() && !role.isMercenary() && role.rank > viewerRank;
   }

   private static ItemStack toggle(Permission permission, boolean on, boolean editable) {
      ItemStack stack = Icons.of(ICONS.getOrDefault(permission.id(), Items.PAPER), (on ? "§a" : "§f") + permission.label(),
         on ? "§aLo tiene" : "§8No lo tiene",
         "§7" + HELP.getOrDefault(permission.id(), ""),
         "", editable ? "§eClic para cambiarlo" : "§8No se puede cambiar");
      stack.setCount(on ? ON : OFF);
      return stack;
   }

   private static String info(Company company, NationRole role) {
      List<NationRole> ordered = company.rolesByRank();
      int count = holders(company, role);
      return "Puesto " + (ordered.indexOf(role) + 1) + " de " + ordered.size() + " · " + count + (count == 1 ? " lo lleva" : " lo llevan");
   }

   private static int holders(Company company, NationRole role) {
      if (role.isLeader()) {
         return company.leaders.size();
      }

      int n = 0;
      for (UUID id : company.members) {
         if (company.roleOf(id).id.equals(role.id)) {
            n++;
         }
      }

      return n;
   }

   /** Un objeto que dice al libro qué variable de FancyMenu poner con su nombre (ver MenuMirrorClient). */
   private static ItemStack variable(ItemStack stack, String name) {
      CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MenuMirror.VARIABLE, name));
      return stack;
   }

   @Override
   public void onClick(NationMenu menu, Organization org, int slot, int button, ClickType input, ServerPlayer player) {
      if (!(org instanceof Company company)) {
         return;
      }

      if (CompanyBook.tabClick(menu, company, slot, player, this)) {
         return;
      }

      // Con el panel de borrar abierto, todo lo que no sea borrar lo cierra.
      if (this.armedDelete && slot != DELETE) {
         this.armedDelete = false;
         menu.refresh();
         return;
      }

      for (int i = 0; i < ROWS.length; i++) {
         if (ROWS[i] == slot) {
            if (i < this.shown.size()) {
               this.select(company, this.shown.get(i));
               CompanyBook.pageTurn(player);
               menu.refresh();
            }

            return;
         }
      }

      NationRole role = this.creating || this.selected == null ? null : company.roles().get(this.selected);
      boolean editable = this.draft != null && this.lockReason(menu, company, role) == null;
      Permission picked = this.permissionAt(company, slot);
      if (picked != null) {
         if (editable) {
            if (!this.draft.permissions.remove(picked.id())) {
               this.draft.permissions.add(picked.id());
            }

            menu.refresh();
         }

         return;
      }

      switch (slot) {
         case LIST_PREV, LIST_NEXT -> {
            this.page = Math.max(0, Math.min(this.pages - 1, this.page + (slot == LIST_NEXT ? 1 : -1)));
            menu.refresh();
         }
         case CREATE -> {
            if (canManage(menu, company)) {
               NationRole base = company.roles().get(NationRole.MEMBER_ID);
               this.creating = true;
               this.selected = null;
               this.pickingColor = false;
               this.draft = new Draft(freeName(company), 0xAAAAAA, null, base == null ? Set.of() : base.permissions);
               CompanyBook.pageTurn(player);
               menu.refresh();
            }
         }
         case COLOR -> {
            if (editable) {
               this.pickingColor = !this.pickingColor;
               menu.refresh();
            }
         }
         case SAVE -> {
            if (editable) {
               this.save(menu, company, role, player);
            }
         }
         case DELETE -> this.delete(menu, company, role, player);
         default -> {
         }
      }
   }

   /** Elige un rol de la lista: el borrador pasa a ser el suyo, y lo que no se guardó se pierde. */
   private void select(Company company, String roleId) {
      NationRole role = company.roles().get(roleId);
      if (role == null) {
         return;
      }

      this.selected = roleId;
      this.creating = false;
      this.pickingColor = false;
      this.armedDelete = false;
      this.draft = Draft.of(role);
   }

   private void save(NationMenu menu, Company company, NationRole role, ServerPlayer player) {
      WarState state = menu.state();
      Draft d = this.draft;
      if (this.creating) {
         var created = state.createRole(company, d.name);
         if (created.isEmpty()) {
            player.sendSystemMessage(Msg.err("warmod.nation.role.create.err", d.name));
            return;
         }

         role = created.get();
         player.sendSystemMessage(Msg.ok("warmod.nation.role.created", role.displayName));
         this.creating = false;
         this.selected = role.id;
      } else {
         if (!d.name.equals(role.displayName) && !state.renameRole(company, role.id, d.name)) {
            player.sendSystemMessage(Msg.err("warmod.nation.role.create.err", d.name));
            return;
         }

         player.sendSystemMessage(Msg.ok("warmod.nation.role.saved", role.displayName));
      }

      // Si no se tocó el color, el rol se queda con el que tuviera, sea de los 16 del chat o no.
      if (d.rgb != role.rgb()) {
         role.setRgb(d.rgb);
      }

      role.description = d.description;
      if (!role.isLeader()) {
         role.permissions = new HashSet<>(d.permissions);
      }

      state.markChanged();
      this.pickingColor = false;
      this.draft = Draft.of(role);
      CompanyBook.pageTurn(player);
      menu.refresh();
   }

   private void delete(NationMenu menu, Company company, NationRole role, ServerPlayer player) {
      if (this.creating) {
         this.creating = false;
         this.draft = null;
         this.pickingColor = false;
         menu.refresh();
         return;
      }

      if (role == null || role.isBuiltin() || this.lockReason(menu, company, role) != null) {
         return;
      }

      if (!this.armedDelete) {
         this.armedDelete = true;
         menu.refresh();
         return;
      }

      this.armedDelete = false;
      menu.state().deleteRole(company, role.id);
      player.sendSystemMessage(Msg.ok("warmod.nation.role.deleted", role.displayName));
      this.selected = null;
      this.draft = null;
      this.pickingColor = false;
      menu.refresh();
   }

   /** Un nombre libre para el rol nuevo: «Nuevo rol», «Nuevo rol 2»… */
   private static String freeName(Company company) {
      String name = "Nuevo rol";
      int n = 2;
      while (taken(company, name)) {
         name = "Nuevo rol " + n++;
      }

      return name;
   }

   private static boolean taken(Company company, String name) {
      return company.roles().values().stream().anyMatch(r -> r.displayName.equalsIgnoreCase(name));
   }

   private Permission permissionAt(Company company, int slot) {
      List<? extends Permission> everyday = Permission.everyday(company.permissionCatalog());
      for (int i = 0; i < everyday.size() && i < EVERYDAY.length; i++) {
         if (EVERYDAY[i] == slot) {
            return everyday.get(i);
         }
      }

      List<? extends Permission> admin = Permission.administration(company.permissionCatalog());
      for (int i = 0; i < admin.size() && i < ADMIN.length; i++) {
         if (ADMIN[i] == slot) {
            return admin.get(i);
         }
      }

      return null;
   }

   /**
    * Lo que manda el libro: {@code rolnombre <texto>}, {@code roldesc <texto>}, {@code rolcolor <hex>}
    * para el borrador, y {@code mover <fila> <hueco>} al soltar una fila arrastrada.
    */
   @Override
   public void onText(NationMenu menu, Organization org, String text, ServerPlayer player) {
      if (!(org instanceof Company company)) {
         return;
      }

      int space = text.indexOf(' ');
      String what = space < 0 ? text : text.substring(0, space);
      String value = space < 0 ? "" : text.substring(space + 1).trim();
      if (what.equals("mover")) {
         this.move(menu, company, value);
         return;
      }

      NationRole role = this.creating || this.selected == null ? null : company.roles().get(this.selected);
      if (this.draft == null || this.lockReason(menu, company, role) != null) {
         return;
      }

      switch (what) {
         case "rolnombre" -> {
            String name = value.replace('§', ' ').trim();
            if (name.isEmpty()) {
               return;
            }

            this.draft.name = name.length() > NAME_MAX ? name.substring(0, NAME_MAX) : name;
         }
         case "roldesc" -> {
            String description = value.replace('§', ' ').trim();
            this.draft.description = description.isEmpty() ? null
               : description.length() > DESCRIPTION_MAX ? description.substring(0, DESCRIPTION_MAX) : description;
         }
         case "rolcolor" -> {
            OptionalInt parsed = ColorUtil.parse(value);
            if (parsed.isEmpty()) {
               player.sendSystemMessage(Msg.err("warmod.err.bad_color", value));
               return;
            }

            this.draft.rgb = parsed.getAsInt() & 0xFFFFFF;
         }
         default -> {
            return;
         }
      }

      menu.refresh();
   }

   /**
    * Una fila arrastrada: la de la posición {@code fila} pasa al hueco {@code hueco} de la página (0 es
    * encima de la primera). Se mueve paso a paso, y se para antes de ponerse encima del líder, del rol
    * propio o de uno de los de arriba.
    */
   private void move(NationMenu menu, Company company, String value) {
      String[] parts = value.split(" ");
      int from;
      int gap;
      try {
         from = Integer.parseInt(parts[0]);
         gap = Integer.parseInt(parts[1]);
      } catch (RuntimeException e) {
         return;
      }

      if (!canManage(menu, company) || from < 0 || from >= this.shown.size()) {
         return;
      }

      NationRole role = company.roles().get(this.shown.get(from));
      int viewerRank = RolesScreen.viewerRank(menu, company);
      if (role == null || !movable(role, viewerRank)) {
         return;
      }

      int target = Math.max(0, Math.min(this.shown.size(), gap));
      if (target > from) {
         // Al quitarla de su sitio, las de debajo suben una.
         target--;
      }

      boolean up = target < from;
      WarState state = menu.state();
      for (int i = 0; i < Math.abs(target - from); i++) {
         List<NationRole> ordered = company.rolesByRank();
         int index = ordered.indexOf(role);
         int next = up ? index - 1 : index + 1;
         if (next < 0 || next >= ordered.size()) {
            break;
         }

         NationRole other = ordered.get(next);
         if (!movable(other, viewerRank) || !state.moveRole(company, role.id, up)) {
            break;
         }
      }

      menu.refresh();
   }
}
