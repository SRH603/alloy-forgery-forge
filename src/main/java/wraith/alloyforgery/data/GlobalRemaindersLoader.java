package wraith.alloyforgery.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GlobalRemaindersLoader extends SimpleJsonResourceReloadListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();

    public GlobalRemaindersLoader() {
        super(GSON, "forge_remainder");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Item, ItemStack> remainders = new LinkedHashMap<>();

        files.forEach((fileId, json) -> {
            try {
                JsonObject entries = GsonHelper.getAsJsonObject(GsonHelper.convertToJsonObject(json, "remainder file"), "remainders");
                for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                    Item input = GsonHelper.convertToItem(new JsonPrimitive(entry.getKey()), entry.getKey());
                    remainders.put(input, parseRemainder(entry.getValue()));
                }
            } catch (JsonParseException | IllegalArgumentException exception) {
                LOGGER.error("Invalid forge remainder file {}: {}", fileId, exception.getMessage());
            }
        });

        ForgeRemainders.replaceAll(remainders);
    }

    private static ItemStack parseRemainder(JsonElement value) {
        return value.isJsonObject()
                ? ShapedRecipe.itemStackFromJson(value.getAsJsonObject())
                : new ItemStack(GsonHelper.convertToItem(value, "item"));
    }
}
