package com.warmod.command;

import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;

public final class Perms {
   private Perms() {
   }

   public static boolean isAdmin(CommandSourceStack source) {
      return Commands.LEVEL_GAMEMASTERS.check(source.permissions());
   }
}
