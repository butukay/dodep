package io.github.butukay.deposit.block;

import io.github.butukay.deposit.price.ServerPrices;
import io.github.butukay.deposit.slot.SlotRules;
import java.security.SecureRandom;
import java.util.UUID;
import java.util.function.IntUnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class SlotMachineBlockEntity extends BlockEntity {
    private static final SecureRandom RANDOM = new SecureRandom();
    public static final int REEL0_STOP = 32;
    public static final int REEL1_STOP = 46;
    public static final int REEL2_STOP = 58;
    public static final int LEVER_ANIM_TICKS = 12;
    private static final int WIN_FLASH_DURATION = 60;
    private static final int DEFAULT_REELS = SlotRules.pack(SlotRules.SEVEN, SlotRules.SEVEN, SlotRules.SEVEN);

    private ItemStack stake = ItemStack.EMPTY;
    private boolean spinning;
    private int spinTick;
    private int revealed = 3;
    private int displayedReels = DEFAULT_REELS;
    private int pendingResult = -1;
    private int lastWinMultiplier;
    private int winFlashTicks;
    private int leverTicks;
    private @Nullable UUID spinnerId;
    private @Nullable IntUnaryOperator scriptedRandom;

    public SlotMachineBlockEntity(BlockPos pos, BlockState state) {
        super(DepositBlocks.SLOT_MACHINE_BE.get(), pos, state);
    }

    public void setScriptedRandom(@Nullable IntUnaryOperator random) {
        this.scriptedRandom = random;
    }

    public ItemStack stake() {
        return stake;
    }

    public boolean isSpinning() {
        return spinning;
    }

    public int spinTick() {
        return spinTick;
    }

    public int revealed() {
        return revealed;
    }

    public int displayedReels() {
        return displayedReels;
    }

    public int lastWinMultiplier() {
        return lastWinMultiplier;
    }

    public int winFlashTicks() {
        return winFlashTicks;
    }

    public int leverTicks() {
        return leverTicks;
    }

    public boolean insertStake(ServerLevel level, ServerPlayer player, ItemStack held, boolean wholeStack, boolean autoSpin) {
        if (spinning) {
            player.displayClientMessage(Component.translatable("deposit.slot.busy").withStyle(ChatFormatting.GOLD), true);
            return false;
        }
        if (held.isEmpty() || !SlotRules.validStake(held) || !ServerPrices.current(level.getServer()).eligible(held.getItem())) {
            player.displayClientMessage(Component.translatable("deposit.error.invalid_stake").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!stake.isEmpty() && !ItemStack.isSameItemSameTags(stake, held)) {
            if (autoSpin) return pullLever(level, player);
            player.displayClientMessage(Component.translatable("deposit.slot.wrong_item", stake.getHoverName()).withStyle(ChatFormatting.RED), true);
            return false;
        }
        int room = held.getMaxStackSize() - stake.getCount();
        if (room <= 0) {
            if (autoSpin) return pullLever(level, player);
            player.displayClientMessage(Component.translatable("deposit.slot.full", stake.getCount(), stake.getHoverName()).withStyle(ChatFormatting.GOLD), true);
            return false;
        }
        int toTake = Math.min(room, wholeStack ? held.getCount() : 1);
        if (stake.isEmpty()) {
            stake = held.copyWithCount(toTake);
        } else {
            stake.grow(toTake);
        }
        held.shrink(toTake);
        winFlashTicks = 0;
        lastWinMultiplier = 0;
        sync();
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7f, 1.1f);
        if (autoSpin) {
            return pullLever(level, player);
        }
        player.displayClientMessage(Component.translatable("deposit.slot.loaded", stake.getCount(), stake.getHoverName())
                .withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    public boolean pullLever(ServerLevel level, ServerPlayer player) {
        if (spinning) {
            player.displayClientMessage(Component.translatable("deposit.slot.busy").withStyle(ChatFormatting.GOLD), true);
            return false;
        }
        if (stake.isEmpty()) {
            showHint(player);
            return false;
        }
        IntUnaryOperator rng = scriptedRandom != null ? scriptedRandom : RANDOM::nextInt;
        pendingResult = SlotRules.roll(rng);
        spinning = true;
        spinTick = 0;
        revealed = 0;
        leverTicks = LEVER_ANIM_TICKS;
        winFlashTicks = 0;
        lastWinMultiplier = 0;
        spinnerId = player.getUUID();
        sync();
        level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.85f, 0.85f);
        player.displayClientMessage(Component.translatable("deposit.slot.spinning").withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    public boolean takeStake(ServerLevel level, ServerPlayer player) {
        if (spinning || stake.isEmpty()) return false;
        ItemStack returned = stake.copy();
        stake = ItemStack.EMPTY;
        sync();
        if (!player.getInventory().add(returned)) {
            ejectStack(level, returned);
        }
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7f, 1.0f);
        player.displayClientMessage(Component.translatable("deposit.slot.returned").withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    public void showHint(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("deposit.slot.block_hint").withStyle(ChatFormatting.GRAY), true);
    }

    public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, SlotMachineBlockEntity be) {
        if (be.leverTicks > 0) be.leverTicks--;
        if (be.winFlashTicks > 0) {
            be.winFlashTicks--;
            if (be.winFlashTicks == 0) be.sync();
        }
        if (!be.spinning) return;

        be.spinTick++;
        if (be.spinTick < REEL2_STOP && be.spinTick % 3 == 0) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.35f, 1.55f);
        }

        if (be.spinTick == REEL0_STOP) {
            be.revealed = 1;
            be.displayedReels = SlotRules.pack(
                    SlotRules.reel(be.pendingResult, 0),
                    SlotRules.reel(be.displayedReels, 1),
                    SlotRules.reel(be.displayedReels, 2));
            be.sync();
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.65f, 0.95f);
        } else if (be.spinTick == REEL1_STOP) {
            be.revealed = 2;
            be.displayedReels = SlotRules.pack(
                    SlotRules.reel(be.pendingResult, 0),
                    SlotRules.reel(be.pendingResult, 1),
                    SlotRules.reel(be.displayedReels, 2));
            be.sync();
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.65f, 1.15f);
        } else if (be.spinTick >= REEL2_STOP) {
            be.finishSpin(level, true);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, SlotMachineBlockEntity be) {
        if (be.leverTicks > 0) be.leverTicks--;
        if (be.winFlashTicks > 0) be.winFlashTicks--;
        if (be.spinning) be.spinTick++;
    }

    private void finishSpin(ServerLevel level, boolean effects) {
        int packed = pendingResult >= 0 ? pendingResult : DEFAULT_REELS;
        Item wagerItem = stake.isEmpty() ? null : stake.getItem();
        int wagerCount = stake.getCount();
        Component itemName = stake.getHoverName();

        displayedReels = packed;
        revealed = 3;
        spinning = false;
        spinTick = 0;
        pendingResult = -1;
        stake = ItemStack.EMPTY;

        int mult = wagerItem == null ? 0 : SlotRules.multiplier(packed);
        int payout = wagerItem == null ? 0 : SlotRules.payout(wagerCount, packed);
        lastWinMultiplier = mult;
        winFlashTicks = payout > 0 ? WIN_FLASH_DURATION : 0;

        ServerPlayer spinner = spinnerId != null ? level.getServer().getPlayerList().getPlayer(spinnerId) : null;
        spinnerId = null;

        if (payout > 0 && wagerItem != null) {
            ejectPayout(level, wagerItem, payout);
            if (effects) {
                level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, mult >= 10 ? 1.4f : 1.25f);
                level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7f, mult >= 10 ? 1.55f : 1.35f);
                spawnFrontParticles(level, mult >= 10 ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.HAPPY_VILLAGER, mult >= 10 ? 24 : 12);
            }
            if (spinner != null) {
                Component msg = Component.translatable(mult >= 10 ? "deposit.slot.jackpot_item" : "deposit.slot.won_item",
                        mult, payout, itemName).withStyle(mult >= 10 ? ChatFormatting.GOLD : ChatFormatting.GREEN);
                spinner.displayClientMessage(msg, true);
            }
        } else {
            if (effects) {
                level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.65f, 0.7f);
                spawnFrontParticles(level, ParticleTypes.SMOKE, 8);
            }
            if (spinner != null) {
                spinner.displayClientMessage(Component.translatable("deposit.slot.lost").withStyle(ChatFormatting.RED), true);
            }
        }
        sync();
    }

    private void ejectPayout(ServerLevel level, Item item, int total) {
        int remaining = total;
        int maxStack = Math.max(1, item.getMaxStackSize());
        while (remaining > 0) {
            int count = Math.min(remaining, maxStack);
            remaining -= count;
            ejectStack(level, new ItemStack(item, count));
        }
    }

    private void ejectStack(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) return;
        Direction facing = getBlockState().hasProperty(SlotMachineBlock.FACING)
                ? getBlockState().getValue(SlotMachineBlock.FACING) : Direction.NORTH;
        double x = worldPosition.getX() + 0.5 + facing.getStepX() * 0.62;
        double y = worldPosition.getY() + 0.25;
        double z = worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.62;
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        double spreadX = (level.getRandom().nextDouble() - 0.5) * 0.06;
        double spreadZ = (level.getRandom().nextDouble() - 0.5) * 0.06;
        entity.setDeltaMovement(facing.getStepX() * 0.14 + spreadX, 0.16, facing.getStepZ() * 0.14 + spreadZ);
        entity.setPickUpDelay(6);
        level.addFreshEntity(entity);
    }

    private void spawnFrontParticles(ServerLevel level, SimpleParticleType type, int count) {
        Direction facing = getBlockState().hasProperty(SlotMachineBlock.FACING)
                ? getBlockState().getValue(SlotMachineBlock.FACING) : Direction.NORTH;
        double x = worldPosition.getX() + 0.5 + facing.getStepX() * 0.65;
        double y = worldPosition.getY() + 0.55;
        double z = worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.65;
        level.sendParticles(type, x, y, z, count, 0.25, 0.25, 0.25, 0.06);
    }

    public void dropContentsOnBreak(ServerLevel level, BlockPos pos) {
        if (spinning) {
            finishSpin(level, false);
        } else if (!stake.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stake);
            stake = ItemStack.EMPTY;
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private void writeClientData(CompoundTag tag) {
        if (!stake.isEmpty()) tag.put("Stake", stake.save(new CompoundTag()));
        tag.putBoolean("Spinning", spinning);
        tag.putInt("SpinTick", spinTick);
        tag.putInt("Revealed", revealed);
        tag.putInt("DisplayedReels", displayedReels);
        tag.putInt("LastWinMultiplier", lastWinMultiplier);
        tag.putInt("WinFlashTicks", winFlashTicks);
        tag.putInt("LeverTicks", leverTicks);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeClientData(tag);
        tag.putInt("PendingResult", pendingResult);
        if (spinnerId != null) tag.putUUID("Spinner", spinnerId);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stake = tag.contains("Stake") ? ItemStack.of(tag.getCompound("Stake")) : ItemStack.EMPTY;
        spinning = tag.getBoolean("Spinning");
        spinTick = tag.getInt("SpinTick");
        revealed = tag.contains("Revealed") ? tag.getInt("Revealed") : 3;
        displayedReels = tag.contains("DisplayedReels") ? tag.getInt("DisplayedReels") : DEFAULT_REELS;
        pendingResult = tag.contains("PendingResult") ? tag.getInt("PendingResult") : -1;
        lastWinMultiplier = tag.getInt("LastWinMultiplier");
        winFlashTicks = tag.getInt("WinFlashTicks");
        leverTicks = tag.getInt("LeverTicks");
        spinnerId = tag.hasUUID("Spinner") ? tag.getUUID("Spinner") : null;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        writeClientData(tag);
        return tag;
    }
}
