package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.machine.MachineKind;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Connects menus with screens, and entities with their models. */
@Mod.EventBusSubscriber(modid = DeepMachines.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (MachineKind kind : MachineKind.values()) MenuScreens.register(DeepMachines.MACHINE_MENUS.get(kind).get(), MachineScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SubmarineRenderer.LAYER, Shapes::submarine);
        event.registerLayerDefinition(FarmRobotRenderer.LAYER, Shapes::farm_robot);
        event.registerLayerDefinition(SeaShotRenderer.HARPOON, Shapes::harpoon);
        event.registerLayerDefinition(SeaShotRenderer.TORPEDO, Shapes::torpedo);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DeepMachines.SUBMARINE.get(), SubmarineRenderer::new);
        event.registerEntityRenderer(DeepMachines.FARM_ROBOT.get(), FarmRobotRenderer::new);
        event.registerEntityRenderer(DeepMachines.SEA_SHOT.get(), SeaShotRenderer::new);
    }
}
