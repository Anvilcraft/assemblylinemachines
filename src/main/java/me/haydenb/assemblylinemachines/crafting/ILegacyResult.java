package me.haydenb.assemblylinemachines.crafting;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;

public interface ILegacyResult {
    ResourceLocation getId();
    RecipeSerializer<?> getType();
    void serializeRecipeData(JsonObject json);
}
