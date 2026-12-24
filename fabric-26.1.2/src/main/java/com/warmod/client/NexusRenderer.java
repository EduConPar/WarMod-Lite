package com.warmod.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.warmod.company.NexusEntity;
import com.warmod.domain.BannerData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/**
 * Pinta el nexo como un estandarte de pie con el de la compañía.
 *
 * <p>Usa el estandarte de vanilla tal cual ({@link BannerRenderer#submitSpecial}, lo mismo que dibuja
 * un estandarte en la mano), así que no trae modelo ni texturas propias. El estandarte llega del
 * servidor como JSON en los datos sincronizados de la entidad.
 *
 * <p>En 1.21.11 los renderizadores de entidad trabajan con un estado que se copia de la entidad cada
 * fotograma ({@link State}) y luego se «envía» a dibujar; por eso no se parece al de NeoForge 1.21.1,
 * que pintaba el modelo pieza a pieza.
 */
public class NexusRenderer extends EntityRenderer<NexusEntity, NexusRenderer.State> {
   private static final Gson GSON = new Gson();

   private final BannerRenderer banner;
   private final Map<String, Parsed> parsed = new HashMap<>();

   public NexusRenderer(EntityRendererProvider.Context context) {
      super(context);
      this.banner = new BannerRenderer(context.getModelSet(), context.getSprites());
      this.shadowRadius = 0.4F;
   }

   @Override
   public State createRenderState() {
      return new State();
   }

   @Override
   public void extractRenderState(NexusEntity entity, State state, float partialTick) {
      super.extractRenderState(entity, state, partialTick);
      Parsed banner = this.parse(entity);
      state.yRot = entity.getYRot();
      state.base = banner.base;
      state.layers = banner.layers;
      state.hurt = entity.hurtTime > 0;
   }

   @Override
   public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
      pose.pushPose();
      pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.yRot));
      // El estandarte de vanilla se dibuja desde la esquina de su bloque: se centra en la entidad.
      pose.translate(-0.5F, 0.0F, -0.5F);
      int overlay = state.hurt ? OverlayTexture.pack(0, 3) : OverlayTexture.NO_OVERLAY;
      this.banner.submitSpecial(net.minecraft.world.level.block.BannerBlock.AttachmentType.GROUND, pose, collector, state.lightCoords, overlay, state.base, state.layers, state.outlineColor);
      pose.popPose();
      super.submit(state, pose, collector, camera);
   }

   private Parsed parse(NexusEntity entity) {
      String json = entity.bannerJson();
      Parsed cached = this.parsed.get(json);
      if (cached != null) {
         return cached;
      }

      Parsed result = new Parsed(DyeColor.WHITE, BannerPatternLayers.EMPTY);
      try {
         BannerData data = json.isEmpty() ? null : GSON.fromJson(json, BannerData.class);
         if (data != null) {
            DyeColor base = DyeColor.byName(data.baseColor(), DyeColor.WHITE);
            List<BannerPatternLayers.Layer> layers = new ArrayList<>();
            HolderLookup.RegistryLookup<BannerPattern> patterns = entity.level().registryAccess().lookup(Registries.BANNER_PATTERN).orElse(null);
            if (patterns != null) {
               for (BannerData.Layer layer : data.layers()) {
                  Identifier id = Identifier.tryParse(layer.pattern());
                  if (id != null) {
                     patterns.get(ResourceKey.create(Registries.BANNER_PATTERN, id))
                        .ifPresent(p -> layers.add(new BannerPatternLayers.Layer(p, DyeColor.byName(layer.color(), base))));
                  }
               }
            }

            result = new Parsed(base, new BannerPatternLayers(layers));
         }
      } catch (RuntimeException ignored) {
         // Un estandarte ilegible se pinta blanco liso antes que tumbar el render.
      }

      if (this.parsed.size() > 64) {
         this.parsed.clear();
      }

      this.parsed.put(json, result);
      return result;
   }

   /** Lo que hace falta de la entidad para dibujarla en un fotograma. */
   public static class State extends EntityRenderState {
      public float yRot;
      public DyeColor base = DyeColor.WHITE;
      public BannerPatternLayers layers = BannerPatternLayers.EMPTY;
      public boolean hurt;
   }

   private record Parsed(DyeColor base, BannerPatternLayers layers) {
   }
}
