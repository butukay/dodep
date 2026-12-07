package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.block.DepositBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class IncubatingEggBlockEntity extends BlockEntity {
    public static final int INCUBATION_TICKS = 600; // 30 seconds on a hay bale
    private static final String NBT_PROGRESS = "Progress";

    private int progress;

    public IncubatingEggBlockEntity(BlockPos pos, BlockState state) {
        super(DepositBlocks.INCUBATING_EGG_BE.get(), pos, state);
    }

    public int percent() {
        return Math.min(100, progress * 100 / INCUBATION_TICKS);
    }

    public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, IncubatingEggBlockEntity be) {
        be.progress++;
        EggRarity rarity = state.hasProperty(IncubatingEggBlock.RARITY)
                ? state.getValue(IncubatingEggBlock.RARITY) : EggRarity.RARE;

        if (be.progress % 20 == 0) {
            var particle = rarity == EggRarity.MYTHIC ? ParticleTypes.END_ROD
                    : rarity == EggRarity.LEGENDARY ? ParticleTypes.WAX_ON
                    : rarity == EggRarity.EPIC ? ParticleTypes.ENCHANT
                    : ParticleTypes.HAPPY_VILLAGER;
            level.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5,
                    rarity == EggRarity.MYTHIC ? 4 : 2, 0.2, 0.15, 0.2, 0.02);
            be.setChanged();
        }

        if (be.progress == INCUBATION_TICKS / 3 || be.progress == (INCUBATION_TICKS * 2) / 3 || be.progress == INCUBATION_TICKS - 40) {
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7f, 1.15f);
            level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5,
                    6, 0.18, 0.15, 0.18, 0.05);
        }

        if (be.progress >= INCUBATION_TICKS) {
            hatch(level, pos, rarity);
        }
    }

    private static void hatch(ServerLevel level, BlockPos pos, EggRarity rarity) {
        level.removeBlock(pos, false);
        boolean mythic = rarity.rollsMythicHatch(level.getRandom()::nextInt);
        DepositChickenEntity chick = (mythic ? DepositEntities.MYTHIC_CHICKEN : DepositEntities.LAYING_CHICKEN)
                .get().create(level);
        if (chick != null) {
            chick.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5,
                    level.getRandom().nextFloat() * 360f, 0f);
            // Baby chicken that grows up in 5 minutes (or faster when fed seeds)
            chick.setAge(-6000);
            level.addFreshEntity(chick);
        }

        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.9f, mythic ? 1.3f : 1.05f);
        if (mythic) {
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.85f, 1.35f);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32, 0.4, 0.4, 0.4, 0.15);
        } else {
            level.playSound(null, pos, SoundEvents.CHICKEN_AMBIENT, SoundSource.BLOCKS, 0.9f, 1.5f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 14, 0.3, 0.25, 0.3, 0.05);
        }

        Component msg = Component.translatable(mythic ? "deposit.breed.hatched_mythic" : "deposit.breed.hatched_laying")
                .withStyle(mythic ? ChatFormatting.RED : ChatFormatting.GOLD);
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pos, 16)) {
                player.displayClientMessage(msg, true);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(NBT_PROGRESS, progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress = Math.max(0, tag.getInt(NBT_PROGRESS));
    }
}
