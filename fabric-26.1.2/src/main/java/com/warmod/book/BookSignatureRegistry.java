package com.warmod.book;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class BookSignatureRegistry {
    public static final DataComponentType<BookSignatureData> BOOK_SIGNATURE = DataComponentType.<BookSignatureData>builder()
        .persistent(BookSignatureData.CODEC)
        .build();

    /** La receta no tiene datos propios más allá de la categoría: el serializador especial de vanilla. */
    private static final BookSignatureCloningRecipe BOOK_SIGNATURE_CLONING_INSTANCE = new BookSignatureCloningRecipe();
    public static final RecipeSerializer<BookSignatureCloningRecipe> BOOK_SIGNATURE_CLONING = new RecipeSerializer<>(
        MapCodec.unit(BOOK_SIGNATURE_CLONING_INSTANCE), StreamCodec.unit(BOOK_SIGNATURE_CLONING_INSTANCE));

    private BookSignatureRegistry() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "warmod:book_signature", BOOK_SIGNATURE);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, "warmod:book_signature_cloning", BOOK_SIGNATURE_CLONING);
        ItemComponentTooltipProviderRegistry.addAfter(DataComponents.WRITTEN_BOOK_CONTENT, BOOK_SIGNATURE);
    }
}
