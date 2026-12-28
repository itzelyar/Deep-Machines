package com.deepmachines.client;

import com.deepmachines.DeepMachines;
import com.deepmachines.machine.MachineEntity;
import com.deepmachines.machine.MachineKind;
import com.deepmachines.machine.Product;
import com.deepmachines.menu.MachineMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** The window of every machine: power on the left, what it does in the middle, what is wrong on the right. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final Identifier TEXTURE = DeepMachines.id("textures/gui/machine.png");
    private static final int BAR_X = 9, BAR_Y = 18, BAR_W = 12, BAR_H = 50;
    private static final int GRID_X = 27, GRID_Y = 16, GRID_W = 20, GRID_H = 18, COLUMNS = 7;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private boolean over(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= this.leftPos + x && mouseX < this.leftPos + x + w && mouseY >= this.topPos + y && mouseY < this.topPos + y + h;
    }

    private void part(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
        if (w > 0 && h > 0) g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.leftPos + x, this.topPos + y, u, v, w, h, 256, 256);
    }

    private void text(GuiGraphicsExtractor g, Component text, int x, int y, int color) { g.text(this.font, text, this.leftPos + x, this.topPos + y, color, false); }

    private void centered(GuiGraphicsExtractor g, Component text, int y) { this.text(g, text, 98 - this.font.width(text) / 2, y, 0xFF2A3640); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.part(g, 0, 0, 0, 0, this.imageWidth, this.imageHeight);
        for (int i = 0; i < this.menu.kind.slots; i++) {
            Slot slot = this.menu.slots.get(i);
            this.part(g, slot.x - 1, slot.y - 1, i == this.menu.kind.upgradeSlot ? 176 : 194, 0, 18, 18);
        }
        int full = Math.min(BAR_H, Math.round(BAR_H * this.menu.energy() / (float) this.menu.kind.maxEnergy));
        this.part(g, BAR_X, BAR_Y + BAR_H - full, 212, BAR_H - full, BAR_W, full);
        int progress = this.menu.progress(), most = this.menu.maxProgress();
        switch (this.menu.kind) {
            case GENERATOR -> {
                this.part(g, 81, 26, 176, 18, 14, 14);
                int fire = progress <= 0 ? 0 : Math.max(1, progress * 14 / most);
                this.part(g, 81, 26 + 14 - fire, 190, 18 + 14 - fire, 14, fire);
            }
            case CRUSHER -> {
                this.part(g, 76, 35, 176, 52, 24, 17);
                this.part(g, 76, 35, 200, 52, Math.min(24, progress * 24 / most), 17);
            }
            case DRILL -> {
                boolean hover = this.over(mouseX, mouseY, 134, 20, 20, 20);
                this.part(g, 134, 20, hover ? 196 : 176, 72, 20, 20);
                g.item(new ItemStack(this.menu.option() == 0 ? Items.RAW_IRON : Items.COBBLESTONE), this.leftPos + 136, this.topPos + 22);
            }
            case WORKSHOP -> {
                for (int i = 0; i < Product.ALL.size(); i++) {
                    Product product = Product.ALL.get(i);
                    int x = GRID_X + i % COLUMNS * GRID_W, y = GRID_Y + i / COLUMNS * GRID_H;
                    boolean can = this.can(product), hover = this.over(mouseX, mouseY, x, y, 18, 18);
                    this.part(g, x, y, !can ? 216 : hover ? 196 : 176, 96, 18, 18);
                    ItemStack stack = product.make();
                    g.item(stack, this.leftPos + x + 1, this.topPos + y + 1);
                    if (!can) g.fill(this.leftPos + x + 1, this.topPos + y + 1, this.leftPos + x + 17, this.topPos + y + 17, 0x80505A64);
                }
            }
            default -> {}
        }
    }

    private boolean can(Product product) {
        return this.menu.inventory.player.isCreative() || this.menu.energy() >= product.power() && product.canPay(this.menu.inventory);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        MachineKind kind = this.menu.kind;
        int extra = this.menu.extra(), status = this.menu.status();
        String key = switch (status) {
            case MachineEntity.WORKING -> "working";
            case MachineEntity.NO_POWER -> "no_power";
            case MachineEntity.FULL -> "full";
            case MachineEntity.DONE -> "done";
            case MachineEntity.NO_WATER -> "no_water";
            default -> "idle";
        };
        if (kind == MachineKind.GENERATOR || kind == MachineKind.CHARGER) key += "." + kind.id;
        Component state = Component.translatable("gui.deepmachines." + key);
        int color = status == MachineEntity.WORKING ? 0xFF1E7A3A : status == MachineEntity.IDLE || status == MachineEntity.DONE ? 0xFF3A4A58 : 0xFFB02A1A;
        if (kind != MachineKind.WORKSHOP) this.text(g, state, 168 - this.font.width(state), 73, color);
        switch (kind) {
            case GENERATOR -> this.centeredSmall(g, Component.translatable("gui.deepmachines.machines", extra), 104, 34);
            case DRILL -> {
                this.text(g, Component.translatable("gui.deepmachines.layer"), 26, 26, 0xFF2A3640);
                this.text(g, Component.literal(String.valueOf(extra)), 26, 37, 0xFF2A3640);
            }
            case PUMP -> this.centered(g, extra > 0 ? Component.translatable("gui.deepmachines.dry", extra) : Component.translatable("gui.deepmachines.place_in_water"), 26);
            case CHARGER -> {
                this.centered(g, Component.translatable("gui.deepmachines.charger1"), 30);
                this.centered(g, Component.translatable("gui.deepmachines.charger2"), 42);
            }
            default -> {}
        }
        this.tooltips(g, mouseX, mouseY);
    }

    private void centeredSmall(GuiGraphicsExtractor g, Component text, int x, int y) { this.text(g, text, x, y, 0xFF2A3640); }

    private void tooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (this.over(mouseX, mouseY, BAR_X, BAR_Y, BAR_W, BAR_H)) {
            g.setTooltipForNextFrame(this.font, Component.translatable("gui.deepmachines.power", this.menu.energy(), this.menu.kind.maxEnergy), mouseX, mouseY);
            return;
        }
        if (this.menu.kind == MachineKind.DRILL && this.over(mouseX, mouseY, 134, 20, 20, 20)) {
            g.setTooltipForNextFrame(this.font, Component.translatable(this.menu.option() == 0 ? "gui.deepmachines.only_ores" : "gui.deepmachines.everything"), mouseX, mouseY);
            return;
        }
        if (this.menu.kind.upgradeSlot >= 0) {
            Slot slot = this.menu.slots.get(this.menu.kind.upgradeSlot);
            if (!slot.hasItem() && this.menu.getCarried().isEmpty() && this.over(mouseX, mouseY, slot.x, slot.y, 16, 16)) {
                g.setTooltipForNextFrame(this.font, Component.translatable("gui.deepmachines.upgrades"), mouseX, mouseY);
                return;
            }
        }
        int index = this.product(mouseX, mouseY);
        if (index < 0) return;
        Product product = Product.ALL.get(index);
        ItemStack made = product.make();
        List<Component> lines = new ArrayList<>();
        lines.add(product.count() > 1 ? Component.literal(product.count() + "x ").append(made.getHoverName()) : made.getHoverName().copy());
        if (!(made.getItem() instanceof net.minecraft.world.item.BlockItem)) lines.add(Component.translatable(made.getItem().getDescriptionId() + ".info").withStyle(s -> s.withColor(0x7FC8E8)));
        for (Product.Part part : product.parts()) {
            Item item = part.item().get();
            int have = Product.count(this.menu.inventory, item);
            lines.add(Component.literal(Math.min(have, part.count()) + "/" + part.count() + " ").append(new ItemStack(item).getHoverName()).withStyle(s -> s.withColor(have >= part.count() ? 0x7CE07C : 0xFF7060)));
        }
        boolean power = this.menu.energy() >= product.power();
        lines.add(Component.translatable("gui.deepmachines.power", Math.min(this.menu.energy(), product.power()), product.power()).withStyle(s -> s.withColor(power ? 0x7CE07C : 0xFF7060)));
        g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
    }

    private int product(int mouseX, int mouseY) {
        if (this.menu.kind != MachineKind.WORKSHOP) return -1;
        for (int i = 0; i < Product.ALL.size(); i++) if (this.over(mouseX, mouseY, GRID_X + i % COLUMNS * GRID_W, GRID_Y + i / COLUMNS * GRID_H, 18, 18)) return i;
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int x = (int) event.x(), y = (int) event.y();
        int button = this.product(x, y);
        if (this.menu.kind == MachineKind.DRILL && this.over(x, y, 134, 20, 20, 20)) button = 0;
        if (button >= 0) {
            if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
