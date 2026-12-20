package wraith.alloyforgery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.Optional;

final class ForgeOutput {

    private static final int MAX_HANDLER_DEPTH = 2;
    private static final float EJECT_VOLUME = 1.0f;
    private static final float EJECT_PITCH = 0.2f;

    private final ForgeControllerBlockEntity forge;
    private final BlockPos controllerPos;
    private final Direction facing;

    ForgeOutput(ForgeControllerBlockEntity forge, BlockPos controllerPos, Direction facing) {
        this.forge = forge;
        this.controllerPos = controllerPos;
        this.facing = facing;
    }

    static boolean canStack(ItemStack target, ItemStack added) {
        return ItemStack.isSameItemSameTags(target, added) && target.getCount() + added.getCount() <= target.getMaxStackSize();
    }

    void insertOrEject(int slot, ItemStack stack) {
        if (stack.isEmpty()) return;

        ItemStack slotStack = forge.getItem(slot);
        if (slotStack.isEmpty()) {
            forge.setItem(slot, stack.copy());
            return;
        }

        if (!ItemStack.isSameItemSameTags(slotStack, stack)) {
            eject(stack.copy());
            return;
        }

        int moved = Math.min(slotStack.getMaxStackSize() - slotStack.getCount(), stack.getCount());
        if (moved > 0) {
            slotStack.grow(moved);
            forge.setChanged();
        }
        eject(stack.copyWithCount(stack.getCount() - moved));
    }

    private void eject(ItemStack stack) {
        Level level = forge.getLevel();
        if (stack.isEmpty() || level == null) return;

        ItemStack leftover = insertBelow(level, stack);
        if (leftover.isEmpty()) return;

        BlockPos front = controllerPos.relative(facing);
        level.playSound(null, front, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, EJECT_VOLUME, EJECT_PITCH);
        Containers.dropItemStack(level, front.getX(), front.getY(), front.getZ(), leftover);
    }

    private ItemStack insertBelow(Level level, ItemStack stack) {
        for (int depth = 1; depth <= MAX_HANDLER_DEPTH; depth++) {
            BlockEntity below = level.getBlockEntity(controllerPos.below(depth));
            if (below == null) continue;

            Optional<IItemHandler> handler = below.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve();
            if (handler.isPresent()) return ItemHandlerHelper.insertItemStacked(handler.get(), stack, false);
        }
        return stack;
    }
}
