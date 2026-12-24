package com.warmod.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * La figura de un miembro en el libro de la compañía: como la del busto, pero con la skin de ese
 * jugador. Si está conectado sale de la lista de jugadores; si no, de su perfil, que se pide a Mojang
 * como el de las cabezas y llega al cabo de un momento (mientras, la skin por defecto).
 *
 * <p>Lleva un UUID propio y no el del jugador, por lo mismo que el busto: Cosmetic Armor le pondría el
 * disfraz de quien está jugando.
 */
public final class MemberMannequin extends BustMannequin {
   private ResolvableProfile profile;
   /** La skin del perfil, que el gestor de skins va bajando de Mojang; mientras, la de por defecto. */
   private java.util.function.Supplier<PlayerSkin> lookup;

   public MemberMannequin(ClientLevel level, GameProfile profile) {
      super(level, profile);
      // Todas las capas de la skin: chaqueta, mangas, perneras y sombrero.
      this.getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte)0x7F);
   }

   /** El perfil del miembro, con el que se busca su skin. */
   public void setProfile(ResolvableProfile profile) {
      if (this.profile == null || !this.profile.equals(profile)) {
         this.profile = profile;
         this.lookup = Minecraft.getInstance().getSkinManager().createLookup(profile.partialProfile(), false);
      }
   }

   @Override
   public PlayerSkin getSkin() {
      Minecraft minecraft = Minecraft.getInstance();
      if (this.profile == null) {
         return super.getSkin();
      }

      java.util.UUID id = this.profile.partialProfile().id();
      if (id != null && minecraft.getConnection() != null) {
         PlayerInfo info = minecraft.getConnection().getPlayerInfo(id);
         if (info != null) {
            return info.getSkin();
         }
      }

      return this.lookup != null ? this.lookup.get() : super.getSkin();
   }
}
