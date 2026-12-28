package me.haydenb.assemblylinemachines.registry.utils;

import java.util.Arrays;
import java.util.List;

import org.apache.commons.lang3.Validate;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.util.Lazy;

/**
 * The CountIngredient is a special kind of ingredient which supports addition of a count field.
 */
public class CountIngredient {

	private final int count;
	private final Lazy<Ingredient> ingredient;

	private CountIngredient(Lazy<Ingredient> ingredient, int count) {
		Validate.isTrue(count > 0, "count must be greater than 0 for CountIngredients.");
		this.count = count;
		this.ingredient = ingredient;
	}

	public boolean test(ItemStack stack) {
		return test(stack, false);
	}

	public boolean test(ItemStack stack, boolean ignoreCount) {
		if(!ingredient.get().test(stack)) return false;
		return ignoreCount || stack.getCount() >= count;
	}

	public int getCount() {
		return count;
	}

	public boolean isEmpty() {
		return ingredient.get().isEmpty();
	}

	public List<ItemStack> getCountModifiedItemStacks(){
		return Arrays.asList(ingredient.get().getItems()).stream().map((is) -> {
			ItemStack cs = is.copy();
			cs.setCount(count);
			return cs;
		}).toList();
	}

	public static CountIngredient fromNetwork(RegistryFriendlyByteBuf buffer) {
		Ingredient ingredient = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
		int count = buffer.readInt();
		return new CountIngredient(Lazy.of(() -> ingredient), count);
	}

	public void toNetwork(RegistryFriendlyByteBuf buffer) {
		Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient.get());
		buffer.writeInt(count);
	}

	public static CountIngredient fromJson(JsonObject json) {
		int count = GsonHelper.isValidNode(json, "count") ? GsonHelper.getAsInt(json, "count") : 1;
		JsonObject ingredientJson = json.deepCopy();
		ingredientJson.remove("count");
		Lazy<Ingredient> ingredient = Lazy.of(() -> Ingredient.CODEC.parse(JsonOps.INSTANCE, ingredientJson).getOrThrow());
		return new CountIngredient(ingredient, count);
	}

	public JsonObject toJson() {
		com.google.gson.JsonElement encoded = Ingredient.CODEC.encodeStart(JsonOps.INSTANCE, ingredient.get()).getOrThrow();
		JsonObject ingJson = encoded.getAsJsonObject();
		if(count > 1) {
			ingJson.addProperty("count", count);
		}
		return ingJson;
	}

	public static CountIngredient of(Ingredient ingredient) {
		return of(ingredient, 1);
	}

	public static CountIngredient of(Ingredient ingredient, int count) {
		return new CountIngredient(Lazy.of(() -> ingredient), count);
	}
}
