package wraith.alloyforgery.compat.jei;

import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.inputs.RecipeSlotUnderMouse;
import mezz.jei.api.gui.widgets.ISlottedRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import wraith.alloyforgery.recipe.AlloyForgeRecipe;
import wraith.alloyforgery.recipe.OverrideRange;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class TierOverrideCycler implements ISlottedRecipeWidget {

    private static final ScreenPosition ORIGIN = new ScreenPosition(0, 0);
    private static final float CLICK_VOLUME = 1.0F;

    private final IRecipeSlotDrawable outputSlot;
    private final List<ItemStack> outputs;
    private final List<Object> tierLabels;
    private final int textX;
    private final int textY;
    private final int textColor;
    private int state;

    TierOverrideCycler(AlloyForgeRecipe recipe, IRecipeSlotDrawable outputSlot, int initialState,
                       int textX, int textY, int textColor) {
        this.outputSlot = outputSlot;
        this.outputs = outputs(recipe);
        this.tierLabels = tierLabels(recipe);
        this.textX = textX;
        this.textY = textY;
        this.textColor = textColor;
        this.state = Math.floorMod(initialState, outputs.size());
        showCurrentState();
    }

    static List<ItemStack> outputs(AlloyForgeRecipe recipe) {
        List<ItemStack> result = new ArrayList<>();
        result.add(recipe.getBaseOutput());
        for (ItemStack override : recipe.getTierOverrides().values()) {
            result.add(resolveOverride(recipe, override));
        }
        return List.copyOf(result);
    }

    static ItemStack resolveOverride(AlloyForgeRecipe recipe, ItemStack override) {
        return override.is(Items.AIR) ? recipe.getBaseOutput().copyWithCount(override.getCount()) : override.copy();
    }

    private static List<Object> tierLabels(AlloyForgeRecipe recipe) {
        List<Object> labels = new ArrayList<>();
        labels.add(recipe.getMinForgeTier());
        for (Map.Entry<OverrideRange, ItemStack> override : recipe.getTierOverrides().entrySet()) {
            labels.add(override.getKey().label());
        }
        return List.copyOf(labels);
    }

    void cycle() {
        state = (state + 1) % outputs.size();
        showCurrentState();
    }

    private void showCurrentState() {
        outputSlot.clearDisplayOverrides();
        if (state > 0) {
            outputSlot.createDisplayOverrides().addItemStack(outputs.get(state));
        }
    }

    Component tierText() {
        return Component.translatable("container.alloy_forgery.rei.min_tier", tierLabels.get(state));
    }

    @Override
    public ScreenPosition getPosition() {
        return ORIGIN;
    }

    @Override
    public void drawWidget(GuiGraphics graphics, double mouseX, double mouseY) {
        outputSlot.draw(graphics);
        graphics.drawString(Minecraft.getInstance().font, tierText(), textX, textY, textColor, false);
    }

    @Override
    public Optional<RecipeSlotUnderMouse> getSlotUnderMouse(double mouseX, double mouseY) {
        return outputSlot.isMouseOver(mouseX, mouseY)
                ? Optional.of(new RecipeSlotUnderMouse(outputSlot, ORIGIN))
                : Optional.empty();
    }

    IJeiGuiEventListener button(ScreenRectangle area) {
        return new IJeiGuiEventListener() {
            @Override
            public ScreenRectangle getArea() {
                return area;
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                cycle();
                Minecraft.getInstance().getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, CLICK_VOLUME));
                return true;
            }
        };
    }
}
