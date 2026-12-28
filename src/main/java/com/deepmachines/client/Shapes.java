package com.deepmachines.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shapes of all models. The textures have two pixels for every pixel here. */
final class Shapes {
    private Shapes() {}

    /** submarine */
    public static LayerDefinition submarine() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition main = root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -11.0F, -18.0F, 22.0F, 22.0F, 37.0F)
                .texOffs(118, 0).addBox(-13.0F, -8.0F, -15.0F, 26.0F, 16.0F, 31.0F)
                .texOffs(104, 59).addBox(-8.0F, -13.0F, -14.0F, 16.0F, 2.0F, 29.0F)
                .texOffs(0, 94).addBox(-8.0F, 11.0F, -14.0F, 16.0F, 2.0F, 29.0F)
                .texOffs(46, 125).addBox(-7.0F, -7.0F, 15.5F, 14.0F, 14.0F, 6.0F)
                .texOffs(86, 125).addBox(-8.0F, -7.0F, -22.0F, 16.0F, 14.0F, 5.0F)
                .texOffs(136, 125).addBox(-9.0F, -8.0F, -19.0F, 18.0F, 16.0F, 2.0F)
                .texOffs(196, 125).addBox(-4.5F, -17.0F, -3.0F, 9.0F, 5.0F, 9.0F)
                .texOffs(0, 148).addBox(-5.5F, -18.0F, -4.0F, 11.0F, 2.0F, 11.0F)
                .texOffs(64, 148).addBox(-1.0F, -22.0F, 7.0F, 2.0F, 10.0F, 2.0F)
                .texOffs(90, 161).addBox(-1.0F, -23.0F, 4.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(176, 148).addBox(-13.5F, -4.0F, -20.0F, 4.0F, 4.0F, 5.0F)
                .texOffs(194, 148).addBox(9.5F, -4.0F, -20.0F, 4.0F, 4.0F, 5.0F)
                .texOffs(72, 148).addBox(-20.0F, -1.0F, 4.0F, 7.0F, 2.0F, 9.0F)
                .texOffs(104, 148).addBox(13.0F, -1.0F, 4.0F, 7.0F, 2.0F, 9.0F)
                .texOffs(176, 125).addBox(-1.0F, -19.0F, 12.0F, 2.0F, 8.0F, 8.0F)
                .texOffs(44, 148).addBox(-1.0F, 11.0F, 12.0F, 2.0F, 5.0F, 8.0F)
                .texOffs(90, 94).addBox(-10.0F, 14.0F, -10.0F, 3.0F, 2.0F, 22.0F)
                .texOffs(140, 94).addBox(7.0F, 14.0F, -10.0F, 3.0F, 2.0F, 22.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        main.addOrReplaceChild("screw", CubeListBuilder.create()
                .texOffs(104, 161).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 3.0F)
                .texOffs(130, 161).addBox(-9.0F, -1.5F, 1.0F, 18.0F, 3.0F, 1.0F)
                .texOffs(128, 125).addBox(-1.5F, -9.0F, 1.2F, 3.0F, 18.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 21.5F));
        PartDefinition arm = main.addOrReplaceChild("arm", CubeListBuilder.create()
                .texOffs(136, 148).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 6.0F)
                .texOffs(212, 148).addBox(-3.0F, -3.0F, -7.0F, 6.0F, 6.0F, 3.0F), PartPose.offset(0.0F, 9.0F, -17.0F));
        arm.addOrReplaceChild("bit", CubeListBuilder.create()
                .texOffs(156, 148).addBox(-3.5F, -3.5F, -3.0F, 7.0F, 7.0F, 3.0F)
                .texOffs(38, 161).addBox(-2.5F, -2.5F, -6.0F, 5.0F, 5.0F, 3.0F)
                .texOffs(118, 161).addBox(-1.5F, -1.5F, -9.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(44, 170).addBox(-0.5F, -0.5F, -11.0F, 1.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, -7.0F));
        main.addOrReplaceChild("launcher", CubeListBuilder.create()
                .texOffs(190, 94).addBox(-18.0F, -2.0F, -16.0F, 5.0F, 5.0F, 18.0F)
                .texOffs(168, 161).addBox(-17.0F, -1.0F, -17.0F, 3.0F, 3.0F, 1.0F)
                .texOffs(0, 125).addBox(13.0F, -2.0F, -16.0F, 5.0F, 5.0F, 18.0F)
                .texOffs(176, 161).addBox(14.0F, -1.0F, -17.0F, 3.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        main.addOrReplaceChild("plates", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-14.5F, -6.0F, -12.0F, 2.0F, 11.0F, 24.0F)
                .texOffs(52, 59).addBox(12.5F, -6.0F, -12.0F, 2.0F, 11.0F, 24.0F)
                .texOffs(54, 161).addBox(-6.0F, -14.5F, 8.0F, 12.0F, 2.0F, 6.0F)
                .texOffs(0, 161).addBox(-6.0F, -14.5F, -13.0F, 12.0F, 2.0F, 7.0F)
                .texOffs(184, 161).addBox(-10.0F, -10.0F, -19.0F, 20.0F, 2.0F, 2.0F)
                .texOffs(0, 170).addBox(-10.0F, 8.0F, -19.0F, 20.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    /** farm_robot */
    public static LayerDefinition farm_robot() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("right_wheels", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -1.0F, -5.0F, 3.0F, 4.0F, 10.0F)
                .texOffs(26, 0).addBox(-1.0F, -2.0F, -4.0F, 2.0F, 6.0F, 8.0F), PartPose.offset(-3.5F, 21.0F, 0.0F));
        root.addOrReplaceChild("left_wheels", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-1.5F, -1.0F, -5.0F, 3.0F, 4.0F, 10.0F)
                .texOffs(26, 14).addBox(-1.0F, -2.0F, -4.0F, 2.0F, 6.0F, 8.0F), PartPose.offset(3.5F, 21.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-4.0F, -6.0F, -3.5F, 8.0F, 7.0F, 7.0F)
                .texOffs(20, 42).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(0, 42).addBox(-3.5F, -6.0F, 3.5F, 7.0F, 6.0F, 3.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(30, 28).addBox(-4.0F, -6.0F, -3.5F, 8.0F, 6.0F, 7.0F)
                .texOffs(40, 51).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(44, 51).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(0, 51).addBox(-5.0F, -4.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(8, 51).addBox(4.0F, -4.0F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(44, 42).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(16, 51).addBox(-1.5F, 5.0F, -1.5F, 3.0F, 2.0F, 3.0F)
                .texOffs(52, 51).addBox(-1.5F, 7.0F, -1.5F, 1.0F, 2.0F, 2.0F)
                .texOffs(58, 51).addBox(0.5F, 7.0F, -1.5F, 1.0F, 2.0F, 2.0F), PartPose.offset(-5.0F, -4.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(52, 42).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(28, 51).addBox(-1.5F, 5.0F, -1.5F, 3.0F, 2.0F, 3.0F)
                .texOffs(0, 57).addBox(-1.5F, 7.0F, -1.5F, 1.0F, 2.0F, 2.0F)
                .texOffs(6, 57).addBox(0.5F, 7.0F, -1.5F, 1.0F, 2.0F, 2.0F), PartPose.offset(5.0F, -4.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** harpoon */
    public static LayerDefinition harpoon() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 16.0F)
                .texOffs(38, 0).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(0, 17).addBox(-2.5F, -0.5F, -6.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(34, 0).addBox(-0.5F, -2.5F, -6.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(48, 0).addBox(-1.0F, -1.0F, 8.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** torpedo */
    public static LayerDefinition torpedo() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -2.0F, -6.0F, 4.0F, 4.0F, 13.0F)
                .texOffs(42, 0).addBox(-1.5F, -1.5F, -8.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(0, 17).addBox(-4.0F, -0.5F, 5.0F, 8.0F, 1.0F, 3.0F)
                .texOffs(34, 0).addBox(-0.5F, -4.0F, 5.0F, 1.0F, 8.0F, 3.0F)
                .texOffs(22, 17).addBox(-1.0F, -1.0F, 7.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** shark */
    public static LayerDefinition shark() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition main = root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -5.0F, -10.0F, 10.0F, 9.0F, 16.0F)
                .texOffs(96, 0).addBox(-4.0F, -4.5F, -16.0F, 8.0F, 6.0F, 6.0F)
                .texOffs(76, 25).addBox(-3.0F, -3.5F, -19.0F, 6.0F, 4.0F, 3.0F)
                .texOffs(0, 25).addBox(-1.0F, -11.0F, -3.0F, 2.0F, 6.0F, 6.0F)
                .texOffs(94, 25).addBox(-1.0F, -13.0F, 0.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(60, 37).addBox(-3.5F, 1.5F, -15.8F, 1.0F, 1.0F, 1.0F)
                .texOffs(64, 37).addBox(-1.5F, 1.5F, -15.8F, 1.0F, 1.0F, 1.0F)
                .texOffs(68, 37).addBox(0.5F, 1.5F, -15.8F, 1.0F, 1.0F, 1.0F)
                .texOffs(72, 37).addBox(2.5F, 1.5F, -15.8F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        main.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(36, 25).addBox(-3.5F, 0.0F, -6.0F, 7.0F, 2.0F, 7.0F)
                .texOffs(76, 37).addBox(-3.5F, -1.0F, -5.8F, 1.0F, 1.0F, 1.0F)
                .texOffs(80, 37).addBox(-1.5F, -1.0F, -5.8F, 1.0F, 1.0F, 1.0F)
                .texOffs(84, 37).addBox(0.5F, -1.0F, -5.8F, 1.0F, 1.0F, 1.0F)
                .texOffs(88, 37).addBox(2.5F, -1.0F, -5.8F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 1.5F, -10.0F));
        main.addOrReplaceChild("fin_r", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-9.0F, -0.5F, 0.0F, 9.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-5.0F, 2.0F, -3.0F, 0.0F, 0.35F, 0.35F));
        main.addOrReplaceChild("fin_l", CubeListBuilder.create()
                .texOffs(30, 37).addBox(0.0F, -0.5F, 0.0F, 9.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(5.0F, 2.0F, -3.0F, 0.0F, -0.35F, -0.35F));
        PartDefinition tail = main.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-3.5F, -3.0F, 0.0F, 7.0F, 6.0F, 8.0F), PartPose.offset(0.0F, -1.0F, 6.0F));
        tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(16, 25).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F)
                .texOffs(82, 0).addBox(-1.0F, -10.0F, 4.0F, 2.0F, 9.0F, 5.0F)
                .texOffs(64, 25).addBox(-1.0F, 1.0F, 4.0F, 2.0F, 5.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 8.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** angler_fish */
    public static LayerDefinition angler_fish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition main = root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(44, 35).addBox(-0.5F, -9.0F, -1.0F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        main.addOrReplaceChild("skin", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -7.0F, -7.0F, 12.0F, 9.0F, 13.0F)
                .texOffs(64, 0).addBox(-5.0F, 2.0F, -3.0F, 10.0F, 4.0F, 9.0F)
                .texOffs(66, 22).addBox(-1.0F, -10.0F, 1.0F, 2.0F, 3.0F, 7.0F)
                .texOffs(0, 35).addBox(-9.0F, -1.0F, 0.0F, 3.0F, 1.0F, 5.0F)
                .texOffs(16, 35).addBox(6.0F, -1.0F, 0.0F, 3.0F, 1.0F, 5.0F)
                .texOffs(48, 35).addBox(-6.0F, 1.5F, -7.2F, 1.0F, 3.0F, 1.0F)
                .texOffs(72, 35).addBox(-4.0F, 1.5F, -7.2F, 1.0F, 2.0F, 1.0F)
                .texOffs(52, 35).addBox(-2.0F, 1.5F, -7.2F, 1.0F, 3.0F, 1.0F)
                .texOffs(76, 35).addBox(0.0F, 1.5F, -7.2F, 1.0F, 2.0F, 1.0F)
                .texOffs(56, 35).addBox(2.0F, 1.5F, -7.2F, 1.0F, 3.0F, 1.0F)
                .texOffs(80, 35).addBox(4.0F, 1.5F, -7.2F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        main.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-6.5F, 0.0F, -8.0F, 13.0F, 4.0F, 9.0F)
                .texOffs(60, 35).addBox(-5.5F, -3.0F, -7.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(32, 35).addBox(-3.5F, -4.0F, -7.8F, 1.0F, 4.0F, 1.0F)
                .texOffs(64, 35).addBox(-1.5F, -3.0F, -7.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(36, 35).addBox(0.5F, -4.0F, -7.8F, 1.0F, 4.0F, 1.0F)
                .texOffs(68, 35).addBox(2.5F, -3.0F, -7.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(40, 35).addBox(4.5F, -4.0F, -7.8F, 1.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 2.0F, -2.0F));
        main.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(44, 22).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 5.0F)
                .texOffs(50, 0).addBox(-0.5F, -6.0F, 4.0F, 1.0F, 12.0F, 6.0F), PartPose.offset(0.0F, -1.0F, 6.0F));
        main.addOrReplaceChild("light", CubeListBuilder.create()
                .texOffs(100, 22).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(84, 22).addBox(-0.5F, -6.0F, -7.0F, 1.0F, 1.0F, 7.0F)
                .texOffs(104, 22).addBox(-1.5F, -6.0F, -10.0F, 3.0F, 4.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -1.0F, -0.5F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** electric_jellyfish */
    public static LayerDefinition electric_jellyfish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition main = root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(4, 33).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 8.0F, 3.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        main.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 7.0F, 12.0F)
                .texOffs(32, 33).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 2.0F, 8.0F)
                .texOffs(0, 47).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(0, 19).addBox(-6.5F, 0.0F, -6.5F, 13.0F, 1.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        main.addOrReplaceChild("arm0", CubeListBuilder.create()
                .texOffs(52, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 13.0F, 1.0F), PartPose.offset(4.5F, 1.0F, 0.0F));
        main.addOrReplaceChild("arm1", CubeListBuilder.create()
                .texOffs(16, 33).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offset(3.2F, 1.0F, 3.2F));
        main.addOrReplaceChild("arm2", CubeListBuilder.create()
                .texOffs(56, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 13.0F, 1.0F), PartPose.offset(0.0F, 1.0F, 4.5F));
        main.addOrReplaceChild("arm3", CubeListBuilder.create()
                .texOffs(20, 33).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offset(-3.2F, 1.0F, 3.2F));
        main.addOrReplaceChild("arm4", CubeListBuilder.create()
                .texOffs(60, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 13.0F, 1.0F), PartPose.offset(-4.5F, 1.0F, 0.0F));
        main.addOrReplaceChild("arm5", CubeListBuilder.create()
                .texOffs(24, 33).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offset(-3.2F, 1.0F, -3.2F));
        main.addOrReplaceChild("arm6", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 13.0F, 1.0F), PartPose.offset(-0.0F, 1.0F, -4.5F));
        main.addOrReplaceChild("arm7", CubeListBuilder.create()
                .texOffs(28, 33).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offset(3.2F, 1.0F, -3.2F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** kraken */
    public static LayerDefinition kraken() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition main = root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -9.0F, -9.0F, 18.0F, 14.0F, 17.0F)
                .texOffs(136, 0).addBox(-10.0F, -8.0F, -6.0F, 20.0F, 10.0F, 12.0F)
                .texOffs(84, 31).addBox(-8.0F, -10.5F, -6.0F, 16.0F, 2.0F, 12.0F)
                .texOffs(16, 47).addBox(-10.5F, -6.0F, -9.0F, 5.0F, 6.0F, 5.0F)
                .texOffs(36, 47).addBox(5.5F, -6.0F, -9.0F, 5.0F, 6.0F, 5.0F)
                .texOffs(134, 47).addBox(-9.5F, -8.5F, -10.0F, 5.0F, 2.0F, 5.0F)
                .texOffs(154, 47).addBox(4.5F, -8.5F, -10.0F, 5.0F, 2.0F, 5.0F)
                .texOffs(108, 47).addBox(-4.0F, -1.0F, -12.0F, 8.0F, 4.0F, 5.0F)
                .texOffs(184, 47).addBox(-2.0F, 3.0F, -12.5F, 4.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        main.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(70, 0).addBox(-9.5F, -16.0F, -6.0F, 19.0F, 16.0F, 14.0F)
                .texOffs(200, 0).addBox(-8.0F, -24.0F, -5.0F, 16.0F, 8.0F, 12.0F)
                .texOffs(44, 31).addBox(-5.5F, -30.0F, -3.5F, 11.0F, 6.0F, 9.0F)
                .texOffs(56, 47).addBox(-3.0F, -34.0F, -2.0F, 6.0F, 4.0F, 6.0F)
                .texOffs(0, 31).addBox(-17.0F, -24.0F, 0.0F, 9.0F, 14.0F, 2.0F)
                .texOffs(22, 31).addBox(8.0F, -24.0F, 0.0F, 9.0F, 14.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 3.0F, -0.5F, 0.0F, 0.0F));
        main.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(80, 47).addBox(-3.5F, 0.0F, -4.0F, 7.0F, 3.0F, 7.0F)
                .texOffs(174, 47).addBox(-1.5F, -2.0F, -5.0F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 2.0F, -7.0F));
        main.addOrReplaceChild("arm0", CubeListBuilder.create()
                .texOffs(140, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(6.5F, 4.0F, 1.3F));
        main.addOrReplaceChild("arm1", CubeListBuilder.create()
                .texOffs(156, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(2.7F, 4.0F, 4.5F));
        main.addOrReplaceChild("arm2", CubeListBuilder.create()
                .texOffs(172, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(-2.7F, 4.0F, 4.5F));
        main.addOrReplaceChild("arm3", CubeListBuilder.create()
                .texOffs(188, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(-6.5F, 4.0F, 1.3F));
        main.addOrReplaceChild("arm4", CubeListBuilder.create()
                .texOffs(204, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(-6.5F, 4.0F, -3.3F));
        main.addOrReplaceChild("arm5", CubeListBuilder.create()
                .texOffs(220, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(-2.7F, 4.0F, -6.5F));
        main.addOrReplaceChild("arm6", CubeListBuilder.create()
                .texOffs(236, 31).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(2.7F, 4.0F, -6.5F));
        main.addOrReplaceChild("arm7", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(6.5F, 4.0F, -3.3F));
        return LayerDefinition.create(mesh, 256, 64);
    }

    /** kraken_piece */
    public static LayerDefinition kraken_piece() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -6.0F, 0.0F, 12.0F, 12.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** kraken_tip */
    public static LayerDefinition kraken_tip() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -3.5F, -2.0F, 9.0F, 7.0F, 14.0F)
                .texOffs(0, 21).addBox(-3.0F, -2.5F, 12.0F, 6.0F, 5.0F, 7.0F)
                .texOffs(26, 21).addBox(-1.5F, -1.5F, 19.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(40, 21).addBox(-5.5F, 2.5F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(48, 21).addBox(3.5F, 2.5F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(56, 21).addBox(-5.5F, 2.5F, 5.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(0, 33).addBox(3.5F, 2.5F, 5.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(8, 33).addBox(-5.5F, 2.5F, 9.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(16, 33).addBox(3.5F, 2.5F, 9.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** rock */
    public static LayerDefinition rock() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition main = root.addOrReplaceChild("main", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -4.0F, -5.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        main.addOrReplaceChild("b", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4.5F, -4.5F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.6F, 0.7F, 0.3F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
