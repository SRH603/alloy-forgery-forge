package wraith.alloyforgery.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import wraith.alloyforgery.AlloyForgery;
import wraith.alloyforgery.forges.ForgeDefinition;
import wraith.alloyforgery.forges.ForgeRegistry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GeneratedDataPack {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String PACK_ID = AlloyForgery.MOD_ID + ":generated";
    private static final ResourceLocation PICKAXE_TAG_FILE = new ResourceLocation("minecraft", "tags/blocks/mineable/pickaxe.json");
    private static final String BLAST_FURNACE = "minecraft:blast_furnace";

    private GeneratedDataPack() {
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;

        Component title = Component.literal("Alloy Forgery generated data");
        event.addRepositorySource(consumer -> {
            Pack pack = Pack.readMetaAndCreate(PACK_ID, title, true,
                    id -> new GeneratedPackResources(id, title, buildFiles(ForgeRegistry.definitions())),
                    PackType.SERVER_DATA, Pack.Position.BOTTOM, PackSource.BUILT_IN);
            if (pack == null) {
                LOGGER.error("Unable to create the Alloy Forgery generated data pack");
                return;
            }
            consumer.accept(pack);
        });
    }

    static Map<ResourceLocation, String> buildFiles(Map<ResourceLocation, ForgeDefinition> definitions) {
        Map<ResourceLocation, String> files = new LinkedHashMap<>();
        JsonArray pickaxeValues = new JsonArray();

        definitions.forEach((definitionId, definition) -> {
            ResourceLocation controllerId = definition.controllerId();
            if (!ForgeRegistries.BLOCKS.containsKey(controllerId)) return;

            pickaxeValues.add(controllerId.toString());
            files.put(controllerId.withPath(path -> "loot_tables/blocks/" + path + ".json"), GSON.toJson(lootTable(controllerId)));

            if (ForgeRegistries.ITEMS.containsKey(definition.material())) {
                files.put(definitionId.withPath(path -> "recipes/" + path + ".json"), GSON.toJson(controllerRecipe(definition)));
            } else {
                LOGGER.warn("Forge {} has no crafting recipe: material {} has no item form", definitionId, definition.material());
            }
        });

        JsonObject pickaxeTag = new JsonObject();
        pickaxeTag.addProperty("replace", false);
        pickaxeTag.add("values", pickaxeValues);
        files.put(PICKAXE_TAG_FILE, GSON.toJson(pickaxeTag));

        return Map.copyOf(files);
    }

    static JsonObject controllerRecipe(ForgeDefinition definition) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shaped");
        recipe.addProperty("category", "misc");

        JsonArray pattern = new JsonArray();
        List.of("###", "#B#", "###").forEach(pattern::add);
        recipe.add("pattern", pattern);

        JsonObject key = new JsonObject();
        key.add("#", itemObject(definition.material().toString()));
        key.add("B", itemObject(BLAST_FURNACE));
        recipe.add("key", key);

        recipe.add("result", itemObject(definition.controllerId().toString()));
        return recipe;
    }

    static JsonObject lootTable(ResourceLocation controllerId) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", controllerId.toString());

        JsonArray entries = new JsonArray();
        entries.add(entry);

        JsonObject survivesExplosion = new JsonObject();
        survivesExplosion.addProperty("condition", "minecraft:survives_explosion");
        JsonArray conditions = new JsonArray();
        conditions.add(survivesExplosion);

        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", 1);
        pool.add("entries", entries);
        pool.add("conditions", conditions);

        JsonArray pools = new JsonArray();
        pools.add(pool);

        JsonObject table = new JsonObject();
        table.addProperty("type", "minecraft:block");
        table.add("pools", pools);
        return table;
    }

    private static JsonObject itemObject(String itemId) {
        JsonObject object = new JsonObject();
        object.addProperty("item", itemId);
        return object;
    }
}
