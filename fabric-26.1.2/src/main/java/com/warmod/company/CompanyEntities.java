package com.warmod.company;

import com.warmod.WarMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * La entidad del nexo, la primera que registra warMod.
 *
 * <p>Tres bloques de alto y uno de ancho: tiene que poder golpearse sin apuntar al milímetro, porque
 * romperlo es justo la jugada que la mecánica invita a hacer.
 *
 * <p>En Fabric los registros siguen abiertos durante la inicialización, así que se registra directo
 * en vez de con el {@code DeferredRegister} de NeoForge.
 */
public final class CompanyEntities {
   private static final ResourceKey<EntityType<?>> NEXUS_KEY =
      ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(WarMod.MOD_ID, "company_nexus"));

   public static final EntityType<NexusEntity> NEXUS = Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      NEXUS_KEY,
      EntityType.Builder.of(NexusEntity::new, MobCategory.MISC)
         .sized(1.0F, 3.0F)
         .clientTrackingRange(10)
         .fireImmune()
         .build(NEXUS_KEY)
   );

   private CompanyEntities() {
   }

   public static void register() {
      FabricDefaultAttributeRegistry.register(
         NEXUS,
         LivingEntity.createLivingAttributes()
            .add(Attributes.MAX_HEALTH, Math.max(1.0, WarMod.config == null ? 500.0 : WarMod.config.nexusHealth))
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
      );
   }
}
