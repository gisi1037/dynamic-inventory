package dev.gilbe.dynamicinventory.compat.ae2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import appeng.parts.automation.UpgradeInventory;
import dev.gilbe.dynamicinventory.client.AeNativePanelControls;
import dev.gilbe.dynamicinventory.client.AeNativePanelControls.Frame;
import dev.gilbe.dynamicinventory.client.AeNativePanelControls.Placement;
import dev.gilbe.dynamicinventory.client.InventoryPanelLayout.Rect;
import dev.gilbe.dynamicinventory.client.NativePanelFrame;
import dev.gilbe.dynamicinventory.compat.ThaumicEnergisticsCompatibility;
import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;

/** Client-only placement of the reviewed AE2 upgrade/toolbox inventories beside the main frame. */
public final class AppliedEnergisticsSidePanels extends Gui {

    private static final int GAP = 3;
    private static final int PADDING = AeNativePanelControls.PADDING;
    private static final ResourceLocation SLOTS = new ResourceLocation("textures/gui/container/inventory.png");
    private static final ResourceLocation SECURITY = new ResourceLocation(
        "appliedenergistics2",
        "textures/guis/security.png");
    private static final ResourceLocation AE_STATES = new ResourceLocation(
        "appliedenergistics2",
        "textures/guis/states.png");
    private static final ResourceLocation ASSEMBLER_SLOTS = new ResourceLocation(
        "thaumicenergistics",
        "textures/gui/arcane.assembler.png");
    private final List<Panel> panels;
    private final boolean stacked;
    private final Map<Slot, int[]> origins = new IdentityHashMap<>();

    private AppliedEnergisticsSidePanels(List<Panel> panels, boolean stacked) {
        this.panels = panels;
        this.stacked = stacked;
        panels.sort(Comparator.comparingInt(panel -> panel.top));
        for (Panel panel : panels) for (Slot slot : panel.slots) origins.put(
            slot,
            panel.linking ? new int[] { slot.xDisplayPosition - 195, slot.yDisplayPosition }
                : new int[] { slot.xDisplayPosition - panel.left, slot.yDisplayPosition - panel.top });
        for (Panel panel : panels) measure(panel);
    }

    public static AppliedEnergisticsSidePanels create(GuiContainer gui, ContainerInventoryRegion region) {
        if (!AppliedEnergisticsBackground.hasSidePanels(
            gui.getClass()
                .getName()))
            return null;
        boolean arcaneAssembler = ThaumicEnergisticsCompatibility.ASSEMBLER.equals(
            gui.getClass()
                .getName());
        Panel assemblerEquipment = arcaneAssembler ? new Panel(false) : null;
        Map<IInventory, Panel> groups = new IdentityHashMap<>();
        boolean linking = AppliedEnergisticsBackground.isSecurity(
            gui.getClass()
                .getName());
        int sideLeft = AppliedEnergisticsBackground.mainSheetWidth(
            gui.getClass()
                .getName(),
            177);
        for (Slot slot : gui.inventorySlots.inventorySlots) {
            if (slot.slotNumber >= region.nativeSlotCount || region.logical(slot.slotNumber) >= 0) continue;
            boolean assemblerTool = arcaneAssembler && slot.getClass()
                .getName()
                .equals("thaumicenergistics.common.container.slot.SlotNetworkTool");
            if (!assemblerTool && slot.xDisplayPosition < sideLeft) continue;
            if (arcaneAssembler && !assemblerTool) {
                assemblerEquipment.add(slot);
                continue;
            }
            // AE2 creates one backing inventory for upgrades and another for the borrowed toolbox.
            // Group by that actual owner, never by slot IDs or the player's current inventory size.
            groups.computeIfAbsent(slot.inventory, ignored -> new Panel(linking))
                .add(slot);
        }
        for (Map.Entry<IInventory, Panel> entry : groups.entrySet()) {
            Panel panel = entry.getValue();
            panel.toolbox = arcaneAssembler || entry.getKey()
                .getClass()
                .getName()
                .equals("appeng.items.contents.NetworkToolViewer");
            if (arcaneAssembler) panel.slots.sort(Comparator.comparingInt(Slot::getSlotIndex));
            panel.id = panel.toolbox ? "toolbox" : "side" + panel.slots.get(0).slotNumber;
        }
        List<Panel> panels = new ArrayList<>(groups.values());
        if (assemblerEquipment != null && !assemblerEquipment.slots.isEmpty()) {
            assemblerEquipment.id = "equipment";
            assemblerEquipment.assemblerEquipment = true;
            panels.add(assemblerEquipment);
        }
        return panels.isEmpty() ? null
            : new AppliedEnergisticsSidePanels(
                panels,
                AppliedEnergisticsBackground.isInterfaceTerminal(
                    gui.getClass()
                        .getName()));
    }

