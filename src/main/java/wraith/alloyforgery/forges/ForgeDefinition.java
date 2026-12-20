package wraith.alloyforgery.forges;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import wraith.alloyforgery.AlloyForgery;

import java.util.ArrayList;
import java.util.List;

public record ForgeDefinition(int forgeTier,
                              float speedMultiplier,
                              int fuelCapacity,
                              int maxSmeltTime,
                              ResourceLocation material,
                              List<ResourceLocation> additionalMaterials) {

    public static final int BASE_MAX_SMELT_TIME = 200;
    public static final float DEFAULT_SPEED_MULTIPLIER = 1f;
    public static final int DEFAULT_FUEL_CAPACITY = 48000;

    public ForgeDefinition {
        if (forgeTier < 0) throw new IllegalArgumentException("Forge tier must not be negative: " + forgeTier);
        if (speedMultiplier <= 0) throw new IllegalArgumentException("Speed multiplier must be positive: " + speedMultiplier);
        if (fuelCapacity <= 0) throw new IllegalArgumentException("Fuel capacity must be positive: " + fuelCapacity);
        additionalMaterials = List.copyOf(additionalMaterials);
    }

    public static ForgeDefinition fromJson(JsonObject json) {
        int tier = GsonHelper.getAsInt(json, "tier");
        float speedMultiplier = GsonHelper.getAsFloat(json, "speed_multiplier", DEFAULT_SPEED_MULTIPLIER);
        int fuelCapacity = GsonHelper.getAsInt(json, "fuel_capacity", DEFAULT_FUEL_CAPACITY);
        ResourceLocation material = parseId(GsonHelper.getAsString(json, "material"));

        List<ResourceLocation> additional = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "additional_materials", new JsonArray())) {
            additional.add(parseId(GsonHelper.convertToString(element, "additional_materials")));
        }

        if (speedMultiplier <= 0) throw new JsonSyntaxException("speed_multiplier must be positive");
        if (fuelCapacity <= 0) throw new JsonSyntaxException("fuel_capacity must be positive");
        if (tier < 0) throw new JsonSyntaxException("tier must not be negative");

        int maxSmeltTime = (int) (BASE_MAX_SMELT_TIME / speedMultiplier);
        return new ForgeDefinition(tier, speedMultiplier, fuelCapacity, maxSmeltTime, material, additional);
    }

    private static ResourceLocation parseId(String raw) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null) throw new JsonSyntaxException("Invalid block id: " + raw);
        return id;
    }

    public ResourceLocation controllerId() {
        return AlloyForgery.id(material.getPath() + "_forge_controller");
    }

    public ForgeDefinition withAdditionalMaterials(List<ResourceLocation> materials) {
        return new ForgeDefinition(forgeTier, speedMultiplier, fuelCapacity, maxSmeltTime, material, materials);
    }

    public boolean isBlockValid(Block block) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
        return material.equals(key) || additionalMaterials.contains(key);
    }
}
