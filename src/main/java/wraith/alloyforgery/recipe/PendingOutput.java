package wraith.alloyforgery.recipe;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.TagKey;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record PendingOutput(TagKey<Item> defaultTag, int count, Map<OverrideRange, Override> overrides) {

    public PendingOutput {
        overrides = Collections.unmodifiableMap(new LinkedHashMap<>(overrides));
    }

    public record Override(Optional<ItemStack> stack, int count) {

        public static Override countOnly(int count) {
            return new Override(Optional.empty(), count);
        }

        public static Override ofStack(ItemStack stack) {
            return new Override(Optional.of(stack.copy()), stack.getCount());
        }

        public ItemStack resolve(ItemStack baseOutput) {
            return stack.map(ItemStack::copy).orElseGet(() -> baseOutput.copyWithCount(count));
        }
    }
}
