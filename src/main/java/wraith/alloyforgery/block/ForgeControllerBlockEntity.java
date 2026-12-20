package wraith.alloyforgery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import wraith.alloyforgery.data.ForgeRemainders;
import wraith.alloyforgery.forges.ForgeDefinition;
import wraith.alloyforgery.forges.ForgeFuelRegistry;
import wraith.alloyforgery.menu.AlloyForgeMenu;
import wraith.alloyforgery.recipe.AlloyForgeRecipe;
import wraith.alloyforgery.registry.ModRegistries;

import java.util.List;
import java.util.Optional;

public class ForgeControllerBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    private static final int FUEL_PER_MILLIBUCKET = 24;
    private static final float LIT_FUEL_THRESHOLD = 100f;
    private static final float MIN_FUEL_TO_SEARCH = 5f;
    private static final int SMELT_GAUGE_HEIGHT = 19;
    private static final int FUEL_GAUGE_HEIGHT = 48;
    private static final int LAVA_BAR_WIDTH = 50;
    private static final double PARTICLE_CHANCE = 0.75;

    private final NonNullList<ItemStack> items = NonNullList.withSize(ForgeSlots.INVENTORY_SIZE, ItemStack.EMPTY);
    private final LavaTank lavaTank = new LavaTank(this::setChanged);
    private final ForgeDefinition definition;
    private final MultiblockLayout layout;
    private final Direction facing;
    private final ForgeOutput output;
    private final ContainerData data = new ForgeData();

    private List<ItemStack> lastSeenItems = List.of();
    private boolean checkForRecipes = true;
    private Optional<AlloyForgeRecipe> recipeCache = Optional.empty();
    private int requiredTierToCraft = ForgeData.NO_TIER_REQUIRED;

    private float fuel;
    private int currentSmeltTime;
    private int smeltProgress;
    private int fuelProgress;
    private int lavaProgress;
    private int lastComparatorOutput = -1;

    private LazyOptional<IItemHandlerModifiable>[] sidedItemHandlers = SidedInvWrapper.create(this, Direction.values());
    private LazyOptional<IItemHandler> itemHandler = LazyOptional.of(() -> new InvWrapper(this));
    private LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(lavaTank::insertOnlyView);

    public ForgeControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.FORGE_CONTROLLER.get(), pos, state);
        this.definition = ((ForgeControllerBlock) state.getBlock()).definition();
        this.facing = state.getValue(ForgeControllerBlock.FACING);
        this.layout = MultiblockLayout.forController(pos.immutable(), facing);
        this.output = new ForgeOutput(this, pos.immutable(), facing);
    }

    public ForgeDefinition getForgeDefinition() {
        return definition;
    }

    public boolean canAddFuel(int amount) {
        return fuel + amount <= definition.fuelCapacity();
    }

    public void addFuel(int amount) {
        fuel += amount;
        setChanged();
    }

    public boolean verifyMultiblock() {
        return level != null && layout.isComplete(level, definition);
    }

    public int comparatorOutput() {
        return currentSmeltTime == 0 ? 0 : Math.max(1, Math.round(smeltProgress * 0.46875f));
    }

    public void tick() {
        if (level == null) return;

        updateGauges();
        updateComparator();

        if (!verifyMultiblock()) {
            currentSmeltTime = 0;
            setLit(false);
            return;
        }

        burnFuelItem();
        convertLavaToFuel();
        if (fuel > LIT_FUEL_THRESHOLD) setLit(true);
        else if (fuel < LIT_FUEL_THRESHOLD) setLit(false);

        if (isEmpty() || fuel < MIN_FUEL_TO_SEARCH || !checkForRecipes) {
            currentSmeltTime = 0;
            return;
        }

        Optional<AlloyForgeRecipe> recipe = findRecipe();
        if (recipe.isEmpty() || !canSmelt(recipe.get())) {
            checkForRecipes = false;
            currentSmeltTime = 0;
            return;
        }

        smelt(recipe.get());
    }

    private void updateGauges() {
        smeltProgress = Math.round(currentSmeltTime / (float) definition.maxSmeltTime() * SMELT_GAUGE_HEIGHT);
        fuelProgress = Math.round(fuel / definition.fuelCapacity() * FUEL_GAUGE_HEIGHT);
        lavaProgress = Math.round(lavaTank.amount() / (float) (LavaTank.CAPACITY_MB - 1) * LAVA_BAR_WIDTH);
    }

    private void updateComparator() {
        int current = comparatorOutput();
        if (current != lastComparatorOutput) {
            lastComparatorOutput = current;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void burnFuelItem() {
        ItemStack fuelStack = getItem(ForgeSlots.FUEL);
        if (fuelStack.isEmpty()) return;

        ForgeFuelRegistry.getFuel(fuelStack.getItem())
                .filter(fuelDefinition -> canAddFuel(fuelDefinition.fuel()))
                .ifPresent(fuelDefinition -> {
                    fuelStack.shrink(1);
                    setChanged();
                    output.insertOrEject(ForgeSlots.FUEL, fuelDefinition.returnItem().map(ItemStack::new).orElse(ItemStack.EMPTY));
                    addFuel(fuelDefinition.fuel());
                });
    }

    private void convertLavaToFuel() {
        float freeFuelSpace = definition.fuelCapacity() - fuel;
        int millibuckets = Math.min(lavaTank.amount(), (int) (freeFuelSpace / FUEL_PER_MILLIBUCKET));
        if (millibuckets <= 0) return;

        fuel += lavaTank.drain(millibuckets) * FUEL_PER_MILLIBUCKET;
        setChanged();
    }

    private Optional<AlloyForgeRecipe> findRecipe() {
        if (recipeCache.isEmpty() || !recipeCache.get().matches(this, level)) {
            recipeCache = level.getRecipeManager().getRecipeFor(ModRegistries.FORGING.get(), this, level);
        }
        if (recipeCache.isEmpty()) requiredTierToCraft = ForgeData.NO_TIER_REQUIRED;
        return recipeCache;
    }

    private boolean canSmelt(AlloyForgeRecipe recipe) {
        if (recipe.getMinForgeTier() > definition.forgeTier()) {
            requiredTierToCraft = recipe.getMinForgeTier();
            return false;
        }
        requiredTierToCraft = ForgeData.NO_TIER_REQUIRED;

        ItemStack outputStack = getItem(ForgeSlots.OUTPUT);
        return outputStack.isEmpty() || ForgeOutput.canStack(outputStack, recipe.getOutput(definition.forgeTier()));
    }

    private void smelt(AlloyForgeRecipe recipe) {
        if (currentSmeltTime < definition.maxSmeltTime()) {
            float fuelRequired = recipe.getFuelPerTick() * definition.speedMultiplier();
            if (fuel - fuelRequired < 0) {
                currentSmeltTime = 0;
                return;
            }

            currentSmeltTime++;
            fuel -= fuelRequired;
            setChanged();
            if (level.random.nextDouble() > PARTICLE_CHANCE) spawnForgeParticles();
            return;
        }

        finishCraft(recipe);
    }

    private void finishCraft(AlloyForgeRecipe recipe) {
        recipe.gatherRemainders(this, ForgeRemainders.current()).ifPresent(remainders -> {
            for (int slot = 0; slot < remainders.size(); slot++) output.insertOrEject(slot, remainders.get(slot));
        });

        ItemStack result = recipe.assemble(this, level.registryAccess());
        recipe.consumeIngredients(this);

        ItemStack outputStack = getItem(ForgeSlots.OUTPUT);
        if (outputStack.isEmpty()) {
            setItem(ForgeSlots.OUTPUT, result);
        } else {
            outputStack.grow(result.getCount());
            setChanged();
        }
        currentSmeltTime = 0;
    }

    private void spawnForgeParticles() {
        if (!(level instanceof ServerLevel serverLevel)) return;

        double x = worldPosition.getX() + 0.5 + facing.getStepX() * 0.515;
        double y = worldPosition.getY() + 0.25;
        double z = worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.515;
        double spreadX = facing.getStepZ() * 0.19;
        double spreadZ = facing.getStepX() * 0.19;

        serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 1, spreadX, 0.05, spreadZ, 0);
        serverLevel.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, spreadX, 0.05, spreadZ, 0);
    }

    private void setLit(boolean lit) {
        BlockState state = level.getBlockState(worldPosition);
        if (state.hasProperty(ForgeControllerBlock.LIT) && state.getValue(ForgeControllerBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(ForgeControllerBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        currentSmeltTime = tag.getInt("CurrentSmeltTime");
        fuel = tag.getInt("Fuel");
        lavaTank.load(tag.getCompound("FuelFluidInput"));
        checkForRecipes = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Fuel", Math.round(fuel));
        tag.putInt("CurrentSmeltTime", currentSmeltTime);
        tag.put("FuelFluidInput", lavaTank.save());
    }

    @Override
    public void setChanged() {
        if (ForgeSlots.itemsChanged(items, lastSeenItems)) {
            lastSeenItems = items.stream().map(ItemStack::copy).toList();
            checkForRecipes = true;
        }
        super.setChanged();
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (!isRemoved()) {
            if (capability == ForgeCapabilities.ITEM_HANDLER) {
                return side == null ? itemHandler.cast() : sidedItemHandlers[side.ordinal()].cast();
            }
            if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : sidedItemHandlers) handler.invalidate();
        itemHandler.invalidate();
        fluidHandler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        sidedItemHandlers = SidedInvWrapper.create(this, Direction.values());
        itemHandler = LazyOptional.of(() -> new InvWrapper(this));
        fluidHandler = LazyOptional.of(lavaTank::insertOnlyView);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return ForgeSlots.canPlace(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.replaceAll(stack -> ItemStack.EMPTY);
        setChanged();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ForgeSlots.slotsForFace(side, facing, currentSmeltTime == 0);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (!ForgeSlots.canPlace(slot, stack)) return false;
        ItemStack slotStack = getItem(slot);
        return slot == ForgeSlots.FUEL || slotStack.isEmpty() || ForgeOutput.canStack(slotStack, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == ForgeSlots.OUTPUT || (slot == ForgeSlots.FUEL && !ForgeFuelRegistry.hasFuel(stack.getItem()));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.alloy_forgery.forge_controller");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new AlloyForgeMenu(containerId, inventory, this, data);
    }

    private final class ForgeData implements ContainerData {

        static final int NO_TIER_REQUIRED = -1;

        @Override
        public int get(int index) {
            return switch (index) {
                case AlloyForgeMenu.DATA_SMELT_PROGRESS -> smeltProgress;
                case AlloyForgeMenu.DATA_FUEL_PROGRESS -> fuelProgress;
                case AlloyForgeMenu.DATA_LAVA_PROGRESS -> lavaProgress;
                default -> requiredTierToCraft;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return AlloyForgeMenu.DATA_COUNT;
        }
    }
}
