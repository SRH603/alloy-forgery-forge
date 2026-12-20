package wraith.alloyforgery.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class GeneratedPackResources implements PackResources {

    static final int DATA_PACK_FORMAT = 15;

    private final String packId;
    private final Component description;
    private final Map<ResourceLocation, byte[]> files;

    GeneratedPackResources(String packId, Component description, Map<ResourceLocation, String> files) {
        this.packId = packId;
        this.description = description;

        Map<ResourceLocation, byte[]> encoded = new LinkedHashMap<>();
        files.forEach((location, json) -> encoded.put(location, json.getBytes(StandardCharsets.UTF_8)));
        this.files = Map.copyOf(encoded);
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.SERVER_DATA) return null;

        byte[] content = files.get(location);
        return content == null ? null : () -> new ByteArrayInputStream(content);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != PackType.SERVER_DATA) return;

        String prefix = path.endsWith("/") ? path : path + "/";
        files.forEach((location, content) -> {
            if (location.getNamespace().equals(namespace) && location.getPath().startsWith(prefix)) {
                output.accept(location, () -> new ByteArrayInputStream(content));
            }
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        if (type != PackType.SERVER_DATA) return Set.of();
        return files.keySet().stream().map(ResourceLocation::getNamespace).collect(Collectors.toUnmodifiableSet());
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) {
        return serializer == PackMetadataSection.TYPE
                ? (T) new PackMetadataSection(description, DATA_PACK_FORMAT)
                : null;
    }

    @Override
    public String packId() {
        return packId;
    }

    @Override
    public boolean isBuiltin() {
        return true;
    }

    @Override
    public boolean isHidden() {
        return true;
    }

    @Override
    public void close() {
    }
}
