package wraith.alloyforgery.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import wraith.alloyforgery.AlloyForgery;
import wraith.alloyforgery.block.ForgeControllerBlockEntity;
import wraith.alloyforgery.forges.ForgeRegistry;
import wraith.alloyforgery.menu.AlloyForgeMenu;
import wraith.alloyforgery.recipe.AlloyForgeRecipe;
import wraith.alloyforgery.recipe.AlloyForgeRecipeSerializer;

public final class ModRegistries {

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, AlloyForgery.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, AlloyForgery.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AlloyForgery.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, AlloyForgery.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AlloyForgery.MOD_ID);

    public static final RegistryObject<RecipeType<AlloyForgeRecipe>> FORGING =
            RECIPE_TYPES.register("forging", () -> RecipeType.simple(AlloyForgery.id("forging")));

    public static final RegistryObject<AlloyForgeRecipeSerializer> FORGING_SERIALIZER =
            RECIPE_SERIALIZERS.register("forging", AlloyForgeRecipeSerializer::new);

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<ForgeControllerBlockEntity>> FORGE_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("forge_controller", () -> BlockEntityType.Builder.of(
                    ForgeControllerBlockEntity::new,
                    ForgeRegistry.getControllerBlocks().toArray(Block[]::new)
            ).build(null));

    public static final RegistryObject<MenuType<AlloyForgeMenu>> ALLOY_FORGE_MENU =
            MENU_TYPES.register("alloy_forge", () -> IForgeMenuType.create(AlloyForgeMenu::new));

    public static final RegistryObject<CreativeModeTab> CREATIVE_TAB =
            CREATIVE_TABS.register("alloy_forgery", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.alloy_forgery.alloy_forgery"))
                    .icon(ModRegistries::tabIcon)
                    .displayItems((parameters, output) -> ForgeRegistry.getControllerBlocks().forEach(output::accept))
                    .build());

    private ModRegistries() {
    }

    public static void register(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        BLOCK_ENTITY_TYPES.register(modBus);
        MENU_TYPES.register(modBus);
        CREATIVE_TABS.register(modBus);
    }

    private static ItemStack tabIcon() {
        return ForgeRegistry.getControllerBlocks().stream()
                .findFirst()
                .map(ItemStack::new)
                .orElseGet(() -> new ItemStack(Items.BLAST_FURNACE));
    }
}
