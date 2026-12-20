package wraith.alloyforgery.recipe;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import wraith.alloyforgery.block.ForgeControllerBlockEntity;
import wraith.alloyforgery.registry.ModRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

public final class AlloyForgeRecipe implements Recipe<Container> {

    public static final int INPUT_SLOT_COUNT = 10;
    public static final int MAX_DISTINCT_INPUTS = 10;
    public static final int MAX_TOTAL_INPUT = INPUT_SLOT_COUNT * 64;

    private static final List<Integer> INPUT_SLOTS = IntStream.range(0, INPUT_SLOT_COUNT).boxed().toList();

    private final ResourceLocation id;
    private final Map<Ingredient, Integer> inputs;
    private final ItemStack output;
    private final int minForgeTier;
    private final int fuelPerTick;
    private final Map<OverrideRange, ItemStack> tierOverrides;
    private final Optional<ResourceLocation> secondaryId;
    private final Optional<PendingOutput> pendingOutput;

    public AlloyForgeRecipe(ResourceLocation id, Map<Ingredient, Integer> inputs, ItemStack output,
                            int minForgeTier, int fuelPerTick, Map<OverrideRange, ItemStack> tierOverrides,
                            Optional<ResourceLocation> secondaryId, Optional<PendingOutput> pendingOutput) {
        this.id = id;
        this.inputs = Collections.unmodifiableMap(new LinkedHashMap<>(inputs));
        this.output = output.copy();
        this.minForgeTier = minForgeTier;
        this.fuelPerTick = fuelPerTick;
        this.tierOverrides = copyOverrides(tierOverrides);
        this.secondaryId = secondaryId;
        this.pendingOutput = pendingOutput;
    }

    private static Map<OverrideRange, ItemStack> copyOverrides(Map<OverrideRange, ItemStack> overrides) {
        Map<OverrideRange, ItemStack> copy = new LinkedHashMap<>();
        overrides.forEach((range, stack) -> copy.put(range, stack.copy()));
        return Collections.unmodifiableMap(copy);
    }

    public AlloyForgeRecipe withSecondaryId(ResourceLocation originalId) {
        return new AlloyForgeRecipe(id, inputs, output, minForgeTier, fuelPerTick, tierOverrides,
                Optional.of(originalId), pendingOutput);
    }

    public boolean hasPendingOutput() {
        return pendingOutput.isPresent();
    }

    public Optional<AlloyForgeRecipe> resolvePendingOutput() {
        if (pendingOutput.isEmpty()) return Optional.of(this);

        PendingOutput pending = pendingOutput.get();
        return BuiltInRegistries.ITEM.getTag(pending.defaultTag())
                .flatMap(tag -> tag.stream().findFirst())
                .map(Holder::value)
                .map(item -> withResolvedOutput(new ItemStack(item, pending.count()), pending));
    }

    private AlloyForgeRecipe withResolvedOutput(ItemStack resolvedOutput, PendingOutput pending) {
        Map<OverrideRange, ItemStack> resolvedOverrides = new LinkedHashMap<>();
        pending.overrides().forEach((range, override) -> resolvedOverrides.put(range, override.resolve(resolvedOutput)));
        return new AlloyForgeRecipe(id, inputs, resolvedOutput, minForgeTier, fuelPerTick, resolvedOverrides,
                secondaryId, Optional.empty());
    }

    @Override
    public boolean matches(Container container, Level level) {
        return tryBind(container).isPresent();
    }

    public Optional<Int2IntMap> tryBind(Container container) {
        List<Integer> freeSlots = new ArrayList<>(INPUT_SLOTS);
        Int2IntMap bound = new Int2IntLinkedOpenHashMap();

        for (Map.Entry<Ingredient, Integer> input : inputs.entrySet()) {
            int remaining = input.getValue();
            Iterator<Integer> slots = freeSlots.iterator();

            while (slots.hasNext() && remaining > 0) {
                int slot = slots.next();
                ItemStack stack = container.getItem(slot);
                if (!input.getKey().test(stack)) continue;

                bound.put(slot, Math.min(stack.getCount(), remaining));
                slots.remove();
                remaining -= stack.getCount();
            }

            if (remaining > 0) return Optional.empty();
        }

        boolean hasForeignItem = freeSlots.stream()
                .map(container::getItem)
                .anyMatch(stack -> !stack.isEmpty() && inputs.keySet().stream().noneMatch(ingredient -> ingredient.test(stack)));

        return hasForeignItem ? Optional.empty() : Optional.of(bound);
    }

    public void consumeIngredients(Container container) {
        tryBind(container).ifPresent(bound -> {
            for (Int2IntMap.Entry entry : bound.int2IntEntrySet()) {
                container.removeItem(entry.getIntKey(), entry.getIntValue());
            }
        });
    }

    public Optional<NonNullList<ItemStack>> gatherRemainders(Container container, Map<Item, ItemStack> remainderTable) {
        if (remainderTable.isEmpty()) return Optional.empty();

        Optional<Int2IntMap> bound = tryBind(container);
        if (bound.isEmpty()) return Optional.empty();

        NonNullList<ItemStack> remainders = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        boolean any = false;

        for (int slot : bound.get().keySet()) {
            ItemStack remainder = remainderTable.get(container.getItem(slot).getItem());
            if (remainder == null) continue;

            remainders.set(slot, remainder.copy());
            any = true;
        }

        return any ? Optional.of(remainders) : Optional.empty();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        List<Ingredient> expanded = new ArrayList<>();
        inputs.forEach((ingredient, count) -> {
            for (int i = 0; i < count; i++) expanded.add(ingredient);
        });
        return NonNullList.of(Ingredient.EMPTY, expanded.toArray(Ingredient[]::new));
    }

    public Map<Ingredient, Integer> getIngredientsMap() {
        return inputs;
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registryAccess) {
        return container instanceof ForgeControllerBlockEntity controller
                ? getOutput(controller.getForgeDefinition().forgeTier())
                : output.copy();
    }

    public ItemStack getOutput(int forgeTier) {
        return tierOverrides.entrySet().stream()
                .filter(entry -> entry.getKey().test(forgeTier))
                .findFirst()
                .map(entry -> entry.getValue().is(Items.AIR)
                        ? output.copyWithCount(entry.getValue().getCount())
                        : entry.getValue().copy())
                .orElseGet(output::copy);
    }

    public ItemStack getBaseOutput() {
        return output.copy();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    public Optional<ResourceLocation> secondaryId() {
        return secondaryId;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistries.FORGING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistries.FORGING.get();
    }

    public int getMinForgeTier() {
        return minForgeTier;
    }

    public int getFuelPerTick() {
        return fuelPerTick;
    }

    public Map<OverrideRange, ItemStack> getTierOverrides() {
        return tierOverrides;
    }
}
