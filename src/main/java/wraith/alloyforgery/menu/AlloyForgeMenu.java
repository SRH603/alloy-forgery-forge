package wraith.alloyforgery.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import wraith.alloyforgery.block.ForgeSlots;
import wraith.alloyforgery.forges.ForgeFuelRegistry;
import wraith.alloyforgery.registry.ModRegistries;

public class AlloyForgeMenu extends AbstractContainerMenu {

    public static final int DATA_SMELT_PROGRESS = 0;
    public static final int DATA_FUEL_PROGRESS = 1;
    public static final int DATA_LAVA_PROGRESS = 2;
    public static final int DATA_REQUIRED_TIER = 3;
    public static final int DATA_COUNT = 4;

    private static final int GRID_COLUMNS = 5;
    private static final int GRID_ROWS = 2;
    private static final int SLOT_SIZE = 18;
    private static final int GRID_X = 44;
    private static final int GRID_Y = 43;
    private static final int PLAYER_INVENTORY_X = 8;
    private static final int PLAYER_INVENTORY_Y = 107;
    private static final int HOTBAR_Y = 165;

    public static final int FUEL_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int FIRST_GRID_SLOT = 2;
    public static final int GRID_SLOT_COUNT = GRID_COLUMNS * GRID_ROWS;
    public static final int FIRST_PLAYER_SLOT = FIRST_GRID_SLOT + GRID_SLOT_COUNT;
    public static final int PLAYER_SLOT_COUNT = 36;

    private final Container forge;
    private final ContainerData data;

    public AlloyForgeMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, new SimpleContainer(ForgeSlots.INVENTORY_SIZE), new SimpleContainerData(DATA_COUNT));
    }

    public AlloyForgeMenu(int containerId, Inventory playerInventory, Container forge, ContainerData data) {
        super(ModRegistries.ALLOY_FORGE_MENU.get(), containerId);
        checkContainerSize(forge, ForgeSlots.INVENTORY_SIZE);
        checkContainerDataCount(data, DATA_COUNT);

        this.forge = forge;
        this.data = data;
        addDataSlots(data);

        addSlot(new Slot(forge, ForgeSlots.FUEL, 8, 74) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeFuelRegistry.hasFuel(stack.getItem());
            }
        });
        addSlot(new Slot(forge, ForgeSlots.OUTPUT, 145, 50) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int column = 0; column < GRID_COLUMNS; column++) {
                addSlot(new Slot(forge, row * GRID_COLUMNS + column, GRID_X + column * SLOT_SIZE, GRID_Y + row * SLOT_SIZE));
            }
        }

        addPlayerInventory(playerInventory);
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9,
                        PLAYER_INVENTORY_X + column * SLOT_SIZE, PLAYER_INVENTORY_Y + row * SLOT_SIZE));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, PLAYER_INVENTORY_X + column * SLOT_SIZE, HOTBAR_Y));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int forgeSlotCount = ForgeSlots.INVENTORY_SIZE;

        boolean moved = index < forgeSlotCount
                ? moveItemStackTo(stack, forgeSlotCount, slots.size(), true)
                : moveItemStackTo(stack, 0, forgeSlotCount, false);
        if (!moved) return ItemStack.EMPTY;

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return forge.stillValid(player);
    }

    public int getSmeltProgress() {
        return data.get(DATA_SMELT_PROGRESS);
    }

    public int getFuelProgress() {
        return data.get(DATA_FUEL_PROGRESS);
    }

    public int getLavaProgress() {
        return data.get(DATA_LAVA_PROGRESS);
    }

    public int getRequiredTier() {
        return data.get(DATA_REQUIRED_TIER);
    }
}
