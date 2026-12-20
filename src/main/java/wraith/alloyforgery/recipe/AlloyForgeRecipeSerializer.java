package wraith.alloyforgery.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class AlloyForgeRecipeSerializer implements RecipeSerializer<AlloyForgeRecipe> {

    @Override
    public AlloyForgeRecipe fromJson(ResourceLocation id, JsonObject json) {
        Map<Ingredient, Integer> inputs = parseInputs(GsonHelper.getAsJsonArray(json, "inputs"));
        int minForgeTier = GsonHelper.getAsInt(json, "min_forge_tier");
        int fuelPerTick = GsonHelper.getAsInt(json, "fuel_per_tick");
        if (fuelPerTick < 0) throw new JsonSyntaxException("fuel_per_tick must not be negative");

        Map<OverrideRange, PendingOutput.Override> overrides =
                parseOverrides(GsonHelper.getAsJsonObject(json, "overrides", new JsonObject()));
        JsonObject outputJson = GsonHelper.getAsJsonObject(json, "output");

        Optional<ItemStack> knownOutput = parseKnownOutput(outputJson);
        if (knownOutput.isPresent()) {
            ItemStack output = knownOutput.get();
            Map<OverrideRange, ItemStack> resolved = new LinkedHashMap<>();
            overrides.forEach((range, override) -> resolved.put(range, override.resolve(output)));
            return new AlloyForgeRecipe(id, inputs, output, minForgeTier, fuelPerTick, resolved,
                    Optional.empty(), Optional.empty());
        }

        PendingOutput pending = new PendingOutput(
                TagKey.create(Registries.ITEM, parseId(GsonHelper.getAsString(outputJson, "default"))),
                GsonHelper.getAsInt(outputJson, "count"),
                overrides);
        return new AlloyForgeRecipe(id, inputs, ItemStack.EMPTY, minForgeTier, fuelPerTick, Map.of(),
                Optional.empty(), Optional.of(pending));
    }

    private static Map<Ingredient, Integer> parseInputs(JsonArray array) {
        Map<IngredientKey, Integer> counts = new LinkedHashMap<>();

        for (JsonElement element : array) {
            JsonObject input = GsonHelper.convertToJsonObject(element, "input");
            int count = GsonHelper.getAsInt(input, "count", 1);
            if (count <= 0) throw new JsonSyntaxException("Input count must be positive, got " + count);

            counts.merge(IngredientKey.fromJson(input), count, Integer::sum);
        }

        if (counts.isEmpty()) throw new JsonSyntaxException("Inputs cannot be empty");
        if (counts.size() > AlloyForgeRecipe.MAX_DISTINCT_INPUTS) {
            throw new JsonSyntaxException("Recipe has more than " + AlloyForgeRecipe.MAX_DISTINCT_INPUTS + " distinct input ingredients");
        }

        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        if (total > AlloyForgeRecipe.MAX_TOTAL_INPUT) {
            throw new JsonSyntaxException("Recipe exceeded maximum input item count of " + AlloyForgeRecipe.MAX_TOTAL_INPUT);
        }

        Map<Ingredient, Integer> inputs = new LinkedHashMap<>();
        counts.forEach((key, count) -> inputs.put(key.toIngredient(), count));
        return inputs;
    }

    private static Map<OverrideRange, PendingOutput.Override> parseOverrides(JsonObject json) {
        Map<OverrideRange, PendingOutput.Override> overrides = new LinkedHashMap<>();

        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            OverrideRange range = OverrideRange.parse(entry.getKey())
                    .orElseThrow(() -> new JsonSyntaxException("Invalid override range token: " + entry.getKey()));
            JsonObject override = GsonHelper.convertToJsonObject(entry.getValue(), "override");

            overrides.put(range, override.has("id")
                    ? PendingOutput.Override.ofStack(parseStack(override))
                    : PendingOutput.Override.countOnly(GsonHelper.getAsInt(override, "count")));
        }

        return overrides;
    }

    private static Optional<ItemStack> parseKnownOutput(JsonObject output) {
        if (!output.has("priority")) return Optional.of(parseStack(output));
        if (!output.has("default")) {
            throw new JsonSyntaxException("Priority-based recipes must declare a 'default' tag");
        }

        int count = GsonHelper.getAsInt(output, "count");
        for (JsonElement element : GsonHelper.getAsJsonArray(output, "priority")) {
            ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.convertToString(element, "priority"));
            if (itemId != null && ForgeRegistries.ITEMS.containsKey(itemId)) {
                return Optional.of(new ItemStack(ForgeRegistries.ITEMS.getValue(itemId), count));
            }
        }

        return Optional.empty();
    }

    private static ItemStack parseStack(JsonObject json) {
        return new ItemStack(GsonHelper.getAsItem(json, "id"), GsonHelper.getAsInt(json, "count", 1));
    }

    private static ResourceLocation parseId(String raw) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null) throw new JsonSyntaxException("Invalid resource location: " + raw);
        return id;
    }

    @Override
    public AlloyForgeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        Map<Ingredient, Integer> inputs = buf.readMap(LinkedHashMap::new, Ingredient::fromNetwork, FriendlyByteBuf::readVarInt);
        ItemStack output = buf.readItem();
        int minForgeTier = buf.readVarInt();
        int fuelPerTick = buf.readVarInt();
        Map<OverrideRange, ItemStack> overrides = buf.readMap(LinkedHashMap::new,
                b -> new OverrideRange(b.readVarInt(), b.readVarInt()), FriendlyByteBuf::readItem);
        Optional<ResourceLocation> secondaryId = buf.readOptional(FriendlyByteBuf::readResourceLocation);

        return new AlloyForgeRecipe(id, inputs, output, minForgeTier, fuelPerTick, overrides, secondaryId, Optional.empty());
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, AlloyForgeRecipe recipe) {
        buf.writeMap(recipe.getIngredientsMap(), (b, ingredient) -> ingredient.toNetwork(b), FriendlyByteBuf::writeVarInt);
        buf.writeItem(recipe.getBaseOutput());
        buf.writeVarInt(recipe.getMinForgeTier());
        buf.writeVarInt(recipe.getFuelPerTick());
        buf.writeMap(recipe.getTierOverrides(), (b, range) -> {
            b.writeVarInt(range.lowerBound());
            b.writeVarInt(range.upperBound());
        }, FriendlyByteBuf::writeItem);
        buf.writeOptional(recipe.secondaryId(), FriendlyByteBuf::writeResourceLocation);
    }

    private record IngredientKey(String value, boolean isTag) {

        static IngredientKey fromJson(JsonObject input) {
            if (input.has("item")) return new IngredientKey(GsonHelper.getAsString(input, "item"), false);
            if (input.has("tag")) return new IngredientKey(GsonHelper.getAsString(input, "tag"), true);
            throw new JsonSyntaxException("An ingredient entry needs either a tag or an item");
        }

        Ingredient toIngredient() {
            return isTag
                    ? Ingredient.of(TagKey.create(Registries.ITEM, parseId(value)))
                    : Ingredient.of(GsonHelper.convertToItem(new JsonPrimitive(value), "item"));
        }
    }
}
