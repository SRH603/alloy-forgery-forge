package wraith.alloyforgery.data;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ForgeRemainders {

    private static volatile Map<Item, ItemStack> remainders = Map.of();

    private ForgeRemainders() {
    }

    public static Map<Item, ItemStack> current() {
        Map<Item, ItemStack> copy = new LinkedHashMap<>();
        remainders.forEach((item, stack) -> copy.put(item, stack.copy()));
        return copy;
    }

    static void replaceAll(Map<Item, ItemStack> loaded) {
        Map<Item, ItemStack> copy = new LinkedHashMap<>();
        loaded.forEach((item, stack) -> copy.put(item, stack.copy()));
        remainders = Map.copyOf(copy);
    }
}
