package wraith.alloyforgery.recipe;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;
import wraith.alloyforgery.AlloyForgery;
import wraith.alloyforgery.data.RecipeTags;
import wraith.alloyforgery.forges.ForgeDefinition;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class BlastFurnaceRecipeAdapter {

    public static final ResourceLocation BLACKLISTED_BLASTING_RECIPES = AlloyForgery.id("blacklisted_blasting_recipes");

    public static final ResourceLocation BLACKLISTED_INCREASED_OUTPUT = AlloyForgery.id("blacklisted_increased_blasting_outputs");

    private static final int BONUS_OUTPUT_TIER = 3;
    private static final float FUEL_PER_TICK_SCALE = 10f;

    private BlastFurnaceRecipeAdapter() {
    }

    public static List<AlloyForgeRecipe> adapt(Collection<Recipe<?>> recipes, RegistryAccess registryAccess) {
        List<AlloyForgeRecipe> forgeRecipes = recipes.stream()
                .filter(AlloyForgeRecipe.class::isInstance)
                .map(AlloyForgeRecipe.class::cast)
                .toList();

        List<AlloyForgeRecipe> adapted = new ArrayList<>();
        for (Recipe<?> recipe : recipes) {
            if (!(recipe instanceof BlastingRecipe blasting)) continue;
            if (RecipeTags.isIn(BLACKLISTED_BLASTING_RECIPES, blasting.getId())) continue;
            if (!isUniqueInput(forgeRecipes, blasting)) continue;

            adapted.add(convert(blasting, registryAccess));
        }
        return adapted;
    }

    private static AlloyForgeRecipe convert(BlastingRecipe blasting, RegistryAccess registryAccess) {
        ItemStack output = blasting.getResultItem(registryAccess);

        Map<OverrideRange, ItemStack> overrides = Map.of();
        if (!RecipeTags.isIn(BLACKLISTED_INCREASED_OUTPUT, blasting.getId()) && !isDustRecipe(blasting)) {
            overrides = Map.of(OverrideRange.atLeast(BONUS_OUTPUT_TIER), output.copyWithCount(output.getCount() + 1));
        }

        int fuelPerTick = Math.round(blasting.getCookingTime() / (float) ForgeDefinition.BASE_MAX_SMELT_TIME * FUEL_PER_TICK_SCALE);
        return new AlloyForgeRecipe(adaptedId(blasting.getId()), Map.of(blasting.getIngredients().get(0), 1), output,
                1, fuelPerTick, overrides, Optional.of(blasting.getId()), Optional.empty());
    }

    static ResourceLocation adaptedId(ResourceLocation original) {
        String path = original.getPath().replace("blasting", "forging");
        return "minecraft".equals(original.getNamespace())
                ? AlloyForgery.id(path)
                : AlloyForgery.id(original.getNamespace() + "/" + path);
    }

    private static boolean isUniqueInput(List<AlloyForgeRecipe> forgeRecipes, BlastingRecipe blasting) {
        ItemStack[] inputs = blasting.getIngredients().get(0).getItems();

        return forgeRecipes.stream()
                .filter(recipe -> recipe.getIngredientsMap().size() == 1)
                .map(recipe -> recipe.getIngredientsMap().keySet().iterator().next())
                .noneMatch(ingredient -> anyMatches(ingredient, inputs));
    }

    private static boolean anyMatches(Ingredient ingredient, ItemStack[] stacks) {
        for (ItemStack stack : stacks) {
            if (ingredient.test(stack)) return true;
        }
        return false;
    }

    private static boolean isDustRecipe(BlastingRecipe blasting) {
        if (blasting.getId().getPath().contains("dust")) return true;

        for (ItemStack stack : blasting.getIngredients().get(0).getItems()) {
            if (stack.is(Dusts.TAG)) return true;

            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (itemId != null && itemId.getPath().contains("dust")) return true;
        }
        return false;
    }

    private static final class Dusts {
        static final TagKey<Item> TAG = ItemTags.create(new ResourceLocation("forge", "dusts"));
    }
}
