package io.github.butukay.deposit.client.render;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.breed.DepositChickenEntity;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class DepositChickenRenderer extends MobRenderer<DepositChickenEntity, ChickenModel<DepositChickenEntity>> {
    private static final ResourceLocation LAYING_TEXTURE =
            new ResourceLocation(DepositMod.MOD_ID, "textures/entity/laying_chicken.png");
    private static final ResourceLocation MYTHIC_TEXTURE =
            new ResourceLocation(DepositMod.MOD_ID, "textures/entity/mythic_chicken.png");

    public DepositChickenRenderer(EntityRendererProvider.Context context) {
        super(context, new ChickenModel<>(context.bakeLayer(ModelLayers.CHICKEN)), 0.3f);
    }

    @Override
    public ResourceLocation getTextureLocation(DepositChickenEntity entity) {
        return entity.isMythic() ? MYTHIC_TEXTURE : LAYING_TEXTURE;
    }

    @Override
    protected float getBob(DepositChickenEntity entity, float partialTick) {
        float flap = Mth.lerp(partialTick, entity.oFlap, entity.flap);
        float flapSpeed = Mth.lerp(partialTick, entity.oFlapSpeed, entity.flapSpeed);
        return (Mth.sin(flap) + 1.0f) * flapSpeed;
    }
}
