package com.warmod.client;

import com.warmod.WarMod;
import com.warmod.war.SpectateClientState;
import com.warmod.war.SpectateCyclePayload;
import com.warmod.war.SpectateStatePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * La mitad de cliente del mod: la cámara del modo espectador, el refresco gradual de color de
 * {@link SeasonColorRefresher}, la barra de localización de la party y la integración con FancyMenu.
 */
public final class WarModClient implements ClientModInitializer {
   private static final double ORBIT_DISTANCE = 4.0;
   private boolean attackWasDown;
   private boolean useWasDown;
   private boolean perspectiveWasDown;
   private final SeasonColorRefresher colorRefresher = new SeasonColorRefresher();

   @Override
   public void onInitializeClient() {
      boolean fancyMenu = FabricLoader.getInstance().isModLoaded("fancymenu");
      // Los elementos propios de FancyMenu, antes de que lea ningún diseño.
      if (fancyMenu) {
         try {
            com.warmod.client.fancymenu.FancyMenuElements.register();
         } catch (Throwable t) {
            WarMod.LOGGER.error("No se pudieron registrar los elementos de warMod en FancyMenu", t);
         }
      }

      // Paquetes del servidor.
      ClientPlayNetworking.registerGlobalReceiver(com.warmod.fancymenu.MenuMirrorPayload.TYPE,
         (payload, context) -> context.client().execute(() -> MenuMirrorClient.apply(payload)));
      // No trae nada: registrarlo le dice al servidor que este cliente pinta el libro de la compañía.
      ClientPlayNetworking.registerGlobalReceiver(com.warmod.fancymenu.NativeBookPayload.TYPE, (payload, context) -> {
      });
      ClientPlayNetworking.registerGlobalReceiver(com.warmod.mail.OpenChatPayload.TYPE,
         (payload, context) -> context.client().execute(() -> ClientHooks.openChat(payload.text())));
      ClientPlayNetworking.registerGlobalReceiver(SpectateStatePayload.TYPE,
         (payload, context) -> context.client().execute(() -> SpectateClientState.set(payload.active(), payload.targetId())));

      EntityRendererRegistry.register(com.warmod.company.CompanyEntities.NEXUS, NexusRenderer::new);

      ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
         MenuMirrorClient.hookScreen(screen);
         if (fancyMenu) {
            // La fila que se arrastra en una lista del libro va por encima de toda la pantalla.
            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) ->
               com.warmod.client.fancymenu.DragListElement.renderOverlay(graphics));
         }
      });

      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         SpectateClientState.clear();
      });
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         MenuMirrorClient.tick();
         this.tickSpectate(client);
         this.colorRefresher.tick(client);
      });
   }

   private void tickSpectate(Minecraft client) {
      if (client.player != null && SpectateClientState.active() && client.player.isSpectator()) {
         if (client.options.getCameraType() != CameraType.FIRST_PERSON) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
         }

         boolean canSend = ClientPlayNetworking.canSend(SpectateCyclePayload.TYPE);
         boolean attack = client.options.keyAttack.isDown();
         boolean use = client.options.keyUse.isDown();
         boolean perspective = client.options.keyTogglePerspective.isDown();
         if (canSend && attack && !this.attackWasDown) {
            ClientPlayNetworking.send(new SpectateCyclePayload(1));
         }

         if (canSend && use && !this.useWasDown) {
            ClientPlayNetworking.send(new SpectateCyclePayload(-1));
         }

         if (canSend && perspective && !this.perspectiveWasDown) {
            ClientPlayNetworking.send(new SpectateCyclePayload(0));
         }

         this.attackWasDown = attack;
         this.useWasDown = use;
         this.perspectiveWasDown = perspective;
         this.orbitTarget(client);
      } else {
         this.attackWasDown = this.useWasDown = this.perspectiveWasDown = false;
      }
   }

   private void orbitTarget(Minecraft client) {
      int targetId = SpectateClientState.targetId();
      if (targetId >= 0 && client.level != null && client.getCameraEntity() == client.player) {
         Entity target = client.level.getEntity(targetId);
         if (target != null) {
            Vec3 focus = target.position().add(0.0, target.getEyeHeight() * 0.8, 0.0);
            Vec3 pos = focus.subtract(client.player.getLookAngle().scale(ORBIT_DISTANCE));
            client.player.setDeltaMovement(Vec3.ZERO);
            client.player.setPos(pos.x, pos.y, pos.z);
         }
      }
   }
}
