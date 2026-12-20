package wraith.alloyforgery.block;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public final class LavaTank {

    public static final int CAPACITY_MB = FluidType.BUCKET_VOLUME + 1;

    private final FluidTank tank;
    private final IFluidHandler insertOnlyView;

    public LavaTank(Runnable onChanged) {
        this.tank = new FluidTank(CAPACITY_MB, stack -> stack.getFluid().isSame(Fluids.LAVA)) {
            @Override
            protected void onContentsChanged() {
                onChanged.run();
            }
        };
        this.insertOnlyView = new InsertOnlyView(tank);
    }

    public int amount() {
        return tank.getFluidAmount();
    }

    public int drain(int millibuckets) {
        return tank.drain(millibuckets, IFluidHandler.FluidAction.EXECUTE).getAmount();
    }

    public IFluidHandler insertOnlyView() {
        return insertOnlyView;
    }

    public CompoundTag save() {
        return tank.writeToNBT(new CompoundTag());
    }

    public void load(CompoundTag tag) {
        tank.readFromNBT(tag);
    }

    private record InsertOnlyView(FluidTank tank) implements IFluidHandler {

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluidInTank(index);
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.getTankCapacity(index);
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return tank.isFluidValid(index, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
