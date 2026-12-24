package com.warmod;

import com.warmod.book.BookSignatureRegistry;
import com.warmod.calendar.CalendarAnnouncer;
import com.warmod.calendar.CalendarCommand;
import com.warmod.calendar.CalendarDays;
import com.warmod.command.FactionCommand;
import com.warmod.command.NationCommand;
import com.warmod.command.WarCommand;
import com.warmod.config.WarModConfig;
import com.warmod.domain.PlayerInvite;
import com.warmod.dynmap.DynmapBridge;
import com.warmod.dynmap.SeasonWeb;
import com.warmod.i18n.Msg;
import com.warmod.state.StateListener;
import com.warmod.state.WarState;
import com.warmod.state.WarStateStorage;
import com.warmod.war.BorderRenderer;
import com.warmod.war.RegionPainter;
import com.warmod.war.SpectateClientState;
import com.warmod.war.SpectateCyclePayload;
import com.warmod.war.SpectateStatePayload;
import com.warmod.war.TerritoryTitles;
import com.warmod.war.WarTicker;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada de warMod lite (Fabric 1.21.11).
 *
 * <p>Es el mismo arranque que el de NeoForge, que es la referencia, en el mismo orden para que se
 * puedan comparar línea a línea. Lo que no está aquí es lo que la versión lite no lleva: la
 * protección de territorio, las clases y los árboles de habilidades, y la compatibilidad con mods que
 * solo existen en NeoForge (Epic Fight, Iron's Spellbooks, Sable, Cosmetic Armor, Streams).
 */
public class WarMod implements ModInitializer {
   public static final String MOD_ID = "warmod";
   public static final Logger LOGGER = LoggerFactory.getLogger("warmod");
   /** Config viva del mod. Se rellena al arrancar antes de tocar nada más. */
   public static WarModConfig config;
   /** Mods opcionales detectados al arrancar (ver "suggests" en fabric.mod.json). */
   public static boolean sereneSeasonsLoaded;
   public static boolean dynmapLoaded;
   /** Simple Voice Chat: con él, cada party estrena un grupo de voz privado. */
   public static boolean voiceChatLoaded;
   /** Camerapture: con él se aplican sus arreglos de copias (opción {@code cameraptureFixes}). */
   public static boolean cameraptureLoaded;
   /** Servidor actual, para que {@link com.warmod.calendar.CalendarApi} pueda leer la fecha sin contexto. */
   public static volatile MinecraftServer currentServer;
   private final WarState state = new WarState();
   /**
    * Estado político vivo, para que otros mods (como bounty) puedan leer naciones y facciones. Solo
    * se crea una instancia, en {@link #onInitialize}.
    */
   private static volatile WarState activeState;

   /** @return null si warMod todavía no ha arrancado. */
   public static WarState state() {
      return activeState;
   }

   private DynmapBridge bridge;
   private RegionPainter painter;
   private WarTicker warTicker;
   private BorderRenderer borders;
   private TerritoryTitles titles;
   private WarStateStorage storage;
   private boolean storageHealthy = true;
   /** El ticker vivo, para que el manejador estático del paquete pueda llegar a él. */
   private static volatile WarTicker activeTicker;
   /** Accesible para los mixins que sustituyen eventos de NeoForge (ver {@code mixin}). */
   public static volatile com.warmod.war.WarMapVisibility mapVisibility;

   @Override
   public void onInitialize() {
      activeState = this.state;
      try {
         config = WarModConfig.load(FabricLoader.getInstance().getConfigDir());
      } catch (IOException e) {
         LOGGER.error("Failed to load config, using defaults", e);
         config = new WarModConfig(WarModConfig.DEFAULT_LANGUAGE);
      }
      com.warmod.protection.NationGrace.configure(config.nationWarGraceDays, config.nationStarterProtectionDays);
      com.warmod.protection.Protection.configure(config.territoryProtection);

      FabricLoader loader = FabricLoader.getInstance();
      sereneSeasonsLoaded = loader.isModLoaded("sereneseasons");
      dynmapLoaded = loader.isModLoaded("dynmap");
      voiceChatLoaded = loader.isModLoaded("voicechat");
      cameraptureLoaded = loader.isModLoaded("camerapture");
      BookSignatureRegistry.register();
      com.warmod.company.CompanyEntities.register();
      registerPayloads();

      Msg.init(config.language());
      this.bridge = new DynmapBridge(this.state, config.dynmapWebPath());
      this.state.addListener(this.bridge);
      com.warmod.company.CompanyService.init(this.state, this.bridge);
      com.warmod.mail.MailService.init(this.state);
      com.warmod.contract.ContractService.init(this.state);
      // Solo si Dynmap está: en un cliente no lo está, y su API ni siquiera se puede cargar.
      if (dynmapLoaded) {
         com.warmod.dynmap.DynmapApiListener.register(this.bridge);
      }
      this.painter = new RegionPainter(this.state);
      this.warTicker = new WarTicker(this.state, this.bridge);
      this.borders = new BorderRenderer(this.state);
      this.titles = new TerritoryTitles(this.state);
      activeTicker = this.warTicker;
      mapVisibility = new com.warmod.war.WarMapVisibility(this.state, this.bridge);

      // Parties: los de la misma no se hacen daño. Va antes que cualquier otro cálculo de daño.
      ServerLivingEntityEvents.ALLOW_DAMAGE.register(com.warmod.party.PartyService.get()::allowDamage);

      // Cualquier menú de servidor, de este mod o de otro, puede sustituirse por una pantalla de FancyMenu.
      com.warmod.fancymenu.MenuMirror.init();

      ServerTickEvents.END_SERVER_TICK.register(server -> {
         this.painter.tick(server);
         this.warTicker.tick(server);
         this.borders.tick(server);
         this.titles.tick(server);
         // En guerra no se puede estar oculto en el Dynmap.
         if (dynmapLoaded) {
            mapVisibility.tick(server);
         }
         // Una vez por minuto: almacenes de nexo a disco, y compañías abandonadas o sin nexo a tiempo, fuera.
         if (server.getTickCount() % 1200 == 0) {
            com.warmod.company.CompanyService.get().sweep(server);
            com.warmod.mail.MailService.get().sweep();
            com.warmod.contract.ContractService.get().sweep(server);
         }

         if (server.getTickCount() % 100 == 0) {
            com.warmod.contract.ContractService.get().tickFast();
         }

         com.warmod.party.PartyService.get().tick(server);
         com.warmod.fancymenu.MenuMirror.tick(server);
      });
      ServerTickEvents.END_LEVEL_TICK.register(level -> {
         if (config.enableCalendar) {
            if (sereneSeasonsLoaded && config.alignSeasonToCalendar && level.dimension() == Level.OVERWORLD) {
               alignSeason(level);
            }

            CalendarAnnouncer.tick(level);
         }

         if (dynmapLoaded && config.enableDynmapSeasonWidget) {
            SeasonWeb.tick(level);
         }
      });
      UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
         if (world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
            BlockPos clicked = hitResult.getBlockPos();
            // El bloque que se va a tocar y el hueco donde iría lo que se coloque: los dos tienen que
            // estar permitidos, porque colocar en el borde afecta al chunk de al lado.
            BlockPos placed = clicked.relative(hitResult.getDirection());
            // Abrir un cofre no es construir: lo que se pide sobre el bloque tocado depende de si
            // tiene inventario detrás. Donde iría lo que se coloque siempre se pide construir.
            com.warmod.domain.NationPermission needed = level.getBlockEntity(clicked) instanceof net.minecraft.world.Container
               ? com.warmod.domain.NationPermission.CONTAINERS
               : com.warmod.domain.NationPermission.BUILD;
            if (!com.warmod.protection.BlockGuard.allows(this.state, level, clicked, serverPlayer, needed)
               || !com.warmod.protection.BlockGuard.allows(this.state, level, placed, serverPlayer)) {
               return refuse(serverPlayer, level, placed, clicked);
            }

            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BannerItem && !this.warTicker.onBannerPlaced(serverPlayer, level, placed, clicked, stack)) {
               return refuse(serverPlayer, level, placed, clicked);
            }

            // Nadie puede tapiar el nexo de una compañía a mano: el bloque que lo dejaría sin salida no se pone.
            if (stack.getItem() instanceof net.minecraft.world.item.BlockItem
               && !serverPlayer.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
               com.warmod.company.CompanyService companies = com.warmod.company.CompanyService.get();
               if (companies != null && !companies.allowPlacement(level, java.util.Set.of(placed.immutable()))) {
                  serverPlayer.sendSystemMessage(Msg.err("warmod.company.nexus.err.would_enclose"));
                  return refuse(serverPlayer, level, placed, clicked);
               }
            }
         }

         return InteractionResult.PASS;
      });
      PlayerBlockBreakEvents.BEFORE.register((world, player, pos, blockState, blockEntity) ->
         !(world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer)
            || com.warmod.protection.BlockGuard.allows(this.state, level, pos, serverPlayer)
               && this.warTicker.onBannerBreaking(serverPlayer, level, pos));
      ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
         if (entity instanceof ServerPlayer player) {
            this.warTicker.onPlayerDying(player, source);
         }

         return true;
      });
      ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> this.warTicker.onPlayerRespawned(newPlayer));
      // Marca de combate entre jugadores, en guerra o fuera de ella: desconectarse marcado es morir.
      if (config.combatTagSeconds > 0) {
         com.warmod.combat.CombatTag combatTag = com.warmod.combat.CombatTag.get();
         ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> combatTag.onDamaged(entity, source));
         ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
               combatTag.onDeath(player);
            }
         });
         // Antes que el resto de oyentes de desconexión, igual que la prioridad HIGH de NeoForge.
         ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> combatTag.onLogout(handler.player));
         ServerTickEvents.END_SERVER_TICK.register(combatTag::tick);
         // Sin cohetes con los élitros mientras se está marcado (la perla va por EnderpearlItemMixin).
         net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, world, hand) -> {
            if (config.combatTagLimitsMobility
               && player instanceof ServerPlayer serverPlayer
               && player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.FireworkRocketItem
               && player.isFallFlying()
               && combatTag.isTagged(player.getUUID())) {
               serverPlayer.containerMenu.sendAllDataToRemote();
               return InteractionResult.FAIL;
            }

            return InteractionResult.PASS;
         });
      }
      // Las explosiones y el comando de Dynmap van por mixins: ver ExplosionImplMixin y CommandsMixin.
      ServerLifecycleEvents.SERVER_STARTED.register(server -> {
         this.storage = new WarStateStorage(server.getWorldPath(LevelResource.ROOT).resolve("data/warmod/state.json"));
         java.nio.file.Path calendar = server.getWorldPath(LevelResource.ROOT).resolve("data/warmod/calendar.json");
         migrateSkipNightCalendar(server.getWorldPath(LevelResource.ROOT).resolve("data/skipnight/calendar.json"), calendar);
         CalendarDays.load(calendar);

         try {
            this.storage.load(this.state);
            LOGGER.info("Loaded {} zones and {} factions", this.state.zones().size(), this.state.factions().size());
         } catch (WarStateStorage.CorruptStateException e) {
            this.storageHealthy = false;
            LOGGER.error(
               "warMod state file is CORRUPT. Political data was NOT loaded and will NOT be saved this session to protect the backup at {}. Fix or delete the state file and restart.",
               e.backup,
               e
            );
         } catch (IOException e) {
            this.storageHealthy = false;
            LOGGER.error("Failed to read warMod state; saving disabled for this session", e);
         }

         com.warmod.mail.MailService.get().onServerStarted(server, server.getWorldPath(LevelResource.ROOT).resolve("data/warmod/mail.json"));
         com.warmod.party.PartyService.get().onServerStarted(server, server.getWorldPath(LevelResource.ROOT).resolve("data/warmod/parties.json"));
         this.state.addListener(new StateListener() {
            @Override
            public void stateChanged() {
               WarMod.this.saveState();
            }
         });

         for (ServerLevel level : server.getAllLevels()) {
            for (ArmorStand stand : level.getEntities(EntityTypeTest.forClass(ArmorStand.class), s -> s.entityTags().contains("warmod_hologram"))) {
               stand.discard();
            }
         }

         this.bridge.onServerStarted(server);
         currentServer = server;
         if (config.enableCalendar) {
            LOGGER.info("Calendario activo. Fecha actual: {}", com.warmod.calendar.CalendarApi.currentDateString());
         }

         if (dynmapLoaded && config.enableDynmapSeasonWidget) {
            SeasonWeb.onServerStarted();
         }
      });
      ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
         this.saveState();
         if (dynmapLoaded) {
            mapVisibility.releaseAll();
         }
         com.warmod.mail.MailService.get().onServerStopping();
         com.warmod.party.PartyService.get().onServerStopping();
         this.bridge.onServerStopping();
         currentServer = null;
      });
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
         ServerPlayer player = handler.player;
         this.warTicker.onPlayerDisconnect(player);
         this.titles.forget(player);
         this.state.companies().touch(player.getUUID(), System.currentTimeMillis());
         com.warmod.party.PartyService.get().onLogout(player);
      });
      ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
         ServerPlayer player = handler.player;
         this.warTicker.onPlayerJoin(player);
         CompletableFuture.delayedExecutor(15L, TimeUnit.SECONDS).execute(() -> this.bridge.refreshDescriptions());
         // Estar conectado cuenta como actividad de su compañía: es lo que la salva de disolverse por abandono.
         this.state.companies().touch(player.getUUID(), System.currentTimeMillis());
         List<PlayerInvite> companyInvites = this.state.companies().invitesFor(player.getUUID());
         if (!companyInvites.isEmpty()) {
            String companyNames = companyInvites.stream()
               .map(i -> this.state.companies().byId(i.zoneId()).map(c -> c.displayName).orElse(i.zoneId()))
               .collect(Collectors.joining(", "));
            player.sendSystemMessage(Msg.info("warmod.login.company_invites", companyNames));
         }

         com.warmod.mail.MailService.get().loginSummary(player);
         com.warmod.party.PartyService.get().onLogin(player);
         List<PlayerInvite> invites = this.state.invitesFor(player.getUUID());
         if (!invites.isEmpty()) {
            String zoneNames = invites.stream()
               .map(i -> this.state.zone(i.zoneId()).map(z -> z.displayName).orElse(i.zoneId()))
               .collect(Collectors.joining(", "));
            player.sendSystemMessage(Msg.info("warmod.login.invites", zoneNames));
         }
      });
      CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
         new NationCommand(this.state, this.bridge, this.painter, this.borders).register(dispatcher);
         new FactionCommand(this.state).register(dispatcher);
         new com.warmod.command.LeaderCommands(this.state).register(dispatcher);
         new com.warmod.command.CompanyCommand(this.state, this.painter).register(dispatcher);
         new com.warmod.mail.MailCommand(this.state).register(dispatcher);
         new com.warmod.contract.ContractCommand(this.state).register(dispatcher);
         new WarCommand(this.state, this.warTicker).register(dispatcher);
         com.warmod.party.PartyCommand.register(dispatcher);
         com.warmod.fancymenu.MenuMirror.register(dispatcher);
         com.warmod.command.WarModCommand.register(dispatcher);
         if (config.enableCalendar) {
            CalendarCommand.register(dispatcher);
         }
      });
      LOGGER.info("warMod lite initialized (Serene Seasons: {}, Dynmap: {}, Simple Voice Chat: {})", sereneSeasonsLoaded, dynmapLoaded, voiceChatLoaded);
   }

   private static InteractionResult refuse(ServerPlayer player, ServerLevel level, BlockPos placed, BlockPos clicked) {
      player.containerMenu.sendAllDataToRemote();
      player.connection.send(new ClientboundBlockUpdatePacket(level, placed));
      player.connection.send(new ClientboundBlockUpdatePacket(level, clicked));
      return InteractionResult.FAIL;
   }

   /**
    * Los paquetes. Un cliente sin el mod no tiene los canales: quien envía comprueba antes con
    * {@code ServerPlayNetworking.canSend}, y el cliente, si no puede enviar, simplemente no manda nada.
    */
   private static void registerPayloads() {
      PayloadTypeRegistry.serverboundPlay().register(SpectateCyclePayload.TYPE, SpectateCyclePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(SpectateCyclePayload.TYPE, (payload, context) -> context.server().execute(() -> {
         WarTicker ticker = activeTicker;
         if (ticker != null) {
            ticker.cycleSpectate(context.player(), payload.direction());
         }
      }));
      // Los de servidor a cliente se registran aquí y se manejan en WarModClient.
      PayloadTypeRegistry.clientboundPlay().register(com.warmod.fancymenu.MenuMirrorPayload.TYPE, com.warmod.fancymenu.MenuMirrorPayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(com.warmod.mail.OpenChatPayload.TYPE, com.warmod.mail.OpenChatPayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(com.warmod.fancymenu.NativeBookPayload.TYPE, com.warmod.fancymenu.NativeBookPayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpectateStatePayload.TYPE, SpectateStatePayload.CODEC);
   }

   /**
    * Fija el ciclo de estaciones al punto que le corresponde a la fecha de hoy. Se hace cada tick
    * porque es solo asignar un entero: Serene Seasons ya guarda y sincroniza con los clientes cada
    * 20 ticks por su cuenta, así que no hace falta hacerlo aquí.
    */
   private static void alignSeason(ServerLevel level) {
      if (seasonAlignBroken) {
         return;
      }

      try {
         long time = level.getOverworldClockTime();
         com.warmod.compat.SereneSeasonsCompat.alignCycle(
            level, com.warmod.calendar.CalendarDays.dateFor(time / 24000L), Math.floorMod(time, 24000L) / 24000.0F
         );
      } catch (Throwable t) {
         seasonAlignBroken = true;
         LOGGER.error("No se pudo alinear el ciclo de Serene Seasons con la fecha; los colores se desfasarán.", t);
      }
   }

   private static boolean seasonAlignBroken;

   /**
    * En Fabric el calendario vivía antes en SkipNight, que lo guardaba en {@code data/skipnight/}. El
    * formato es el mismo, así que la primera vez se copia tal cual y la fecha sigue donde estaba en
    * vez de volver al 1 de marzo del año 1. El fichero de SkipNight no se toca.
    */
   private static void migrateSkipNightCalendar(java.nio.file.Path skipNight, java.nio.file.Path warMod) {
      if (java.nio.file.Files.exists(warMod) || !java.nio.file.Files.exists(skipNight)) {
         return;
      }

      try {
         java.nio.file.Files.createDirectories(warMod.getParent());
         java.nio.file.Files.copy(skipNight, warMod);
         LOGGER.info("Calendario de SkipNight copiado a {}", warMod);
      } catch (IOException e) {
         LOGGER.error("No se pudo copiar el calendario de SkipNight; la fecha empezará de cero", e);
      }
   }

   private void saveState() {
      if (this.storage != null) {
         if (!this.storageHealthy) {
            LOGGER.warn("Skipping warMod state save: state file was corrupt at startup");
         } else {
            try {
               this.storage.save(this.state);
            } catch (IOException e) {
               LOGGER.error("Failed to save warMod state", e);
            }
         }
      }
   }
}
