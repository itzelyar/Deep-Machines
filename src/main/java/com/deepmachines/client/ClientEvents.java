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
        event.registerLayerDefinition(SeaShotRenderer.ROCK, Shapes::rock);
        event.registerLayerDefinition(SeaMonsterRenderer.SHARK, Shapes::shark);
        event.registerLayerDefinition(SeaMonsterRenderer.ANGLER, Shapes::angler_fish);
        event.registerLayerDefinition(SeaMonsterRenderer.JELLYFISH, Shapes::electric_jellyfish);
        event.registerLayerDefinition(SeaMonsterRenderer.KRAKEN, Shapes::kraken);
        event.registerLayerDefinition(KrakenArmRenderer.PIECE, Shapes::kraken_piece);
        event.registerLayerDefinition(KrakenArmRenderer.TIP, Shapes::kraken_tip);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DeepMachines.SUBMARINE.get(), SubmarineRenderer::new);
        event.registerEntityRenderer(DeepMachines.FARM_ROBOT.get(), FarmRobotRenderer::new);
        event.registerEntityRenderer(DeepMachines.SHARK.get(), c -> new SeaMonsterRenderer<>(c, SeaMonsterRenderer.SHARK, "shark", 0.7F));
        event.registerEntityRenderer(DeepMachines.ANGLER_FISH.get(), c -> new SeaMonsterRenderer<>(c, SeaMonsterRenderer.ANGLER, "angler_fish", 0.0F));
        event.registerEntityRenderer(DeepMachines.JELLYFISH.get(), c -> new SeaMonsterRenderer<>(c, SeaMonsterRenderer.JELLYFISH, "electric_jellyfish", 0.3F));
        event.registerEntityRenderer(DeepMachines.KRAKEN.get(), c -> new SeaMonsterRenderer<>(c, SeaMonsterRenderer.KRAKEN, "kraken", 2.0F));
        event.registerEntityRenderer(DeepMachines.KRAKEN_ARM.get(), KrakenArmRenderer::new);
        event.registerEntityRenderer(DeepMachines.SEA_SHOT.get(), SeaShotRenderer::new);
    }
}
