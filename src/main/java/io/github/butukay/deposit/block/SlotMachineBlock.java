package io.github.butukay.deposit.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class SlotMachineBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 1, 16, 16, 15);

    public SlotMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlotMachineBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != DepositBlocks.SLOT_MACHINE_BE.get()) return null;
        if (level instanceof ServerLevel serverLevel) {
            return (BlockEntityTicker<T>) (BlockEntityTicker<SlotMachineBlockEntity>) (l, p, s, be) ->
                    SlotMachineBlockEntity.serverTick(serverLevel, p, s, be);
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<SlotMachineBlockEntity>) SlotMachineBlockEntity::clientTick;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof SlotMachineBlockEntity be) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                boolean hitLever = isLeverSide(state.getValue(FACING), pos, hit);
                be.insertStake(serverLevel, serverPlayer, held, player.isShiftKeyDown(), hitLever);
            } else if (player.isShiftKeyDown() && !be.stake().isEmpty() && !be.isSpinning()) {
                be.takeStake(serverLevel, serverPlayer);
            } else {
                be.pullLever(serverLevel, serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof SlotMachineBlockEntity be) {
            be.dropContentsOnBreak(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    private static boolean isLeverSide(Direction facing, BlockPos pos, BlockHitResult hit) {
        Direction leverDir = facing.getCounterClockWise();
        if (hit.getDirection() == leverDir) return true;
        Vec3 rel = hit.getLocation().subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        double alongLever = rel.x * leverDir.getStepX() + rel.z * leverDir.getStepZ();
        return alongLever > 0.32;
    }
}
