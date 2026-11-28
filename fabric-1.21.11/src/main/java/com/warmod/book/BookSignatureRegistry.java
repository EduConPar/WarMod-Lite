package com.warmod.book;

import net.fabricmc.fabric.api.item.v1.ComponentTooltipAppenderRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.CustomRecipe;

public final class BookSignatureRegistry {
    public static final DataComponentType<BookSignatureData> BOOK_SIGNATURE = DataComponentType.<BookSignatureData>builder()
        .persistent(BookSignatureData.CODEC)
        .build();

    /** La receta no tiene datos propios más allá de la categoría: el serializador especial de vanilla. */
    public static final CustomRecipe.Serializer<BookSignatureCloningRecipe> BOOK_SIGNATURE_CLONING =
        new CustomRecipe.Serializer<>(BookSignatureCloningRecipe::new);

    private BookSignatureRegistry() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "warmod:book_signature", BOOK_SIGNATURE);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, "warmod:book_signature_cloning", BOOK_SIGNATURE_CLONING);
        ComponentTooltipAppenderRegistry.addAfter(DataComponents.WRITTEN_BOOK_CONTENT, BOOK_SIGNATURE);
    }
}
