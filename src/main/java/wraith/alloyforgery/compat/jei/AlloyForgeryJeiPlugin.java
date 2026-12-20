package wraith.alloyforgery.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import wraith.alloyforgery.AlloyForgery;
import wraith.alloyforgery.client.AlloyForgeScreen;
import wraith.alloyforgery.forges.ForgeRegistry;
import wraith.alloyforgery.menu.AlloyForgeMenu;
import wraith.alloyforgery.recipe.AlloyForgeRecipe;
import wraith.alloyforgery.registry.ModRegistries;

import java.util.List;

@JeiPlugin
public final class AlloyForgeryJeiPlugin implements IModPlugin {

    public static final RecipeType<AlloyForgeRecipe> FORGING =
            RecipeType.create(AlloyForgery.MOD_ID, "forging", AlloyForgeRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return AlloyForgery.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AlloyForgingCategory(registration.getJeiHelpers()));
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(AlloyForgeMenu.class, ModRegistries.ALLOY_FORGE_MENU.get(), FORGING,
                AlloyForgeMenu.FIRST_GRID_SLOT, AlloyForgeMenu.GRID_SLOT_COUNT,
                AlloyForgeMenu.FIRST_PLAYER_SLOT, AlloyForgeMenu.PLAYER_SLOT_COUNT);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        List<AlloyForgeRecipe> recipes = level.getRecipeManager().getAllRecipesFor(ModRegistries.FORGING.get());
        registration.addRecipes(FORGING, recipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        ForgeRegistry.getControllerBlocks().forEach(block -> registration.addRecipeCatalyst(new ItemStack(block), FORGING));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(AlloyForgeScreen.class, 147, 24, 15, 19, FORGING);
    }
}
