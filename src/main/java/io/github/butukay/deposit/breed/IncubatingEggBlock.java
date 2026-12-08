package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.block.DepositBlocks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class IncubatingEggBlock extends Block implements EntityBlock {
    public static final EnumProperty<EggRarity> RARITY = EnumProperty.create("rarity", EggRarity.class);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 9.5, 13);

    public IncubatingEggBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RARITY, EggRarity.RARE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RARITY);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Blocks.HAY_BLOCK);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (dir == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(state.getValue(RARITY).item()));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return new ItemStack(state.getValue(RARITY).item());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IncubatingEggBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != DepositBlocks.INCUBATING_EGG_BE.get() || !(level instanceof ServerLevel serverLevel)) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<IncubatingEggBlockEntity>) (l, p, s, be) ->
                IncubatingEggBlockEntity.serverTick(serverLevel, p, s, be);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.isClientSide() && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof IncubatingEggBlockEntity be) {
            EggRarity rarity = state.getValue(RARITY);
            sp.displayClientMessage(progressLine(rarity, be.percent()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static Component hatchOddsLine(EggRarity rarity, String keyBase) {
        ChickenTier base = rarity.baseTier();
        ChickenTier up = rarity.upgradeTier();
        Component baseName = Component.translatable(base.entityTranslationKey()).withStyle(base.color());
        if (up == null) {
            return Component.translatable(keyBase + "_single", baseName).withStyle(rarity.color());
        }
        Component upName = Component.translatable(up.entityTranslationKey()).withStyle(up.color());
        return Component.translatable(keyBase,
                rarity.baseChancePercent() + "%", baseName,
                rarity.upgradeChancePercent() + "%", upName).withStyle(rarity.color());
    }

    public static Component progressLine(EggRarity rarity, int percent) {
        ChickenTier up = rarity.upgradeTier();
        if (up == null) {
            Component baseName = Component.translatable(rarity.baseTier().entityTranslationKey()).withStyle(rarity.baseTier().color());
            return Component.translatable("deposit.breed.incubating_progress_single", percent, baseName).withStyle(rarity.color());
        }
        Component upName = Component.translatable(up.entityTranslationKey()).withStyle(up.color());
        return Component.translatable("deposit.breed.incubating_progress",
                percent, rarity.upgradeChancePercent() + "%", upName).withStyle(rarity.color());
    }
}
