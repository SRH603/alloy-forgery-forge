package wraith.alloyforgery.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.helpers.IStackHelper;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import wraith.alloyforgery.client.AlloyForgeScreen;
import wraith.alloyforgery.forges.ForgeRegistry;
import wraith.alloyforgery.recipe.AlloyForgeRecipe;
import wraith.alloyforgery.recipe.OverrideRange;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class AlloyForgingCategory implements IRecipeCategory<AlloyForgeRecipe> {

    static final int TEXT_COLOR = 0x3f3f3f;

    private static final int WIDTH = 150;
    private static final int HEIGHT = 88;
    private static final int INPUT_COLUMNS = 5;
    private static final int SLOT_SIZE = 18;
    private static final int TEXT_X = 12;
    private static final int MIN_TIER_Y = 8;
    private static final int FUEL_Y = 24;
    private static final int BUTTON_SIZE = 12;
    private static final int BUTTON_X = WIDTH - BUTTON_SIZE - 2;
    private static final int BUTTON_Y = MIN_TIER_Y - 2;
    private static final String OUTPUT_SLOT = "output";

    private final IDrawable panel;
    private final IDrawable arrow;
    private final IDrawable inputSlotBackground;
    private final IDrawable buttonIdle;
    private final IDrawable buttonHovered;
    private final IDrawable icon;
    private final IStackHelper stackHelper;

    public AlloyForgingCategory(IJeiHelpers jeiHelpers) {
        IGuiHelper guiHelper = jeiHelpers.getGuiHelper();
        this.panel = guiHelper.createDrawable(AlloyForgeScreen.TEXTURE, 42, 21, 124, 58);
        this.arrow = guiHelper.createDrawable(AlloyForgeScreen.TEXTURE, 176, 0, 15, 19);
        this.inputSlotBackground = guiHelper.createDrawable(AlloyForgeScreen.TEXTURE, 208, 0, 18, 18);
        this.buttonIdle = guiHelper.createDrawable(AlloyForgeScreen.TEXTURE, 176, 68, BUTTON_SIZE, BUTTON_SIZE);
        this.buttonHovered = guiHelper.createDrawable(AlloyForgeScreen.TEXTURE, 176, 80, BUTTON_SIZE, BUTTON_SIZE);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack());
        this.stackHelper = jeiHelpers.getStackHelper();
    }

    private static ItemStack iconStack() {
        return ForgeRegistry.getControllerBlocks().stream()
                .findFirst()
                .map(ItemStack::new)
                .orElseGet(() -> new ItemStack(Items.BLAST_FURNACE));
    }

    @Override
    public RecipeType<AlloyForgeRecipe> getRecipeType() {
        return AlloyForgeryJeiPlugin.FORGING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("container.alloy_forgery.rei.title");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AlloyForgeRecipe recipe, IFocusGroup focuses) {
        int index = 0;
        for (Map.Entry<Ingredient, Integer> input : recipe.getIngredientsMap().entrySet()) {
            int x = 12 + index % INPUT_COLUMNS * SLOT_SIZE;
            int y = 40 + index / INPUT_COLUMNS * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .setBackground(inputSlotBackground, -1, -1)
                    .addItemStacks(withCount(input.getKey(), input.getValue()));
            index++;
        }

        IRecipeSlotBuilder output = builder.addSlot(RecipeIngredientRole.OUTPUT, 113, 47)
                .setSlotName(OUTPUT_SLOT)
                .addItemStack(recipe.getBaseOutput());

        Map<OverrideRange, ItemStack> overrides = recipe.getTierOverrides();
        if (!overrides.isEmpty()) {
            output.addRichTooltipCallback((slotView, tooltip) -> tooltip.addAll(overrideLines(recipe)));
            builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                    .addItemStacks(overrides.values().stream().map(stack -> TierOverrideCycler.resolveOverride(recipe, stack)).toList());
        }
    }

    private static List<ItemStack> withCount(Ingredient ingredient, int count) {
        return Arrays.stream(ingredient.getItems()).map(stack -> stack.copyWithCount(count)).toList();
    }

    private static List<Component> overrideLines(AlloyForgeRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jei.alloy_forgery.tier_overrides").withStyle(ChatFormatting.GOLD));
        recipe.getTierOverrides().forEach((range, stack) -> {
            ItemStack resolved = TierOverrideCycler.resolveOverride(recipe, stack);
            lines.add(Component.translatable("jei.alloy_forgery.tier_override_entry",
                    range.label(), resolved.getCount(), resolved.getHoverName()).withStyle(ChatFormatting.GRAY));
        });
        return lines;
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, AlloyForgeRecipe recipe, IFocusGroup focuses) {
        if (recipe.getTierOverrides().isEmpty()) return;

        builder.getRecipeSlots().findSlotByName(OUTPUT_SLOT).ifPresent(outputSlot -> {
            TierOverrideCycler cycler = new TierOverrideCycler(recipe, outputSlot, focusedState(recipe, focuses),
                    TEXT_X, MIN_TIER_Y, TEXT_COLOR);
            builder.addSlottedWidget(cycler, List.of(outputSlot));
            builder.addGuiEventListener(cycler.button(new ScreenRectangle(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE)));
        });
    }

    private int focusedState(AlloyForgeRecipe recipe, IFocusGroup focuses) {
        List<String> outputIds = TierOverrideCycler.outputs(recipe).stream()
                .map(stack -> stackHelper.getUniqueIdentifierForStack(stack, UidContext.Recipe))
                .toList();
        return focuses.getItemStackFocuses(RecipeIngredientRole.OUTPUT)
                .map(focus -> stackHelper.getUniqueIdentifierForStack(focus.getTypedValue().getIngredient(), UidContext.Recipe))
                .mapToInt(outputIds::indexOf)
                .filter(state -> state >= 0)
                .min()
                .orElse(0);
    }

    @Override
    public void draw(AlloyForgeRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        panel.draw(graphics, 10, 18);
        arrow.draw(graphics, 115, 21);

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("container.alloy_forgery.rei.fuel_per_tick", recipe.getFuelPerTick()),
                TEXT_X, FUEL_Y, TEXT_COLOR, false);

        if (recipe.getTierOverrides().isEmpty()) {
            graphics.drawString(font, Component.translatable("container.alloy_forgery.rei.min_tier", recipe.getMinForgeTier()),
                    TEXT_X, MIN_TIER_Y, TEXT_COLOR, false);
        } else {
            IDrawable button = isOverButton(mouseX, mouseY) ? buttonHovered : buttonIdle;
            button.draw(graphics, BUTTON_X, BUTTON_Y);
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, AlloyForgeRecipe recipe, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
        if (!recipe.getTierOverrides().isEmpty() && isOverButton(mouseX, mouseY)) {
            tooltip.add(Component.translatable("container.alloy_forgery.rei.button"));
        }
    }

    private static boolean isOverButton(double mouseX, double mouseY) {
        return mouseX >= BUTTON_X && mouseX < BUTTON_X + BUTTON_SIZE && mouseY >= BUTTON_Y && mouseY < BUTTON_Y + BUTTON_SIZE;
    }
}
