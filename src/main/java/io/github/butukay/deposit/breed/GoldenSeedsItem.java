package io.github.butukay.deposit.breed;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

public final class GoldenSeedsItem extends Item {
    public GoldenSeedsItem(Properties properties) {
        super(properties);
    }

    public static void registerEvents() {
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            ItemStack stack = event.getItemStack();
            if (!(stack.getItem() instanceof GoldenSeedsItem)) return;
            Entity target = event.getTarget();
            if (target.getType() != EntityType.CHICKEN || !(target instanceof Chicken chicken)) return;
            if (!chicken.isAlive()) return;

            Level level = event.getLevel();
            Player player = event.getEntity();
            if (chicken.isBaby()) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("deposit.breed.chicken_baby").withStyle(ChatFormatting.YELLOW), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                return;
            }

            if (level instanceof ServerLevel serverLevel) {
                DepositChickenEntity laying = DepositEntities.LAYING_CHICKEN.get().create(serverLevel);
                if (laying != null) {
                    laying.moveTo(chicken.getX(), chicken.getY(), chicken.getZ(), chicken.getYRot(), chicken.getXRot());
                    laying.setYHeadRot(chicken.getYHeadRot());
                    laying.setYBodyRot(chicken.yBodyRot);
                    laying.setHealth(Math.min(chicken.getHealth(), laying.getMaxHealth()));
                    if (chicken.hasCustomName()) {
                        laying.setCustomName(chicken.getCustomName());
                        laying.setCustomNameVisible(chicken.isCustomNameVisible());
                    }
                    if (chicken.isPersistenceRequired()) {
                        laying.setPersistenceRequired();
                    }
                    Entity leashHolder = chicken.getLeashHolder();
                    if (leashHolder != null) {
                        chicken.dropLeash(true, false);
                        laying.setLeashedTo(leashHolder, true);
                    }
                    chicken.discard();
                    serverLevel.addFreshEntity(laying);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    serverLevel.playSound(null, laying.getX(), laying.getY(), laying.getZ(),
                            SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.65f, 1.35f);
                    serverLevel.playSound(null, laying.getX(), laying.getY(), laying.getZ(),
                            SoundEvents.CHICKEN_AMBIENT, SoundSource.NEUTRAL, 1.0f, 1.2f);
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            laying.getX(), laying.getY() + 0.45, laying.getZ(), 16, 0.35, 0.3, 0.35, 0.05);
                    serverLevel.sendParticles(ParticleTypes.WAX_ON,
                            laying.getX(), laying.getY() + 0.45, laying.getZ(), 10, 0.3, 0.25, 0.3, 0.05);
                    if (player instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("deposit.breed.converted").withStyle(ChatFormatting.GOLD), true);
                    }
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("deposit.breed.golden_seeds_hint").withStyle(ChatFormatting.GRAY));
    }
}
