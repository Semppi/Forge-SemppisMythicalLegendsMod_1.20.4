package net.semppi.semppis_mythical_legends_mod.entity.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.entity.custom.PukisEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class PukisModel extends GeoModel<PukisEntity> {
    @Override
    public ResourceLocation getModelResource(PukisEntity animatable) {
        return new ResourceLocation(SemppisMythicalLegendsMod.MOD_ID, "geo/pukis.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(PukisEntity animatable) {
        return new ResourceLocation(SemppisMythicalLegendsMod.MOD_ID, "textures/entity/pukis_grayscale.png");
    }

    @Override
    public ResourceLocation getAnimationResource(PukisEntity animatable) {
        return new ResourceLocation(SemppisMythicalLegendsMod.MOD_ID, "animations/pukis.animation.json");
    }

    @Override
    public void setCustomAnimations(PukisEntity animatable, long instanceId, AnimationState<PukisEntity> animationState) {
        CoreGeoBone head = getAnimationProcessor().getBone("head");

        if (head != null) {
            EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);

            head.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(entityData.netHeadYaw() * Mth.DEG_TO_RAD);
        }

        // Blockbench animation.pukis.full. Always reset these dedicated bones for empty entities too.
        float progress = Math.max(0, animatable.getStoredGoldCount() - 1) / (float) (PukisEntity.GOLD_CAPACITY - 1);
        applyFullPose("tail_base_bulk", progress, 1.4F, 1.5F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("torso_bulk", progress, 1.3F, 1.5F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("right_cheek", progress, 2.8F, 0.8F, 1F, -0.175F, 0F, 0F, 0F, 12.5F, 0F);
        applyFullPose("neck_end_bulk", progress, 1.3F, 1.4F, 1F, 0F, -0.2F, 0F, 0F, 0F, 0F);
        applyFullPose("neck_base_bulk", progress, 1.3F, 1.4F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("neck_mid_bulk", progress, 1.3F, 1.3F, 1F, 0F, -0.2F, 0F, 0F, 0F, 0F);
        applyFullPose("chest_bulk", progress, 1.3F, 1.3F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("left_cheek", progress, 2.8F, 0.8F, 1F, 0.175F, 0F, 0F, 0F, -12.5F, 0F);
        applyFullPose("left_face_bulk", progress, 1F, 0.8F, 1F, -0.075F, 0.175F, 0.05F, -10F, 0F, -15F);
        applyFullPose("tail_start_bulk", progress, 1.46F, 1.42F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("tail_bend_bulk", progress, 1.35F, 1.56F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("tail2_bulk", progress, 1.31F, 1.42F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("tail3_bulk", progress, 1.29F, 1.21F, 1F, 0F, 0F, 0F, 0F, 0F, 0F);
        applyFullPose("right_face_bulk", progress, 1F, 0.8F, 1F, 0.075F, 0.175F, 0.05F, -10F, 0F, 15F);
    }

    private void applyFullPose(String name, float t, float sx, float sy, float sz,
                               float x, float y, float z, float rx, float ry, float rz) {
        CoreGeoBone bone = getAnimationProcessor().getBone(name);
        if (bone == null) return;

        bone.setScaleX(Mth.lerp(t, 1F, sx));
        bone.setScaleY(Mth.lerp(t, 1F, sy));
        bone.setScaleZ(Mth.lerp(t, 1F, sz));
        // Convert Blockbench animation coordinates to GeckoLib bone coordinates.
        bone.setPosX(-x * t);
        bone.setPosY(y * t);
        bone.setPosZ(z * t);
        bone.setRotX(-rx * Mth.DEG_TO_RAD * t);
        bone.setRotY(-ry * Mth.DEG_TO_RAD * t);
        bone.setRotZ(rz * Mth.DEG_TO_RAD * t);
    }
}
