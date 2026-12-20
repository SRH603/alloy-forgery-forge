package wraith.alloyforgery.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import wraith.alloyforgery.AlloyForgery;
import wraith.alloyforgery.menu.AlloyForgeMenu;

public class AlloyForgeScreen extends AbstractContainerScreen<AlloyForgeMenu> {

    public static final ResourceLocation TEXTURE = AlloyForgery.id("textures/gui/forge_controller.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 189;
    private static final int TEXT_COLOR = 0x3f3f3f;

    private static final int FUEL_X = 5, FUEL_Y = 22, FUEL_U = 176, FUEL_V = 20, FUEL_W = 22, FUEL_H = 48;
    private static final int PROGRESS_X = 147, PROGRESS_Y = 24, PROGRESS_U = 176, PROGRESS_V = 0, PROGRESS_W = 15;
    private static final int CROSS_X = 147, CROSS_Y = 25, CROSS_U = 241, CROSS_V = 1, CROSS_SIZE = 14;
    private static final int LAVA_X = 63, LAVA_Y = 4, LAVA_H = 10, LAVA_TILE = 16, LAVA_TILES = 4;
    private static final ResourceLocation LAVA_SPRITE = new ResourceLocation("block/lava_still");

    public AlloyForgeScreen(AlloyForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        this.inventoryLabelY = HEIGHT - 93;
        this.titleLabelY = Math.round((HEIGHT - 9) * 0.12f);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderInvalidTierTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int fuel = Math.min(menu.getFuelProgress(), FUEL_H);
        graphics.blit(TEXTURE, leftPos + FUEL_X, topPos + FUEL_Y + FUEL_H - fuel, FUEL_U, FUEL_V + FUEL_H - fuel, FUEL_W, fuel);

        graphics.blit(TEXTURE, leftPos + PROGRESS_X, topPos + PROGRESS_Y, PROGRESS_U, PROGRESS_V, PROGRESS_W, menu.getSmeltProgress());

        if (menu.getRequiredTier() > -1) {
            graphics.blit(TEXTURE, leftPos + CROSS_X, topPos + CROSS_Y, CROSS_U, CROSS_V, CROSS_SIZE, CROSS_SIZE);
        }

        renderLava(graphics, menu.getLavaProgress());
    }

    private void renderLava(GuiGraphics graphics, int width) {
        if (width <= 0 || minecraft == null) return;

        TextureAtlasSprite sprite = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(LAVA_SPRITE);
        int x = leftPos + LAVA_X;
        int y = topPos + LAVA_Y;

        graphics.enableScissor(x, y, x + width, y + LAVA_H);
        for (int tile = 0; tile < LAVA_TILES; tile++) {
            graphics.blit(x + tile * LAVA_TILE, y, 0, LAVA_TILE, LAVA_TILE, sprite);
        }
        graphics.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, false);
    }

    private void renderInvalidTierTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int requiredTier = menu.getRequiredTier();
        if (requiredTier <= -1 || !isHovering(CROSS_X, CROSS_Y, CROSS_SIZE, CROSS_SIZE, mouseX, mouseY)) return;

        graphics.renderTooltip(font, Component.translatable("tooltip.alloy_forgery.invalid_tier", requiredTier), mouseX, mouseY);
    }
}
