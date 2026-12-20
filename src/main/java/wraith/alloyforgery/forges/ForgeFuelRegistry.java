package wraith.alloyforgery.forges;

import net.minecraft.world.item.Item;

import java.util.Map;
import java.util.Optional;

public final class ForgeFuelRegistry {

    private static volatile Map<Item, FuelDefinition> fuels = Map.of();

    private ForgeFuelRegistry() {
    }

    public static Optional<FuelDefinition> getFuel(Item item) {
        return Optional.ofNullable(fuels.get(item));
    }

    public static boolean hasFuel(Item item) {
        return fuels.containsKey(item);
    }

    static void replaceAll(Map<Item, FuelDefinition> loaded) {
        fuels = Map.copyOf(loaded);
    }

    public record FuelDefinition(int fuel, Optional<Item> returnItem) {

        public FuelDefinition {
            if (fuel <= 0) throw new IllegalArgumentException("Fuel value must be positive: " + fuel);
        }
    }
}
