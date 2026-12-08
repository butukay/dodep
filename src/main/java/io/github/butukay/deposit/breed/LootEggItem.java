package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.block.DepositBlocks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class LootEggItem extends Item {
    private final EggRarity rarity;

    public LootEggItem(EggRarity rarity, Properties properties) {
        super(properties);
        this.rarity = rarity;
    }

    public EggRarity rarity() {
        return rarity;
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(rarity.color());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return rarity == EggRarity.MYTHIC;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (level.getBlockState(clicked).is(Blocks.HAY_BLOCK)) {
            BlockPos placePos = clicked.above();
            BlockState existing = level.getBlockState(placePos);
            if (existing.isAir() || existing.canBeReplaced()) {
                if (!level.isClientSide()) {
                    BlockState eggState = DepositBlocks.INCUBATING_EGG.get().defaultBlockState()
                            .setValue(IncubatingEggBlock.RARITY, rarity);
                    level.setBlock(placePos, eggState, 3);
                    level.playSound(null, placePos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8f, 1.0f);
                    level.playSound(null, placePos, SoundEvents.TURTLE_LAY_EGG, SoundSource.BLOCKS, 0.9f, 1.15f);
                    if (player == null || !player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    if (player instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("deposit.breed.incubating_started",
                                rarity.hatchPercentText()).withStyle(rarity.color()), true);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            return InteractionResult.CONSUME;
        }

        if (player != null) {
            return openLootbox(level, player, context.getHand(), stack).getResult();
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return openLootbox(level, player, hand, player.getItemInHand(hand));
    }

    private InteractionResultHolder<ItemStack> openLootbox(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (!player.isAlive() || player.isSpectator()) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            EggLoot.open(serverLevel, serverPlayer, rarity);
            // Return the current stack in hand (not the now-empty egg stack), otherwise
            // ServerPlayerGameMode.useItem sees isEmpty() and wipes any reward placed into the freed hand slot.
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), false);
        }
        return InteractionResultHolder.sidedSuccess(stack, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("deposit.breed.egg_open_hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("deposit.breed.egg_hatch_hint", rarity.hatchPercentText())
                .withStyle(rarity.color()));
    }
}
