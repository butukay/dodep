package io.github.butukay.deposit.block;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.breed.IncubatingEggBlock;
import io.github.butukay.deposit.breed.IncubatingEggBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class DepositBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DepositMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DepositMod.MOD_ID);

    public static final RegistryObject<Block> SLOT_MACHINE = BLOCKS.register("slot_machine",
            () -> new SlotMachineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final RegistryObject<BlockEntityType<SlotMachineBlockEntity>> SLOT_MACHINE_BE =
            BLOCK_ENTITIES.register("slot_machine",
                    () -> BlockEntityType.Builder.of(SlotMachineBlockEntity::new, SLOT_MACHINE.get()).build(null));

    public static final RegistryObject<Block> INCUBATING_EGG = BLOCKS.register("incubating_egg",
            () -> new IncubatingEggBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.5f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<BlockEntityType<IncubatingEggBlockEntity>> INCUBATING_EGG_BE =
            BLOCK_ENTITIES.register("incubating_egg",
                    () -> BlockEntityType.Builder.of(IncubatingEggBlockEntity::new, INCUBATING_EGG.get()).build(null));

    private DepositBlocks() {}
}
