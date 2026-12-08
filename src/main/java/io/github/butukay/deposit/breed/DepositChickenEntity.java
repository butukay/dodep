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

    public ChickenTier tier() {
        return ChickenTier.fromEntityType(getType());
    }

    private int nextEggDelay() {
        ChickenTier t = tier();
        return t.minLayTicks() + random.nextInt(t.layJitterTicks());
    }

    @Override
    public void aiStep() {
        // Prevent vanilla Chicken.aiStep() from laying a normal white egg
        this.eggTime = Math.max(this.eggTime, 600);
        super.aiStep();

        ChickenTier tier = tier();
        if (level().isClientSide()) {
            if (!isBaby()) {
                spawnAmbientParticle(tier);
            }
            return;
        }

        if (isAlive() && !isBaby() && !isChickenJockey() && --customEggTime <= 0) {
            EggRarity rarity = EggRarity.rollEgg(tier, random::nextInt);
            float pitch = (random.nextFloat() - random.nextFloat()) * 0.2f
                    + (tier == ChickenTier.CLASSIFIED ? 1.35f : tier == ChickenTier.MYTHIC ? 1.2f : 1.0f);
            playSound(SoundEvents.CHICKEN_EGG, 1.0f, pitch);
            if (rarity == EggRarity.CLASSIFIED) {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 0.85f);
            }
            spawnAtLocation(rarity.item());
            gameEvent(GameEvent.ENTITY_PLACE);
            if (level() instanceof ServerLevel serverLevel) {
                var particle = switch (rarity) {
                    case CLASSIFIED -> ParticleTypes.DRAGON_BREATH;
                    case MYTHIC -> ParticleTypes.TOTEM_OF_UNDYING;
                    case LEGENDARY -> ParticleTypes.END_ROD;
                    case EPIC -> ParticleTypes.ENCHANT;
                    case RARE -> ParticleTypes.HAPPY_VILLAGER;
                };
                int count = rarity == EggRarity.CLASSIFIED ? 20 : rarity == EggRarity.MYTHIC ? 14 : 6;
                serverLevel.sendParticles(particle, getX(), getY() + 0.35, getZ(), count, 0.25, 0.2, 0.25, 0.04);
            }
            customEggTime = nextEggDelay();
        }
    }

    private void spawnAmbientParticle(ChickenTier tier) {
        double px = getX() + (random.nextDouble() - 0.5) * 0.5;
        double py = getY() + 0.45 + random.nextDouble() * 0.35;
        double pz = getZ() + (random.nextDouble() - 0.5) * 0.5;
        switch (tier) {
            case LEGENDARY -> {
                if (random.nextInt(26) == 0) {
                    level().addParticle(ParticleTypes.WAX_ON, px, py, pz, 0.0, 0.03, 0.0);
                }
            }
            case MYTHIC -> {
                if (random.nextInt(14) == 0) {
                    level().addParticle(ParticleTypes.FLAME, px, py, pz, 0.0, 0.02, 0.0);
                }
            }
            case CLASSIFIED -> {
                if (random.nextInt(7) == 0) {
                    level().addParticle(ParticleTypes.PORTAL, px, py, pz, 0.0, 0.05, 0.0);
                }
                if (random.nextInt(20) == 0) {
                    level().addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.03, 0.0);
                }
            }
            default -> {}
        }
    }

    @Override
    public @Nullable Chicken getBreedOffspring(ServerLevel level, AgeableMob partner) {
        // Breeding produces a regular vanilla Chicken; special chickens require Golden Seeds or Hay Bale incubation
        return EntityType.CHICKEN.create(level);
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
