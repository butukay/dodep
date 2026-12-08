package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.DepositMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class DepositEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DepositMod.MOD_ID);

    public static final RegistryObject<EntityType<DepositChickenEntity>> LAYING_CHICKEN = registerChicken("laying_chicken");
    public static final RegistryObject<EntityType<DepositChickenEntity>> RARE_CHICKEN = registerChicken("rare_chicken");
    public static final RegistryObject<EntityType<DepositChickenEntity>> EPIC_CHICKEN = registerChicken("epic_chicken");
    public static final RegistryObject<EntityType<DepositChickenEntity>> LEGENDARY_CHICKEN = registerChicken("legendary_chicken");
    public static final RegistryObject<EntityType<DepositChickenEntity>> MYTHIC_CHICKEN = registerChicken("mythic_chicken");
    public static final RegistryObject<EntityType<DepositChickenEntity>> CLASSIFIED_CHICKEN = registerChicken("classified_chicken");

    private DepositEntities() {}

    private static RegistryObject<EntityType<DepositChickenEntity>> registerChicken(String name) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(DepositChickenEntity::new, MobCategory.CREATURE)
                .sized(0.4f, 0.7f)
                .clientTrackingRange(10)
                .build(name));
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(DepositEntities::onAttributes);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(LAYING_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(RARE_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(EPIC_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(LEGENDARY_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(MYTHIC_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(CLASSIFIED_CHICKEN.get(), Chicken.createAttributes().build());
    }
}
