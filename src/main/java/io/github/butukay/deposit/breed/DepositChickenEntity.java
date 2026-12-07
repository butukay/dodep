package io.github.butukay.deposit.breed;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

public final class DepositChickenEntity extends Chicken {
    private static final String NBT_EGG_TIME = "DepositEggTime";
    private int customEggTime;

    public DepositChickenEntity(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        this.customEggTime = nextEggDelay();
    }

    public boolean isMythic() {
        return getType() == DepositEntities.MYTHIC_CHICKEN.get();
    }

    private int nextEggDelay() {
        return isMythic()
                ? 2800 + random.nextInt(2000)
                : 3600 + random.nextInt(2400);
    }

    @Override
    public void aiStep() {
        // Prevent vanilla Chicken.aiStep() from laying a normal white egg
        this.eggTime = Math.max(this.eggTime, 600);
        super.aiStep();

        if (level().isClientSide()) {
            if (isMythic() && !isBaby() && random.nextInt(14) == 0) {
                level().addParticle(ParticleTypes.ENCHANT,
                        getX() + (random.nextDouble() - 0.5) * 0.5,
                        getY() + 0.45 + random.nextDouble() * 0.35,
                        getZ() + (random.nextDouble() - 0.5) * 0.5,
                        0.0, 0.04, 0.0);
            }
            return;
        }

        if (isAlive() && !isBaby() && !isChickenJockey() && --customEggTime <= 0) {
            EggRarity rarity = EggRarity.rollEgg(isMythic(), random::nextInt);
            playSound(SoundEvents.CHICKEN_EGG, 1.0f,
                    (random.nextFloat() - random.nextFloat()) * 0.2f + (isMythic() ? 1.2f : 1.0f));
            spawnAtLocation(rarity.item());
            gameEvent(GameEvent.ENTITY_PLACE);
            if (level() instanceof ServerLevel serverLevel) {
                var particle = rarity == EggRarity.MYTHIC ? ParticleTypes.TOTEM_OF_UNDYING
                        : rarity == EggRarity.LEGENDARY ? ParticleTypes.END_ROD
                        : rarity == EggRarity.EPIC ? ParticleTypes.ENCHANT
                        : ParticleTypes.HAPPY_VILLAGER;
                serverLevel.sendParticles(particle, getX(), getY() + 0.35, getZ(),
                        rarity == EggRarity.MYTHIC ? 14 : 6, 0.25, 0.2, 0.25, 0.04);
            }
            customEggTime = nextEggDelay();
        }
    }

    @Override
    public @Nullable Chicken getBreedOffspring(ServerLevel level, AgeableMob partner) {
        // Breeding produces a regular Laying Chicken; Mythic Chickens are obtained via egg incubation on Hay Bales
        return DepositEntities.LAYING_CHICKEN.get().create(level);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(NBT_EGG_TIME, customEggTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(NBT_EGG_TIME)) {
            customEggTime = Math.max(1, tag.getInt(NBT_EGG_TIME));
        }
    }
}
