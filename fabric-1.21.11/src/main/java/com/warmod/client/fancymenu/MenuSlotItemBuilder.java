package com.warmod.client.fancymenu;

import de.keksuccino.fancymenu.customization.element.AbstractElement;
import de.keksuccino.fancymenu.customization.element.ElementBuilder;
import de.keksuccino.fancymenu.customization.element.SerializedElement;
import de.keksuccino.fancymenu.customization.layout.editor.LayoutEditorScreen;
import net.minecraft.network.chat.Component;

/**
 * El elemento «Objeto de casilla» del editor de FancyMenu. La casilla va en la propiedad
 * {@code menu_slot} del layout; en el editor sale una cabeza para poder colocarlo.
 */
public class MenuSlotItemBuilder extends ElementBuilder<MenuSlotItemElement, MenuSlotItemEditorElement> {
   public MenuSlotItemBuilder() {
      super("warmod_menu_item");
   }

   @Override
   public MenuSlotItemElement buildDefaultInstance() {
      MenuSlotItemElement element = new MenuSlotItemElement(this);
      element.baseWidth = 16;
      element.baseHeight = 16;
      return element;
   }

   @Override
   public MenuSlotItemElement deserializeElement(SerializedElement serialized) {
      MenuSlotItemElement element = this.buildDefaultInstance();
      try {
         element.slot = Integer.parseInt(String.valueOf(serialized.getValue("menu_slot")).trim());
      } catch (NumberFormatException e) {
         element.slot = 0;
      }

      return element;
   }

   @Override
   protected SerializedElement serializeElement(MenuSlotItemElement element, SerializedElement serialized) {
      serialized.putProperty("menu_slot", String.valueOf(element.slot));
      return serialized;
   }

   @Override
   public MenuSlotItemEditorElement wrapIntoEditorElement(MenuSlotItemElement element, LayoutEditorScreen editor) {
      return new MenuSlotItemEditorElement(element, editor);
   }

   @Override
   public Component getDisplayName(AbstractElement element) {
      return Component.literal("Objeto de casilla" + (element instanceof MenuSlotItemElement item ? " " + item.slot : ""));
   }

   @Override
   public Component[] getDescription(AbstractElement element) {
      return new Component[]{
         Component.literal("El objeto de una casilla del menú de detrás,"),
         Component.literal("con sus datos: cabezas con skin, estandartes..."),
         Component.literal("La casilla es «menu_slot» en el layout (warMod).")
      };
   }
}
