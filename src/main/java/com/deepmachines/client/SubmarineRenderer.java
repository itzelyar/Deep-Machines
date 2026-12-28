package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.Submarine;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The submarine, with the upgrades that it has. */
public class SubmarineRenderer extends MobRenderer<Submarine, SubmarineRenderer.State, SubmarineRenderer.Model> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(DeepMachines.id("submarine"), "main");
    private static final Identifier TEXTURE = DeepMachines.id("textures/entity/submarine.png");

    public static class State extends LivingEntityRenderState {
        boolean arm, launcher, plates, drilling, inside;
        float screw;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart main, screw, arm, bit, launcher, plates;

        Model(ModelPart root) {
            super(root);
            this.main = root.getChild("main");
            this.screw = this.main.getChild("screw");
            this.arm = this.main.getChild("arm");
            this.bit = this.arm.getChild("bit");
            this.launcher = this.main.getChild("launcher");
            this.plates = this.main.getChild("plates");
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            this.main.xRot = s.xRot * Mth.DEG_TO_RAD;
            this.main.y += Mth.sin(s.ageInTicks * 0.06F) * 0.4F;
            this.screw.zRot = s.screw;
            this.arm.visible = s.arm;
            this.launcher.visible = s.launcher;
            this.plates.visible = s.plates;
            if (s.drilling) this.bit.zRot = s.ageInTicks * 1.1F;
        }
    }

    public SubmarineRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), 1.1F);
        this.addLayer(new GlowLayer<>(this, DeepMachines.id("textures/entity/submarine_glow.png")));
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(Submarine sub, State state, float partialTick) {
        super.extractRenderState(sub, state, partialTick);
        state.arm = sub.has(Submarine.DRILL_ARM);
        state.launcher = sub.has(Submarine.LAUNCHER);
        state.plates = sub.has(Submarine.PLATES);
        state.drilling = sub.isDrilling();
        Minecraft mc = Minecraft.getInstance();
        state.inside = mc.player != null && mc.player.getVehicle() == sub && mc.options.getCameraType().isFirstPerson();
        state.screw = Mth.lerp(partialTick, sub.screwBefore, sub.screw);
    }

    /** From the inside you look through the window, and not at the walls. */
    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.inside) super.submit(state, poseStack, collector, camera);
    }

    @Override
    public Identifier getTextureLocation(State state) { return TEXTURE; }
}
