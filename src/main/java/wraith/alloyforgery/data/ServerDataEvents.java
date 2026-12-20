package wraith.alloyforgery.data;

import com.mojang.logging.LogUtils;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import org.slf4j.Logger;
import wraith.alloyforgery.forges.FuelDataLoader;
import wraith.alloyforgery.recipe.RecipeInjector;

import java.util.concurrent.atomic.AtomicReference;

public final class ServerDataEvents {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicReference<RecipeManager> LOADING_RECIPES = new AtomicReference<>();

    private ServerDataEvents() {
    }

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new FuelDataLoader());
        event.addListener(new GlobalRemaindersLoader());
        event.addListener(new RecipeTagLoader());
        LOADING_RECIPES.set(event.getServerResources().getRecipeManager());
    }

    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;

        RecipeManager manager = LOADING_RECIPES.getAndSet(null);
        if (manager == null) {
            LOGGER.warn("Server tags were updated without a matching data load; alloy forge recipes were not finished");
            return;
        }

        RecipeInjector.finishRecipes(manager, event.getRegistryAccess());
    }
}
