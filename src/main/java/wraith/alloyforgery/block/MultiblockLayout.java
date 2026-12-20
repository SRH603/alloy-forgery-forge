package wraith.alloyforgery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import wraith.alloyforgery.forges.ForgeDefinition;

import java.util.ArrayList;
import java.util.List;

public record MultiblockLayout(List<BlockPos> positions) {

    public static final int SIZE = 16;

    public MultiblockLayout {
        positions = List.copyOf(positions);
    }

    public static MultiblockLayout forController(BlockPos controllerPos, Direction facing) {
        BlockPos center = controllerPos.relative(facing.getOpposite());
        List<BlockPos> positions = new ArrayList<>();

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(1, -1, 1), center.offset(-1, -1, -1))) {
            positions.add(pos.immutable());
        }

        positions.remove(controllerPos.below());
        positions.add(0, controllerPos.below());

        for (int layer = 0; layer < 2; layer++) {
            BlockPos layerCenter = center.above(layer);
            positions.add(layerCenter.east());
            positions.add(layerCenter.west());
            positions.add(layerCenter.north());
            positions.add(layerCenter.south());
        }

        positions.remove(controllerPos);
        return new MultiblockLayout(positions);
    }

    public boolean isComplete(Level level, ForgeDefinition definition) {
        BlockState belowController = level.getBlockState(positions.get(0));
        if (!(belowController.is(Blocks.HOPPER) || definition.isBlockValid(belowController.getBlock()))) return false;

        for (int i = 1; i < positions.size(); i++) {
            if (!definition.isBlockValid(level.getBlockState(positions.get(i)).getBlock())) return false;
        }
        return true;
    }
}
