package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.SeaShot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Harpoons and torpedoes, with the tip in front. */
public class SeaShotRenderer extends EntityRenderer<SeaShot, SeaShotRenderer.State> {
    static final ModelLayerLocation HARPOON = new ModelLayerLocation(DeepMachines.id("harpoon"), "main"), TORPEDO = new ModelLayerLocation(DeepMachines.id("torpedo"), "main"), ROCK = new ModelLayerLocation(DeepMachines.id("rock"), "main");
    private static final Identifier[] TEXTURES = {DeepMachines.id("textures/entity/harpoon.png"), DeepMachines.id("textures/entity/torpedo.png"), DeepMachines.id("textures/entity/rock.png")};

    public static class State extends EntityRenderState {
        int kind;
        float yaw, pitch;
    }

    private static final class ShotModel extends EntityModel<State> {
        private ShotModel(ModelPart root) { super(root); }
    }

    private final ShotModel[] models;

    public SeaShotRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = new ShotModel[] {new ShotModel(context.bakeLayer(HARPOON)), new ShotModel(context.bakeLayer(TORPEDO)), new ShotModel(context.bakeLayer(ROCK))};
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(SeaShot shot, State state, float partialTick) {
        super.extractRenderState(shot, state, partialTick);
        state.kind = Math.clamp(shot.getKind(), 0, 2);
        Vec3 way = shot.getDeltaMovement();
        state.yaw = (float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG);
        state.pitch = (float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.17F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw + 180.0F)); // the tip of the model is at -z
        poseStack.mulPose(Axis.XP.rotationDegrees(state.pitch));
        if (state.kind != SeaShot.HARPOON) poseStack.mulPose(Axis.ZP.rotationDegrees(state.ageInTicks * 20.0F));
        collector.submitModel(this.models[state.kind], state, poseStack, RenderTypes.entityCutout(TEXTURES[state.kind]), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
