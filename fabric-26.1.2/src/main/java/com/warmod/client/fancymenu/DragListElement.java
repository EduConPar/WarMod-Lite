package com.warmod.client.fancymenu;

import com.mojang.blaze3d.systems.RenderSystem;
import de.keksuccino.fancymenu.customization.element.AbstractElement;
import de.keksuccino.fancymenu.customization.element.ElementBuilder;
import de.keksuccino.fancymenu.util.resource.ResourceSupplier;
import de.keksuccino.fancymenu.util.resource.resources.texture.ITexture;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Una lista que se ordena arrastrando, puesta encima de las filas de un libro. Cada fila es una casilla
 * del menú de detrás ({@code menu_slots}, de arriba abajo), y el elemento las cubre todas, repartidas a
 * partes iguales en alto.
 *
 * <ul>
 *   <li>Un clic sin arrastrar elige la fila: {@code /pantalla clic <casilla>}.</li>
 *   <li>Una fila que se deja arrastrar (su objeto lleva {@code warmod_arrastrable} en el
 *       {@code custom_data}) se suelta en otro hueco y manda {@code /pantalla texto mover <fila> <hueco>},
 *       los dos contados desde arriba; el hueco 0 es encima de la primera.</li>
 * </ul>
 *
 * <p>Las filas acaban en la primera casilla vacía o con el cristal gris de relleno.
 *
 * <p>Al pasar por encima, la fila se pinta con {@code hover_texture}; a la derecha, las que se arrastran
 * llevan {@code grip_texture} y las demás {@code lock_texture}. Mientras se arrastra, la fila va con el
 * ratón por encima de todo, sobre {@code ghost_texture}, y una raya marca dónde caerá. El elemento va en el layout antes que los
 * iconos y los nombres de las filas, para que el resaltado quede debajo de ellos.
 */
public class DragListElement extends AbstractElement {
   private static final String DRAGGABLE = "warmod_arrastrable";
   /** Lo que pintar por encima de la pantalla entera en este fotograma: la fila que se arrastra. */
   private static java.util.function.Consumer<GuiGraphicsExtractor> overlay;

   public String slots = "";
   public String hoverTexture = "";
   /** El fondo de la fila que se arrastra; sin él, el de pasar por encima. */
   public String ghostTexture = "";
   public String gripTexture = "";
   public String lockTexture = "";
   /** Píxeles de pantalla por píxel de los dibujos, para los que van a su tamaño (agarre y candado). */
   public float textureScale = 1.5F;
   /** Dónde van el icono y el nombre en la fila que se arrastra, desde su izquierda. */
   public int iconX = 3;
   public int textX = 22;
   public int lineColor = 0xFF3A2A1A;

   private final Handler handler = new Handler();
   private final Map<String, ResourceSupplier<ITexture>> textures = new HashMap<>();
   private String parsedFrom;
   private int[] parsed = new int[0];
   private int pressedRow = -1;
   private boolean dragging;
   private double pressY;
   private double grabOffset;
   private double dragY;

   public DragListElement(ElementBuilder<?, ?> builder) {
      super(builder);
   }

   /** Pinta la fila que se arrastra, si la hay. Va después de toda la pantalla (ver WarModClient). */
   public static void renderOverlay(GuiGraphicsExtractor graphics) {
      java.util.function.Consumer<GuiGraphicsExtractor> pending = overlay;
      overlay = null;
      if (pending != null) {
         graphics.pose().pushMatrix();
         // Por encima de todo lo demás de la pantalla: en 1.21.11 eso es una capa nueva, no una z mayor.
         graphics.nextStratum();
         pending.accept(graphics);
         graphics.pose().popMatrix();
      }
   }

   @Override
   public List<GuiEventListener> getWidgetsToRegister() {
      return List.of(this.handler);
   }

