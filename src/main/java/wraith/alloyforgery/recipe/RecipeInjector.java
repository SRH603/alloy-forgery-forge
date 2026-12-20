package wraith.alloyforgery.recipe;

import com.mojang.logging.LogUtils;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import org.slf4j.Logger;
import wraith.alloyforgery.data.RecipeTags;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RecipeInjector {

    private static final Logger LOGGER = LogUtils.getLogger();

    private RecipeInjector() {
    }

    public static void finishRecipes(RecipeManager manager, RegistryAccess registryAccess) {
        Map<ResourceLocation, Recipe<?>> recipes = new LinkedHashMap<>();
        int dropped = 0;

        for (Recipe<?> recipe : List.copyOf(manager.getRecipes())) {
            Optional<? extends Recipe<?>> finished = recipe instanceof AlloyForgeRecipe forgeRecipe
                    ? forgeRecipe.resolvePendingOutput()
                    : Optional.of(recipe);

            if (finished.isPresent()) {
                recipes.put(recipe.getId(), finished.get());
            } else {
                dropped++;
                LOGGER.error("Dropping alloy forge recipe {}: its default output tag has no items", recipe.getId());
            }
        }

        RecipeTags.resolveAgainst(recipes::containsKey);

        int added = 0;
        for (AlloyForgeRecipe adapted : BlastFurnaceRecipeAdapter.adapt(List.copyOf(recipes.values()), registryAccess)) {
            if (recipes.putIfAbsent(adapted.getId(), adapted) == null) {
                added++;
            } else {
                LOGGER.debug("Not adapting {}: recipe {} already exists", adapted.secondaryId().orElse(null), adapted.getId());
            }
        }

        manager.replaceRecipes(recipes.values());
        LOGGER.info("Alloy forge recipes finished: {} adapted from blast furnace recipes, {} dropped", added, dropped);
    }
}