    public boolean contains(Slot slot) {
        return origins.containsKey(slot);
    }

    public int width(int mainWidth) {
        int width = mainWidth;
        for (Panel panel : panels) {
            // Cell Workbench upgrade slots can become enabled without reinitializing the GUI.
            // Reserve their possible column now so revealing them cannot push the toolbox off screen.
            int contentWidth = 0;
            for (Slot slot : panel.slots) contentWidth = Math.max(contentWidth, origins.get(slot)[0] + 16);
            int panelWidth = GAP + (panel.linking ? 47 : contentWidth + PADDING * 2);
            width = stacked ? Math.max(width, mainWidth + panelWidth) : width + panelWidth;
        }
        return width;
    }

    public List<Rect> bounds(int left, int top) {
        List<Rect> result = new ArrayList<>();
        for (Panel panel : panels) if (panel.visible()) result.add(panel.bounds(left, top));
        return result;
    }

    public void detachedFrames(List<Frame> frames, int left, int top) {
        for (Panel panel : panels) if (panel.visible()) {
            Rect suggested = new Rect(left + panel.x, top + panel.y, panel.width(), panel.height());
            if (panel.toolbox) {
                int columns = Math.max(1, (panel.contentWidth + 2) / 18);
                int rows = Math.max(1, (panel.contentHeight + 2) / 18);
                frames.add(new Frame(panel.id, suggested, panel.slots.size(), columns, rows));
            } else frames.add(new Frame(panel.id, suggested));
        }
    }

    public void placeDetached(AeNativePanelControls controls) {
        for (Panel panel : panels) panel.detached = controls.placement(panel.id);
    }

    public void positionSlots(int left, int top) {
        for (Panel panel : panels) if (panel.visible()) for (int i = 0; i < panel.slots.size(); i++) {
            Slot slot = panel.slots.get(i);
            Placement custom = panel.detached;
            if (custom != null && panel.toolbox) {
                boolean visible = custom.slotVisible(i);
                slot.xDisplayPosition = visible ? custom.slotX(i) - left : -10000;
                slot.yDisplayPosition = visible ? custom.slotY(i) - top : -10000;
            } else {
                int[] origin = origins.get(slot);
                Rect bounds = panel.bounds(left, top);
                int padding = panel.linking ? 0 : PADDING;
                slot.xDisplayPosition = bounds.x - left + padding + origin[0];
                slot.yDisplayPosition = bounds.y - top + padding + origin[1];
            }
        }
    }

    public int position(int mainWidth, int headerTop) {
        int bottom = headerTop;
        int nextX = mainWidth + GAP;
        for (Panel panel : panels) {
            panel.detached = null;
            measure(panel);
            if (!panel.visible()) continue;
            // Keep every native side inventory beside the machine. A borrowed tool must not
            // occupy the player band's height or displace detached player panels to the right.
            panel.x = nextX;
            panel.y = stacked && bottom > headerTop ? bottom + GAP : headerTop;
            bottom = Math.max(bottom, panel.y + panel.height());
            if (!stacked) nextX += panel.width() + GAP;
        }
        positionSlots(0, 0);
        return bottom;
    }