   /**
    * ¿Recibe el ratón? FancyMenu no llama a {@link #render} cuando el elemento no se ve, así que esto se
    * mira en cada evento: si no, al cambiar de apartado la lista seguiría cogiendo los clics de su zona.
    */
   private boolean live() {
      return !isEditor() && this.shouldRender();
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
      int x = this.getAbsoluteX();
      int y = this.getAbsoluteY();
      int w = this.getAbsoluteWidth();
      int h = this.getAbsoluteHeight();
      this.handler.setRectangle(w, h, x, y);
      int[] rows = this.rows();
      if (rows.length == 0) {
         return;
      }

      float rowH = h / (float)rows.length;
      if (isEditor()) {
         for (int i = 0; i < rows.length; i++) {
            graphics.outline(x, this.rowTop(i), w, Math.round(rowH), 0x803A2A1A);
         }

         return;
      }

      List<ItemStack> stacks = this.stacks(rows);
      int count = stacks.size();
      if (!this.dragging) {
         int hovered = this.rowAt(mouseX, mouseY);
         if (hovered >= 0 && hovered < count) {
            this.blit(graphics, this.hoverTexture, x, this.rowTop(hovered), w, this.rowTop(hovered + 1) - this.rowTop(hovered), 1.0F);
         }
      }

      for (int i = 0; i < count; i++) {
         String marker = draggable(stacks.get(i)) ? this.gripTexture : this.lockTexture;
         ITexture texture = this.texture(marker);
         if (texture != null) {
            int mw = Math.round(texture.getWidth() * this.textureScale);
            int mh = Math.round(texture.getHeight() * this.textureScale);
            int top = this.rowTop(i);
            int bottom = this.rowTop(i + 1);
            this.blit(graphics, marker, x + w - mw - Math.round(4 * this.textureScale), top + (bottom - top - mh) / 2, mw, mh, 1.0F);
         }
      }

      if (this.dragging && this.pressedRow >= 0 && this.pressedRow < count) {
         ItemStack held = stacks.get(this.pressedRow);
         int gap = this.gap(stacks);
         overlay = g -> this.renderDrag(g, held, gap, x, y, w, h, rowH);
      }
   }

   /** La fila que se arrastra, la marca de su hueco de antes y la raya del hueco donde caerá. */
   private void renderDrag(GuiGraphicsExtractor graphics, ItemStack held, int gap, int x, int y, int w, int h, float rowH) {
      int from = this.rowTop(this.pressedRow);
      graphics.fill(x, from, x + w, this.rowTop(this.pressedRow + 1), 0x90FBF6E8);

      int lineY = this.rowTop(gap);
      graphics.fill(x + 3, lineY - 1, x + w - 3, lineY + 1, this.lineColor);
      graphics.fill(x, lineY - 3, x + 2, lineY + 3, this.lineColor);
      graphics.fill(x + w - 2, lineY - 3, x + w, lineY + 3, this.lineColor);

      int height = Math.round(rowH);
      int top = (int)Math.round(this.dragY - this.grabOffset);
      top = Math.max(y - height / 2, Math.min(y + h - height / 2, top));
      this.blit(graphics, this.ghostTexture.isBlank() ? this.hoverTexture : this.ghostTexture, x, top, w, height, 1.0F);
      graphics.item(held, x + this.iconX, top + (height - 16) / 2);
      Font font = Minecraft.getInstance().font;
      Component name = held.getHoverName();
      TextColor color = name.getStyle().getColor();
      String text = font.plainSubstrByWidth(name.getString(), Math.max(0, w - this.textX - 4));
      graphics.text(font, text, x + this.textX, top + (height - 8) / 2, 0xFF000000 | (color == null ? 0x3A2A1A : color.getValue()), false);
   }

   /** El hueco donde caería la fila: el más cercano al ratón entre los que se dejan. */
   private int gap(List<ItemStack> stacks) {
      int first = -1;
      int last = -1;
      for (int i = 0; i < stacks.size(); i++) {
         if (draggable(stacks.get(i))) {
            if (first < 0) {
               first = i;
            }

            last = i;
         }
      }

      if (first < 0) {
         return this.pressedRow;
      }

      int rows = this.rows().length;
      float rowH = this.getAbsoluteHeight() / (float)rows;
      int gap = Math.round((float)((this.dragY - this.getAbsoluteY()) / rowH));
      return Math.max(first, Math.min(last + 1, gap));
   }

   private int rowTop(int row) {
      int[] rows = this.rows();
      return this.getAbsoluteY() + Math.round(row * this.getAbsoluteHeight() / (float)Math.max(1, rows.length));
   }

   private int rowAt(double mouseX, double mouseY) {
      int x = this.getAbsoluteX();
      int y = this.getAbsoluteY();
      if (mouseX < x || mouseX >= x + this.getAbsoluteWidth() || mouseY < y || mouseY >= y + this.getAbsoluteHeight()) {
         return -1;
      }

      int rows = this.rows().length;
      return Math.min(rows - 1, (int)((mouseY - y) * rows / this.getAbsoluteHeight()));
   }

   private int[] rows() {
      if (!this.slots.equals(this.parsedFrom)) {
         List<Integer> out = new ArrayList<>();
         for (String part : this.slots.split(",")) {
            try {
               out.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException e) {
               // Se salta lo que no sea un número.
            }
         }

         this.parsed = out.stream().mapToInt(Integer::intValue).toArray();
         this.parsedFrom = this.slots;
      }

      return this.parsed;
   }

