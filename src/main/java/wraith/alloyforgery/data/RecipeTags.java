package wraith.alloyforgery.data;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class RecipeTags {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile Map<ResourceLocation, List<TagLoader.EntryWithSource>> rawTags = Map.of();
    private static volatile Map<ResourceLocation, Set<ResourceLocation>> resolvedTags = Map.of();

    private RecipeTags() {
    }

    static void setRawTags(Map<ResourceLocation, List<TagLoader.EntryWithSource>> loaded) {
        rawTags = Map.copyOf(loaded);
    }

    public static void resolveAgainst(Predicate<ResourceLocation> recipeExists) {
        resolvedTags = resolve(rawTags, recipeExists);
    }

    public static boolean isIn(ResourceLocation tag, ResourceLocation recipeId) {
        return resolvedTags.getOrDefault(tag, Set.of()).contains(recipeId);
    }

    static Map<ResourceLocation, Set<ResourceLocation>> resolve(Map<ResourceLocation, List<TagLoader.EntryWithSource>> raw,
                                                                Predicate<ResourceLocation> recipeExists) {
        Map<ResourceLocation, Set<ResourceLocation>> resolved = new HashMap<>();
        raw.keySet().forEach(tagId -> resolveTag(tagId, raw, recipeExists, resolved, new HashSet<>()));
        return Map.copyOf(resolved);
    }

    private static Set<ResourceLocation> resolveTag(ResourceLocation tagId,
                                                    Map<ResourceLocation, List<TagLoader.EntryWithSource>> raw,
                                                    Predicate<ResourceLocation> recipeExists,
                                                    Map<ResourceLocation, Set<ResourceLocation>> resolved,
                                                    Set<ResourceLocation> inProgress) {
        Set<ResourceLocation> cached = resolved.get(tagId);
        if (cached != null) return cached;
        if (!inProgress.add(tagId)) {
            LOGGER.error("Recipe tag {} references itself", tagId);
            return Set.of();
        }

        TagEntry.Lookup<ResourceLocation> lookup = new TagEntry.Lookup<>() {
            @Override
            public ResourceLocation element(ResourceLocation id) {
                return recipeExists.test(id) ? id : null;
            }

            @Override
            public Collection<ResourceLocation> tag(ResourceLocation id) {
                return raw.containsKey(id) ? resolveTag(id, raw, recipeExists, resolved, inProgress) : null;
            }
        };

        Set<ResourceLocation> members = new LinkedHashSet<>();
        for (TagLoader.EntryWithSource entry : raw.get(tagId)) {
            Set<ResourceLocation> values = new LinkedHashSet<>();
            if (!entry.entry().build(lookup, values::add)) {
                LOGGER.debug("Recipe tag {} has an entry that does not exist: {}", tagId, entry.entry());
            }
            if (entry.remove()) {
                members.removeAll(values);
            } else {
                members.addAll(values);
            }
        }

        inProgress.remove(tagId);
        Set<ResourceLocation> result = Set.copyOf(members);
        resolved.put(tagId, result);
        return result;
    }
}
