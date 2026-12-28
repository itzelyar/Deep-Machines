package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.AnglerFish;
import com.deepmachines.entity.ElectricJellyfish;
import com.deepmachines.entity.Kraken;
import com.deepmachines.entity.SeaMonster;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Draws sharks, angler fish, jellyfish and the head of the Kraken. Parts with the same name move the same way. */
public class SeaMonsterRenderer<T extends SeaMonster> extends MobRenderer<T, SeaMonsterRenderer.State, SeaMonsterRenderer.Model> {
    static final ModelLayerLocation SHARK = layer("shark"), ANGLER = layer("angler_fish"), JELLYFISH = layer("electric_jellyfish"), KRAKEN = layer("kraken");

    private static ModelLayerLocation layer(String name) { return new ModelLayerLocation(DeepMachines.id(name), "main"); }

    public static class State extends LivingEntityRenderState {
        int pose;
        float poseTime, speed;
        /** The angler fish in the dark: you only see the light. */
        boolean hidden;
    }

    public static class Model extends EntityModel<State> {
        private final String name;
        private final Map<String, ModelPart> parts = new HashMap<>();

        Model(ModelPart root, String name) {
            super(root);
            this.name = name;
            ModelPart main = root.getChild("main");
            this.parts.put("main", main);
            for (String part : new String[] {"tail", "jaw", "fin_r", "fin_l", "light", "skin", "bell"}) if (main.hasChild(part)) this.parts.put(part, main.getChild(part));
            if (main.hasChild("tail") && this.parts.get("tail").hasChild("tail2")) this.parts.put("tail2", this.parts.get("tail").getChild("tail2"));
            for (int i = 0; i < 8; i++) if (main.hasChild("arm" + i)) this.parts.put("arm" + i, main.getChild("arm" + i));
        }

        private ModelPart part(String name) { return this.parts.get(name); }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            float t = s.ageInTicks;
            ModelPart main = this.part("main");
            switch (this.name) {
                case "shark" -> {
                    main.xRot = s.xRot * Mth.DEG_TO_RAD;
                    float fast = s.pose == 1 ? 0.75F : 0.32F, wave = Mth.sin(t * fast);
                    main.yRot = wave * 0.08F;
                    this.part("tail").yRot = -wave * 0.35F;
                    this.part("tail2").yRot = -Mth.sin(t * fast - 0.9F) * 0.5F;
                    this.part("jaw").xRot = s.pose == 1 ? 0.55F : 0.08F;
                    this.part("fin_r").zRot += Mth.sin(t * 0.1F) * 0.08F;
                    this.part("fin_l").zRot -= Mth.sin(t * 0.1F) * 0.08F;
                }
                case "angler_fish" -> {
                    main.xRot = s.xRot * Mth.DEG_TO_RAD;
                    float wave = Mth.sin(t * (s.pose == AnglerFish.HUNT ? 0.8F : 0.15F));
                    this.part("tail").yRot = wave * 0.45F;
                    this.part("jaw").xRot = s.pose == AnglerFish.HUNT ? 0.35F + Mth.abs(Mth.sin(t * 0.35F)) * 0.45F : 0.12F;
                    this.part("light").xRot += Mth.sin(t * 0.07F) * 0.12F;
                    this.part("light").zRot = Mth.sin(t * 0.05F) * 0.15F;
                    this.part("skin").visible = this.part("tail").visible = this.part("jaw").visible = !s.hidden;
                }
                case "electric_jellyfish" -> {
                    float pulse = Mth.sin(t * 0.26F), big = s.pose == ElectricJellyfish.CHARGE ? 1.0F + Math.min(0.35F, s.poseTime * 0.011F) + Mth.sin(t * 1.6F) * 0.04F : 1.0F;
                    ModelPart bell = this.part("bell");
                    bell.xScale = bell.zScale = big * (1.0F + pulse * 0.09F);
                    bell.yScale = big * (1.0F - pulse * 0.09F);
                    for (int i = 0; i < 8; i++) {
                        ModelPart arm = this.part("arm" + i);
                        if (arm == null) continue;
                        arm.xRot = Mth.sin(t * 0.12F + i) * 0.22F;
                        arm.zRot = Mth.cos(t * 0.1F + i * 1.7F) * 0.22F;
                    }
                }
                default -> { // the Kraken
                    float breath = Mth.sin(t * 0.08F);
                    ModelPart bell = this.part("bell"), jaw = this.part("jaw");
                    bell.xRot = -0.5F + breath * 0.05F;
                    bell.xScale = bell.yScale = 1.0F + breath * 0.03F;
                    if (s.pose == Kraken.WEAK) {
                        main.zRot = Mth.sin(t * 0.09F) * 0.3F;
                        main.xRot = 0.35F + breath * 0.08F;
                        jaw.xRot = 0.5F;
                    } else if (s.pose == Kraken.ROAR) {
                        main.xRot = -0.25F;
                        main.zRot = Mth.sin(t * 1.4F) * 0.04F;
                        jaw.xRot = 0.9F;
                    } else if (s.pose == Kraken.SUCK) {
                        main.xRot = -0.35F;
                        jaw.xRot = 1.1F + Mth.sin(t * 0.8F) * 0.08F;
                        bell.xScale = bell.yScale = 1.1F + Mth.sin(t * 0.5F) * 0.07F;
                    } else if (s.pose == Kraken.DASH) {
                        main.xRot = s.xRot * Mth.DEG_TO_RAD - 0.15F;
                        jaw.xRot = 0.7F;
                    } else {
                        main.xRot = breath * 0.04F;
                        jaw.xRot = 0.15F + breath * 0.06F;
                    }
                    for (int i = 0; i < 8; i++) if (this.part("arm" + i) != null) this.part("arm" + i).xRot = 0.25F + Mth.sin(t * 0.15F + i) * 0.25F;
                }
            }
        }
    }

    private final Identifier texture;
    private final boolean kraken;

    public SeaMonsterRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, float shadow) {
        super(context, new Model(context.bakeLayer(layer), name), shadow);
        this.texture = DeepMachines.id("textures/entity/" + name + ".png");
        this.kraken = name.equals("kraken");
        this.addLayer(new GlowLayer<>(this, DeepMachines.id("textures/entity/" + name + "_glow.png")));
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(T monster, State state, float partialTick) {
        super.extractRenderState(monster, state, partialTick);
        state.pose = monster.getMobPose();
        state.poseTime = monster.getPoseTime(partialTick);
        state.hidden = monster instanceof AnglerFish && state.pose == AnglerFish.HIDE && state.distanceToCameraSq > 36.0;
    }

    @Override
    protected void scale(State state, PoseStack poseStack) { if (this.kraken) poseStack.scale(2.2F, 2.2F, 2.2F); }

    /** Nothing here falls over when it dies. */
    @Override
    protected float getFlipDegrees() { return this.kraken ? 0.0F : 180.0F; }

    @Override
    public Identifier getTextureLocation(State state) { return this.texture; }
}
