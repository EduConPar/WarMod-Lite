package com.warmod.util;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Un sonido que solo oye un jugador. En 1.21.1 era {@code ServerPlayer.playNotifySound}, que ya no
 * existe en 1.21.11; aquí se manda el paquete a mano, igual que hace {@code WarTicker}.
 */
public final class Sounds {
   private Sounds() {
   }

   public static void notify(ServerPlayer player, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch) {
      player.connection.send(new ClientboundSoundPacket(
         sound, source, player.getX(), player.getY(), player.getZ(), volume, pitch, player.level().getRandom().nextLong()
      ));
   }

   public static void notify(ServerPlayer player, SoundEvent sound, SoundSource source, float volume, float pitch) {
      notify(player, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source, volume, pitch);
   }
}
