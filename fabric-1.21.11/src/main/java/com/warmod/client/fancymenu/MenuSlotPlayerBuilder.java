package com.warmod.client.fancymenu;

import de.keksuccino.fancymenu.customization.element.AbstractElement;
import de.keksuccino.fancymenu.customization.element.ElementBuilder;
import de.keksuccino.fancymenu.customization.element.SerializedElement;
import de.keksuccino.fancymenu.customization.layout.editor.LayoutEditorScreen;
import net.minecraft.network.chat.Component;

/**
 * El elemento «Jugador de casilla» del editor de FancyMenu: la cabeza de la casilla {@code menu_slot}
 * y lo que lleva en las seis siguientes. En el editor sale el jugador que edita, sin nada puesto.
 */
public class MenuSlotPlayerBuilder extends ElementBuilder<MenuSlotPlayerElement, MenuSlotPlayerEditorElement> {
   public MenuSlotPlayerBuilder() {
      super("warmod_menu_player");
   }

   @Override
   public MenuSlotPlayerElement buildDefaultInstance() {
      MenuSlotPlayerElement element = new MenuSlotPlayerElement(this);
      element.baseWidth = 50;
      element.baseHeight = 100;
      return element;
   }

   @Override
   public MenuSlotPlayerElement deserializeElement(SerializedElement serialized) {
      MenuSlotPlayerElement element = this.buildDefaultInstance();
      try {
         element.slot = Integer.parseInt(String.valueOf(serialized.getValue("menu_slot")).trim());
      } catch (NumberFormatException e) {
         element.slot = 0;
      }

      return element;
   }

   @Override
   protected SerializedElement serializeElement(MenuSlotPlayerElement element, SerializedElement serialized) {
      serialized.putProperty("menu_slot", String.valueOf(element.slot));
      return serialized;
   }

   @Override
   public MenuSlotPlayerEditorElement wrapIntoEditorElement(MenuSlotPlayerElement element, LayoutEditorScreen editor) {
      return new MenuSlotPlayerEditorElement(element, editor);
   }

   @Override
   public Component getDisplayName(AbstractElement element) {
      return Component.literal("Jugador de casilla" + (element instanceof MenuSlotPlayerElement player ? " " + player.slot : ""));
   }

   @Override
   public Component[] getDescription(AbstractElement element) {
      return new Component[]{
         Component.literal("Un jugador de cuerpo entero: la cabeza de la"),
         Component.literal("casilla dice quién es y las seis siguientes qué lleva."),
         Component.literal("La casilla es «menu_slot» en el layout (warMod).")
      };
   }
}
