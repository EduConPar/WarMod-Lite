package com.warmod.menu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;

/** Una pantalla del menú de guerras. */
public interface WarScreen {
   void build(WarMenu menu);

   void onClick(WarMenu menu, int slot, int button, ContainerInput input, ServerPlayer player);
}
