package wraith.alloyforgery.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import wraith.alloyforgery.forges.ForgeFuelRegistry;

import java.util.List;
import java.util.stream.IntStream;

public final class ForgeSlots {

    public static final int INPUT_COUNT = 10;
    public static final int OUTPUT = 10;
    public static final int FUEL = 11;
    public static final int INVENTORY_SIZE = 12;

    private static final int[] BOTTOM_SLOTS = {OUTPUT, FUEL};
    private static final int[] FUEL_SLOTS = {FUEL};
    private static final int[] INPUT_SLOTS = IntStream.range(0, INPUT_COUNT).toArray();
    private static final int[] NO_SLOTS = {};

    private ForgeSlots() {
    }

    public static int[] slotsForFace(Direction side, Direction facing, boolean idle) {
        if (side == Direction.DOWN) return BOTTOM_SLOTS.clone();
        if (side == facing.getClockWise()) return FUEL_SLOTS.clone();
        if (side == facing.getCounterClockWise() && idle) return INPUT_SLOTS.clone();
        return NO_SLOTS;
    }

    public static boolean canPlace(int slot, ItemStack stack) {
        if (slot == OUTPUT) return false;
        if (slot == FUEL) return ForgeFuelRegistry.hasFuel(stack.getItem());
        return slot >= 0 && slot < INVENTORY_SIZE;
    }

    public static boolean itemsChanged(List<ItemStack> current, List<ItemStack> lastSeen) {
        if (current.size() != lastSeen.size()) return true;
        for (int i = 0; i < current.size(); i++) {
            if (!ItemStack.matches(current.get(i), lastSeen.get(i))) return true;
        }
        return false;
    }
}