    public void draw(int left, int top, int style, int borderWidth, int frameCrop, int cornerCrop) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            for (Panel panel : panels) {
                if (!panel.visible()) continue;
                Rect bounds = panel.bounds(left, top);
                NativePanelFrame.draw(
                    bounds.x,
                    bounds.y,
                    bounds.width,
                    bounds.height,
                    style == 0 ? 2 : style,
                    borderWidth,
                    frameCrop,
                    cornerCrop,
                    null);
                GL11.glColor4f(1, 1, 1, 1);
                if (panel.linking) {
                    Minecraft.getMinecraft()
                        .getTextureManager()
                        .bindTexture(SECURITY);
                    // Keep AE2's linking arrow and larger output-slot artwork, without its old frame.
                    int contentTop = bounds.y;
                    drawTexturedModalRect(bounds.x + 16, contentTop + 9, 211, 9, 18, 18);
                    drawTexturedModalRect(bounds.x + 17, contentTop + 32, 212, 32, 18, 25);
                    drawTexturedModalRect(bounds.x + 12, contentTop + 63, 207, 63, 26, 26);
                    continue;
                }
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(SLOTS);
                for (Slot slot : panel.slots) if (slot.func_111238_b() && slot.xDisplayPosition != -10000) {
                    int x = left + slot.xDisplayPosition, y = top + slot.yDisplayPosition;
                    if (panel.assemblerEquipment) drawAssemblerSlot(panel, slot, x, y);
                    else drawTexturedModalRect(x - 1, y - 1, 7, 83, 18, 18);
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void drawAssemblerSlot(Panel panel, Slot slot, int x, int y) {
        int[] origin = origins.get(slot);
        var textures = Minecraft.getMinecraft()
            .getTextureManager();
        textures.bindTexture(ASSEMBLER_SLOTS);
        drawTexturedModalRect(x - 1, y - 1, panel.left + origin[0] - 1, panel.top + origin[1] - 1, 18, 18);
        if (slot.inventory instanceof UpgradeInventory) {
            textures.bindTexture(AE_STATES);
            drawTexturedModalRect(x, y, 240, 208, 16, 16);
        }
    }

    /** AE2 keeps disabled optional upgrade slots in the container so changing cells needs no new window. */
    private void measure(Panel panel) {
        panel.contentWidth = panel.contentHeight = 0;
        for (Slot slot : panel.slots) if (slot.func_111238_b()) {
            int[] origin = origins.get(slot);
            panel.contentWidth = Math.max(panel.contentWidth, origin[0] + 16);
            panel.contentHeight = Math.max(panel.contentHeight, origin[1] + 16);
        }
    }

    private static final class Panel {

        private final List<Slot> slots = new ArrayList<>();
        private final boolean linking;
        private boolean toolbox, assemblerEquipment;
        private String id;
        private Placement detached;
        private int left = Integer.MAX_VALUE, top = Integer.MAX_VALUE, x, y;
        private int contentWidth, contentHeight;

        private Panel(boolean linking) {
            this.linking = linking;
        }

        private void add(Slot slot) {
            slots.add(slot);
            left = Math.min(left, slot.xDisplayPosition);
            top = Math.min(top, slot.yDisplayPosition);
        }

        private int width() {
            return linking ? 47 : visible() ? contentWidth + PADDING * 2 : 0;
        }

        private int height() {
            return linking ? 96 : visible() ? contentHeight + PADDING * 2 : 0;
        }

        private boolean visible() {
            return linking || contentWidth > 0;
        }

        private Rect bounds(int originX, int originY) {
            return detached == null ? new Rect(originX + x, originY + y, width(), height()) : detached.bounds();
        }
    }
}
