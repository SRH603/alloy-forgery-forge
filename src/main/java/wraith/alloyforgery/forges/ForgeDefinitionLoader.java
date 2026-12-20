package wraith.alloyforgery.forges;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModFileInfo;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class ForgeDefinitionLoader {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String SUBDIRECTORY = "alloy_forges";
    private static final String GLOBAL_DIRECTORY = "moddata";
    private static final String JSON_EXTENSION = ".json";

    private ForgeDefinitionLoader() {
    }

    public static Map<ResourceLocation, ForgeDefinition> loadAll() {
        Map<ResourceLocation, JsonObject> rawFiles = new LinkedHashMap<>();

        for (IModFileInfo modFile : ModList.get().getModFiles()) {
            collectFrom(modFile.getFile().findResource("data"), rawFiles);
        }
        collectFrom(FMLPaths.GAMEDIR.get().resolve(GLOBAL_DIRECTORY), rawFiles);

        return parseAll(rawFiles, ForgeDefinitionLoader::isNamespaceLoaded);
    }

    static Map<ResourceLocation, ForgeDefinition> parseAll(Map<ResourceLocation, JsonObject> rawFiles,
                                                           Predicate<String> namespaceLoaded) {
        Map<ResourceLocation, ForgeDefinition> definitions = new LinkedHashMap<>();

        rawFiles.forEach((id, json) -> {
            try {
                ForgeDefinition definition = ForgeDefinition.fromJson(json);
                if (!namespaceLoaded.test(definition.material().getNamespace())) {
                    LOGGER.debug("Skipping forge {}: material {} is from a mod that is not loaded", id, definition.material());
                    return;
                }

                List<ResourceLocation> materials = definition.additionalMaterials().stream()
                        .filter(material -> namespaceLoaded.test(material.getNamespace()))
                        .toList();
                definitions.put(id, definition.withAdditionalMaterials(materials));
            } catch (JsonParseException | IllegalArgumentException exception) {
                LOGGER.error("Invalid forge definition {}: {}", id, exception.getMessage());
            }
        });

        return Collections.unmodifiableMap(definitions);
    }

    private static boolean isNamespaceLoaded(String namespace) {
        return "minecraft".equals(namespace) || ModList.get().isLoaded(namespace);
    }

    private static void collectFrom(Path dataRoot, Map<ResourceLocation, JsonObject> out) {
        if (dataRoot == null || !Files.isDirectory(dataRoot)) return;

        try (Stream<Path> namespaces = Files.list(dataRoot)) {
            namespaces.filter(Files::isDirectory).forEach(namespaceDir -> collectNamespace(namespaceDir, out));
        } catch (IOException exception) {
            LOGGER.error("Unable to list forge definitions in {}", dataRoot, exception);
        }
    }

    private static void collectNamespace(Path namespaceDir, Map<ResourceLocation, JsonObject> out) {
        String namespace = namespaceDir.getFileName().toString().replace("/", "");
        Path definitionsDir = namespaceDir.resolve(SUBDIRECTORY);
        if (!Files.isDirectory(definitionsDir)) return;

        try (Stream<Path> files = Files.walk(definitionsDir)) {
            files.filter(path -> path.toString().endsWith(JSON_EXTENSION)).forEach(file -> {
                String relative = definitionsDir.relativize(file).toString().replace('\\', '/');
                String path = relative.substring(0, relative.length() - JSON_EXTENSION.length());
                ResourceLocation id = ResourceLocation.tryBuild(namespace, path);

                if (id == null) {
                    LOGGER.error("Ignoring forge definition with invalid name: {}", file);
                    return;
                }
                readJson(file).ifPresent(json -> out.put(id, json));
            });
        } catch (IOException exception) {
            LOGGER.error("Unable to read forge definitions in {}", definitionsDir, exception);
        }
    }

    private static Optional<JsonObject> readJson(Path file) {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element.isJsonObject()) return Optional.of(element.getAsJsonObject());
            LOGGER.error("Forge definition {} is not a JSON object", file);
        } catch (IOException | JsonParseException exception) {
            LOGGER.error("Unable to parse forge definition {}", file, exception);
        }
        return Optional.empty();
    }
}
