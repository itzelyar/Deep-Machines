package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.FarmRobot;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The farm robot: it rolls, looks around and grabs with its arms. */
public class FarmRobotRenderer extends MobRenderer<FarmRobot, FarmRobotRenderer.State, FarmRobotRenderer.Model> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(DeepMachines.id("farm_robot"), "main");
    private static final Identifier TEXTURE = DeepMachines.id("textures/entity/farm_robot.png");

    public static class State extends LivingEntityRenderState {
        float grab;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart body, head, rightArm, leftArm, rightWheels, leftWheels;

        Model(ModelPart root) {
            super(root);
            this.body = root.getChild("body");
            this.head = this.body.getChild("head");
            this.rightArm = this.body.getChild("right_arm");
            this.leftArm = this.body.getChild("left_arm");
            this.rightWheels = root.getChild("right_wheels");
            this.leftWheels = root.getChild("left_wheels");
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            this.head.setRotation(s.xRot * Mth.DEG_TO_RAD, s.yRot * Mth.DEG_TO_RAD, 0.0F);
            float shake = Mth.sin(s.walkAnimationPos * 1.6F) * Math.min(1.0F, s.walkAnimationSpeed);
            this.body.y += shake * 0.35F;
            this.body.zRot = shake * 0.03F;
            float grab = Mth.sin(s.grab * Mth.PI) * 1.3F, idle = Mth.sin(s.ageInTicks * 0.08F) * 0.05F;
            this.rightArm.xRot = -0.45F - grab + idle;
            this.leftArm.xRot = -0.45F - grab - idle;
            this.rightWheels.y += -shake * 0.2F;
            this.leftWheels.y += shake * 0.2F;
        }
    }

    public FarmRobotRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), 0.35F);
        this.addLayer(new GlowLayer<>(this, DeepMachines.id("textures/entity/farm_robot_glow.png")));
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(FarmRobot robot, State state, float partialTick) {
        super.extractRenderState(robot, state, partialTick);
        state.grab = robot.getAttackAnim(partialTick);
    }

    @Override
    public Identifier getTextureLocation(State state) { return TEXTURE; }
}
