package wraith.alloyforgery.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;
import wraith.alloyforgery.forges.ForgeDefinition;
import wraith.alloyforgery.forges.ForgeFuelRegistry;
import wraith.alloyforgery.registry.ModRegistries;

public class ForgeControllerBlock extends BaseEntityBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final double SMOKE_SPEED = 0.1;

    private final ForgeDefinition definition;

    public ForgeControllerBlock(ForgeDefinition definition) {
        super(BlockBehaviour.Properties.copy(Blocks.BLACKSTONE));
        this.definition = definition;
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FACING, Direction.NORTH));
    }

    public ForgeDefinition definition() {
        return definition;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof ForgeControllerBlockEntity controller)) return InteractionResult.PASS;

        if (tryInsertBucketFuel(player, hand, controller)) return InteractionResult.CONSUME;
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) return InteractionResult.CONSUME;

        if (!controller.verifyMultiblock()) {
            player.displayClientMessage(Component.translatable("message.alloy_forgery.invalid_multiblock")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, controller, pos);
        }
        return InteractionResult.CONSUME;
    }

    private static boolean tryInsertBucketFuel(Player player, InteractionHand hand, ForgeControllerBlockEntity controller) {
        ItemStack held = player.getItemInHand(hand);
        return ForgeFuelRegistry.getFuel(held.getItem())
                .filter(fuel -> fuel.returnItem().isPresent() && controller.canAddFuel(fuel.fuel()))
                .map(fuel -> {
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        player.getInventory().placeItemBackInInventory(new ItemStack(fuel.returnItem().get()));
                    }
                    controller.addFuel(fuel.fuel());
                    return true;
                })
                .orElse(false);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ForgeControllerBlockEntity controller) {
                Containers.dropContents(level, pos, controller);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;

        BlockPos shaft = pos.relative(state.getValue(FACING).getOpposite());
        spawnSmoke(level, shaft, random, 2, ParticleTypes.CAMPFIRE_COSY_SMOKE, SMOKE_SPEED);
        spawnSmoke(level, shaft, random, 5, ParticleTypes.LARGE_SMOKE, SMOKE_SPEED);
        if (random.nextDouble() > 0.65) {
            spawnSmoke(level, shaft, random, 1, ParticleTypes.CAMPFIRE_COSY_SMOKE, 0.01);
        }
    }

    private static void spawnSmoke(Level level, BlockPos pos, RandomSource random, int count,
                                   SimpleParticleType type, double upwardSpeed) {
        for (int i = 0; i < count; i++) {
            level.addAlwaysVisibleParticle(type, true,
                    pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                    0, upwardSpeed, 0);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ForgeControllerBlockEntity controller ? controller.comparatorOutput() : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? null
                : createTickerHelper(type, ModRegistries.FORGE_CONTROLLER.get(), (lvl, pos, st, controller) -> controller.tick());
    }
}
