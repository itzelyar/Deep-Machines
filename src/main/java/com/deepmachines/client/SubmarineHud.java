package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.Submarine;
import com.deepmachines.network.Network;
import com.deepmachines.network.SubPacket;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Predicate;

/** What you see while you sit in a submarine, and what the mouse buttons do. */
@Mod.EventBusSubscriber(modid = DeepMachines.MODID, value = Dist.CLIENT)
public final class SubmarineHud {
    private SubmarineHud() {}

    private static boolean registered;

    @SubscribeEvent
    public static void onAddLayers(AddGuiOverlayLayersEvent event) {
        if (!registered) {
            registered = true;
            InputEvent.InteractionKeyMappingTriggered.BUS.addListener((Predicate<InputEvent.InteractionKeyMappingTriggered>) SubmarineClicks::onClick);
            RenderHandEvent.BUS.addListener((Predicate<RenderHandEvent>) SubmarineClicks::onHand);
        }
        event.getLayeredDraw().add(ForgeLayeredDraw.PRE_SLEEP_STACK, DeepMachines.id("submarine"), SubmarineHud::extract);
    }

    private static final class SubmarineClicks {
        /** Your hands are on the wheel. True = you don't see them. */
        private static boolean onHand(RenderHandEvent event) {
            Minecraft mc = Minecraft.getInstance();
            return mc.player != null && mc.player.getVehicle() instanceof Submarine;
        }

        /** Left-click: a torpedo. Right-click: the drill arm. True = the normal click doesn't happen. */
        private static boolean onClick(InputEvent.InteractionKeyMappingTriggered event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !(mc.player.getVehicle() instanceof Submarine sub)) return false;
            if (sub.getControllingPassenger() != mc.player) return false;
            if (event.isAttack()) {
                if (sub.has(Submarine.LAUNCHER)) Network.sendToServer(new SubPacket(SubPacket.FIRE));
                return true;
            }
            if (event.isUseItem() && sub.has(Submarine.DRILL_ARM)) {
                if (event.getHand() == InteractionHand.MAIN_HAND) Network.sendToServer(new SubPacket(SubPacket.DRILL));
                return true;
            }
            return false;
        }
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, int w, float full, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + 6, 0xFF1A2228);
        g.fill(x, y, x + w, y + 5, 0xFF38444C);
        g.fill(x, y, x + Math.round(w * Mth.clamp(full, 0.0F, 1.0F)), y + 5, color);
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !(mc.player.getVehicle() instanceof Submarine sub)) return;
            int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
            if (mc.options.getCameraType().isFirstPerson()) g.blit(RenderPipelines.GUI_TEXTURED, DeepMachines.id("textures/gui/cockpit.png"), 0, 0, 0.0F, 0.0F, width, height, width, height);

            int x = 10, y = height - 66, w = 74;
            g.fill(x - 6, y - 6, x + w + 6, y + 58, 0xC0101820);
            float power = sub.getEnergy() / (float) Submarine.MAX_ENERGY, health = sub.getHealth() / sub.getMaxHealth();
            boolean blink = System.currentTimeMillis() / 400 % 2 == 0;
            g.text(mc.font, Component.translatable("hud.deepmachines.battery", Math.round(power * 100.0F)), x, y, power < 0.15F && blink ? 0xFFFF5040 : 0xFFFFD24A, true);
            bar(g, x, y + 10, w, power, 0xFFFFC030);
            g.text(mc.font, Component.translatable("hud.deepmachines.hull", Math.round(health * 100.0F)), x, y + 19, health < 0.25F && blink ? 0xFFFF5040 : 0xFFD8E4EC, true);
            bar(g, x, y + 29, w, health, health < 0.25F ? 0xFFE04030 : 0xFF50C878);
            int depth = Math.max(0, mc.player.level().getSeaLevel() - Mth.floor(sub.getY() + 1.0));
            g.text(mc.font, Component.translatable("hud.deepmachines.depth", depth), x, y + 38, 0xFF7FE0FF, true);
            if (sub.isDrilling()) g.text(mc.font, Component.translatable("hud.deepmachines.drill_on"), x, y + 48, 0xFF7CE07C, true);
            else if (sub.has(Submarine.DRILL_ARM)) g.text(mc.font, Component.translatable("hud.deepmachines.drill_off"), x, y + 48, 0xFF8A98A2, true);
            if (sub.has(Submarine.LAUNCHER)) {
                g.item(new ItemStack(DeepMachines.TORPEDO.get()), x + w - 24, y + 36);
                g.text(mc.font, Component.literal(String.valueOf(sub.getTorpedoes())), x + w - 8, y + 41, sub.getTorpedoes() == 0 ? 0xFFFF5040 : 0xFFFFFFFF, true);
            }
        } catch (RuntimeException e) {
            // never crash the game because of the HUD, just skip this frame
        }
    }
}