   /** Los objetos de las filas, de arriba abajo, hasta la primera vacía. */
   private List<ItemStack> stacks(int[] rows) {
      List<ItemStack> out = new ArrayList<>();
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null) {
         return out;
      }

      AbstractContainerMenu menu = minecraft.player.containerMenu;
      for (int slot : rows) {
         ItemStack stack = slot >= 0 && slot < menu.slots.size() ? menu.getSlot(slot).getItem() : ItemStack.EMPTY;
         // El cristal gris es el relleno de los menús: tampoco es una fila.
         if (stack.isEmpty() || stack.is(net.minecraft.world.item.Items.GRAY_STAINED_GLASS_PANE)) {
            break;
         }

         out.add(stack);
      }

      return out;
   }

   private static boolean draggable(ItemStack stack) {
      CustomData data = stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.copyTag().getBooleanOr(DRAGGABLE, false);
   }

   private ITexture texture(String source) {
      if (source == null || source.isBlank()) {
         return null;
      }

      ITexture texture = this.textures.computeIfAbsent(source, ResourceSupplier::image).get();
      return texture == null || texture.getResourceLocation() == null ? null : texture;
   }

   private void blit(GuiGraphicsExtractor graphics, String source, int x, int y, int w, int h, float alpha) {
      ITexture texture = this.texture(source);
      if (texture == null) {
         return;
      }

      Identifier location = texture.getResourceLocation();
      int color = net.minecraft.util.ARGB.white(alpha);
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, location, x, y, 0.0F, 0.0F, w, h, w, h, color);
   }

   private static void send(String command) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null) {
         minecraft.player.connection.sendCommand(command);
      }
   }

   /** Lo que recibe el ratón. */
   private final class Handler extends AbstractWidget {
      Handler() {
         super(0, 0, 0, 0, Component.empty());
      }

      @Override
      public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
         if (!DragListElement.this.live()) {
            this.forget();
            return false;
         }

         return super.mouseClicked(event, doubleClick);
      }

      @Override
      public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
         if (!DragListElement.this.live()) {
            this.forget();
            return false;
         }

         return super.mouseDragged(event, dragX, dragY);
      }

      /** Si la página cambió con el botón pulsado, soltarlo no hace nada: la fila ya no es la misma. */
      @Override
      public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
         if (!DragListElement.this.live()) {
            this.forget();
            return false;
         }

         return super.mouseReleased(event);
      }

      @Override
      public boolean isMouseOver(double mouseX, double mouseY) {
         return DragListElement.this.live() && super.isMouseOver(mouseX, mouseY);
      }

      private void forget() {
         DragListElement.this.pressedRow = -1;
         DragListElement.this.dragging = false;
      }

      @Override
      public void onClick(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
         double mouseX = event.x();
         double mouseY = event.y();
         DragListElement list = DragListElement.this;
         int row = list.rowAt(mouseX, mouseY);
         list.pressedRow = row >= 0 && row < list.stacks(list.rows()).size() ? row : -1;
         list.dragging = false;
         list.pressY = mouseY;
         list.dragY = mouseY;
         list.grabOffset = row >= 0 ? mouseY - list.rowTop(row) : 0.0;
      }

      @Override
      protected void onDrag(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
         double mouseX = event.x();
         double mouseY = event.y();
         DragListElement list = DragListElement.this;
         if (list.pressedRow < 0) {
            return;
         }

         list.dragY = mouseY;
         List<ItemStack> stacks = list.stacks(list.rows());
         if (!list.dragging && Math.abs(mouseY - list.pressY) > 3.0 && list.pressedRow < stacks.size() && draggable(stacks.get(list.pressedRow))) {
            list.dragging = true;
         }
      }

      @Override
      public void onRelease(net.minecraft.client.input.MouseButtonEvent event) {
         double mouseX = event.x();
         double mouseY = event.y();
         DragListElement list = DragListElement.this;
         int row = list.pressedRow;
         boolean dragged = list.dragging;
         list.pressedRow = -1;
         list.dragging = false;
         if (row < 0) {
            return;
         }

         if (dragged) {
            list.dragY = mouseY;
            list.pressedRow = row;
            int gap = list.gap(list.stacks(list.rows()));
            list.pressedRow = -1;
            if (gap != row && gap != row + 1) {
               send("pantalla texto mover " + row + " " + gap);
            }

            return;
         }

         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         send("pantalla clic " + list.rows()[row]);
      }

      @Override
      public void playDownSound(SoundManager sounds) {
         // Suena al soltar, y solo si era un clic: arrastrar no hace ruido.
      }

      @Override
      protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
         // Lo pinta el elemento.
      }

      @Override
      protected void updateWidgetNarration(NarrationElementOutput output) {
      }
   }
}
