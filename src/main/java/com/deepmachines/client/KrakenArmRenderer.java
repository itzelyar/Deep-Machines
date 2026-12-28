package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.KrakenArm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws an arm as a chain of pieces along its curve, thick at the body and thin at the end. */
public class KrakenArmRenderer extends EntityRenderer<KrakenArm, KrakenArmRenderer.State> {
    static final ModelLayerLocation PIECE = new ModelLayerLocation(DeepMachines.id("kraken_piece"), "main"), TIP = new ModelLayerLocation(DeepMachines.id("kraken_tip"), "main");
    private static final Identifier PIECE_TEXTURE = DeepMachines.id("textures/entity/kraken_piece.png"), TIP_TEXTURE = DeepMachines.id("textures/entity/kraken_tip.png");
    private static final int POINTS = 19;

    public static class State extends EntityRenderState {
        Vec3[] curve = new Vec3[0];
        boolean hurt;
    }

    private static final class PartModel extends EntityModel<State> {
        private PartModel(ModelPart root) { super(root); }
    }

    private final PartModel piece, tip;

    public KrakenArmRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.piece = new PartModel(context.bakeLayer(PIECE));
        this.tip = new PartModel(context.bakeLayer(TIP));
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(KrakenArm arm, State state, float partialTick) {
        super.extractRenderState(arm, state, partialTick);
        Vec3 at = arm.getPosition(partialTick);
        Vec3[] curve = arm.curve(POINTS, partialTick);
        for (int i = 0; i < curve.length; i++) curve[i] = curve[i].subtract(at);
        state.curve = curve;
        state.hurt = arm.hurtTime > 0;
    }

    /** The arm is much longer than the entity. */
    @Override
    public boolean shouldRender(KrakenArm arm, Frustum frustum, double x, double y, double z) { return true; }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(state.hurt));
        for (int i = 0; i + 1 < state.curve.length; i++) {
            Vec3 a = state.curve[i], way = state.curve[i + 1].subtract(a);
            boolean last = i + 2 == state.curve.length;
            float thick = Mth.lerp(i / (float) (state.curve.length - 1), 1.45F, 0.6F);
            poseStack.pushPose();
            poseStack.translate(a.x, a.y, a.z);
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
            poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance())));
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F)); // models are upside down
            // a piece is one block long, and a little longer so that there are no holes
            if (last) poseStack.scale(1.0F, 1.0F, 1.0F);
            else poseStack.scale(thick, thick, (float) way.length() * 1.2F);
            collector.submitModel(last ? this.tip : this.piece, state, poseStack, RenderTypes.entityCutout(last ? TIP_TEXTURE : PIECE_TEXTURE), state.lightCoords, overlay, state.outlineColor, null);
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }
}
