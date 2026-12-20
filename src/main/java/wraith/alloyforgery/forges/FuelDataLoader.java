package wraith.alloyforgery.forges;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class FuelDataLoader extends SimpleJsonResourceReloadListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();

    public FuelDataLoader() {
        super(GSON, "alloy_forge_fuels");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Item, ForgeFuelRegistry.FuelDefinition> fuels = new LinkedHashMap<>();

        files.forEach((fileId, json) -> {
            try {
                for (JsonElement entry : GsonHelper.getAsJsonArray(GsonHelper.convertToJsonObject(json, "fuel file"), "fuels")) {
                    parseEntry(GsonHelper.convertToJsonObject(entry, "fuel"), fileId, fuels);
                }
            } catch (JsonParseException | IllegalArgumentException exception) {
                LOGGER.error("Invalid alloy forge fuel file {}: {}", fileId, exception.getMessage());
            }
        });

        ForgeFuelRegistry.replaceAll(fuels);
        LOGGER.debug("Loaded {} alloy forge fuels", fuels.size());
    }

    private static void parseEntry(JsonObject entry, ResourceLocation fileId, Map<Item, ForgeFuelRegistry.FuelDefinition> out) {
        Optional<Item> item = lookupItem(GsonHelper.getAsString(entry, "item"));
        if (item.isEmpty()) {
            LOGGER.debug("Skipping fuel {} in {}: item is not installed", entry.get("item"), fileId);
            return;
        }

        Optional<Item> returnItem = entry.has("return_item")
                ? lookupItem(GsonHelper.getAsString(entry, "return_item"))
                : Optional.empty();
        out.put(item.get(), new ForgeFuelRegistry.FuelDefinition(GsonHelper.getAsInt(entry, "fuel"), returnItem));
    }

    private static Optional<Item> lookupItem(String rawId) {
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || !ForgeRegistries.ITEMS.containsKey(id)) return Optional.empty();
        return Optional.ofNullable(ForgeRegistries.ITEMS.getValue(id));
    }
}
