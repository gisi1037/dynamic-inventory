package dev.gilbe.dynamicinventory.compat.mui1;

import java.util.ArrayList;
import java.util.List;

import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.gtnewhorizons.modularui.api.math.Size;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.api.widget.Widget;
import com.gtnewhorizons.modularui.common.internal.wrapper.ModularGui;
import com.gtnewhorizons.modularui.common.widget.ScrollBar;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;

import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.DetachedChestPanel;
import dev.gilbe.dynamicinventory.client.HotbarBankPanel;
import dev.gilbe.dynamicinventory.client.InventoryPanelLayout.Rect;
import dev.gilbe.dynamicinventory.client.PanelSettingsOverlay;
import dev.gilbe.dynamicinventory.client.PlayerPanelProfiles;

/** Projects the existing MUI1 inventory widgets for machine windows with a right-hand control strip. */
public final class Mui1DetachedPanels {

    private static final int GRID_WIDTH = 9 * 18;
    private static final int CONTROL_SIZE = 12;
    private static final int HIDDEN = -10000;

    private final ModularGui gui;
    private final ModularWindow window;
    private final InventoryViewport viewport;
    private final SlotWidget[] widgets;
    private final Size attachedSize;
    private final Rect machine;
    private final Rect attached;
    private final Pos2d viewportPosition;
    private final int viewportWidth;
    private final DetachedChestPanel controller;
    private boolean detached;
    private int attachedScroll;

    public static Mui1DetachedPanels create(ModularGui gui) {
        ModularWindow window = gui.getContext()
            .getMainWindow();
        int nativeHeight = ((Mui1WindowAccess) window).dynamicinventory$nativeHeight();
        if (nativeHeight <= 0) return null;
        for (Widget widget : window.getChildren()) {
            if (!(widget instanceof PlayerInventoryGroup group)) continue;
            Rect inventory = bounds(group);
            int gridRight = inventory.x + GRID_WIDTH;
            int sidebar = inventory.right();
            List<Rect> occupied = new ArrayList<>();
            for (Widget sibling : window.getChildren()) {
                if (sibling == group) continue;
                Rect rect = bounds(sibling);
                if (rect.width <= 0 || rect.height <= 0) continue;
                occupied.add(rect);
                if (rect.x >= gridRight && rect.y < inventory.bottom() && rect.bottom() > inventory.y)
                    sidebar = Math.min(sidebar, rect.x);
            }
            if (sidebar >= inventory.right()) continue;

            SlotWidget[] slots = slots(gui, group);
            if (slots == null) continue;
            Pos2d origin = window.getPos();
            Rect machine = new Rect(origin.x, origin.y, window.getSize().width, nativeHeight);
            return new Mui1DetachedPanels(gui, window, group, slots, machine, inventory, sidebar, occupied);
        }
        return null;
    }

    private Mui1DetachedPanels(ModularGui gui, ModularWindow window, PlayerInventoryGroup group, SlotWidget[] widgets,
        Rect machine, Rect inventory, int sidebar, List<Rect> occupied) {
        this.gui = gui;
        this.window = window;
        this.viewport = group.viewport();
        this.widgets = widgets;
        this.machine = machine;
        attachedSize = window.getSize();
        attached = inventory;
        viewportPosition = viewport.getPos();
        viewportWidth = Math.max(GRID_WIDTH + viewport.getVerticalBarWidth(), sidebar - inventory.x);

        int[] slotIds = new int[widgets.length];
        for (int i = 0; i < slotIds.length; i++) slotIds[i] = widgets[i].getMcSlot().slotNumber;
        controller = new DetachedChestPanel(
            gui,
            machine,
            attached,
            2,
            2,
            0,
            2,
            auxiliary(),
            slotIds,
            PlayerPanelProfiles.key(
                "dynamicinventory:mui1/side-controls",
                gui.inventorySlots.getClass()
                    .getName(),
                gui.getClass()
                    .getName()));
        controller.attachedControl(control(inventory, sidebar, occupied));
        ((ContainerPanelAccess) gui).dynamicinventory$floating(controller);
        fitScrollbar();
    }

    private static SlotWidget[] slots(ModularGui gui, PlayerInventoryGroup group) {
        SlotWidget[] result = new SlotWidget[group.viewport()
            .getStorageSlots() + 9];
        List<Widget> children = new ArrayList<>(group.getChildren());
        children.addAll(
            group.viewport()
                .getChildren());
        for (Widget widget : children) {
            if (!(widget instanceof SlotWidget slot) || !(slot.getMcSlot() instanceof PlayerInventorySlot player))
                continue;
            int index = player.getSlotIndex();
            int id = player.slotNumber;
            if (index < 0 || index >= result.length
                || result[index] != null
                || id < 0
                || id >= gui.inventorySlots.inventorySlots.size()
                || gui.inventorySlots.getSlot(id) != player) return null;
            result[index] = slot;
        }
        for (SlotWidget widget : result) if (widget == null) return null;
        return result;
    }

    private static Rect bounds(Widget widget) {
        Pos2d pos = widget.getAbsolutePos();
        Size size = widget.getSize();
        return new Rect(pos.x, pos.y, size.width, size.height);
    }

    private Rect control(Rect inventory, int sidebar, List<Rect> occupied) {
        int right = machine.right() - 3;
        int x = sidebar + (right - sidebar - CONTROL_SIZE) / 2;
        int bottom = Math.min(gui.height - 3, machine.y + attachedSize.height - 3);
        for (int y = inventory.y; y + CONTROL_SIZE <= bottom; y++) {
            Rect candidate = new Rect(x, y, CONTROL_SIZE, CONTROL_SIZE);
            if (x >= inventory.x + viewportWidth && candidate.right() <= right
                && occupied.stream()
                    .noneMatch(candidate::intersects))
                return candidate;
        }
        return new Rect(
            Math.min(gui.width - CONTROL_SIZE, machine.right() + 3),
            Math.max(8, machine.y + 3),
            CONTROL_SIZE,
            CONTROL_SIZE);
    }

    private List<Rect> auxiliary() {
        List<Rect> result = new ArrayList<>();
        for (ModularWindow popup : gui.getContext()
            .getOpenWindows()) {
            if (popup == window) continue;
            Pos2d pos = popup.getPos();
            result.add(new Rect(pos.x, pos.y, popup.getSize().width, popup.getSize().height));
        }
        return result;
    }

    private void fitScrollbar() {
        Size size = viewport.getSize();
        viewport.setSizeSilent(new Size(viewportWidth, size.height));
        for (Widget child : viewport.getChildren()) {
            if (child instanceof ScrollBar) {
                child.setPosSilent(new Pos2d(viewportWidth - viewport.getVerticalBarWidth(), 0));
            }
        }
    }

    public void update() {
        controller.hostBounds(machine, attached, auxiliary());
        if (detached != controller.detached()) {
            if (controller.detached()) detach();
            else attach();
        }
        if (!detached) return;
        controller.updateDragFrame();
        controller.position();
        HotbarBankPanel.layout(gui);
        // Keep native hover and slot rendering in the same position as the shared panel layout.
        for (SlotWidget widget : widgets) {
            Pos2d parent = widget.getParent()
                .getAbsolutePos();
            var slot = widget.getMcSlot();
            int x = machine.x + slot.xDisplayPosition - 1;
            int y = machine.y + slot.yDisplayPosition - 1;
            Pos2d old = widget.getAbsolutePos();
            if (x != old.x || y != old.y) widget.setPosSilent(new Pos2d(x - parent.x, y - parent.y));
            if (widget instanceof PlayerInventorySlotWidget storage) storage.setViewportVisible(x >= 0 && y >= 0);
        }
        gui.getCursor()
            .updateHovered();
    }

    private void detach() {
        attachedScroll = viewport.getVerticalScrollOffset();
        viewport.setVerticalScrollOffset(0);
        viewport.setDetached(true);
        viewport.setPosSilent(new Pos2d(HIDDEN, viewportPosition.y));
        setWindowSize(new Size(machine.width, machine.height));
        detached = true;
    }

    public void attach() {
        if (!detached) return;
        viewport.setPosSilent(viewportPosition);
        int rowsHeight = viewport.getSize().height;
        for (int i = 0; i < widgets.length; i++) {
            SlotWidget widget = widgets[i];
            if (i < 9) widget.setPosSilent(new Pos2d(i * 18, rowsHeight + 4));
            else widget.setPosSilent(new Pos2d((i - 9) % 9 * 18, (i - 9) / 9 * 18));
        }
        viewport.onRebuild();
        viewport.setVerticalScrollOffset(attachedScroll);
        viewport.setDetached(false);
        fitScrollbar();
        for (SlotWidget widget : widgets) widget.onRebuild();
        setWindowSize(attachedSize);
        detached = false;
        gui.getCursor()
            .updateHovered();
    }

    private void setWindowSize(Size size) {
        ((Mui1WindowAccess) window).dynamicinventory$setDisplaySize(size);
        gui.setMainWindowArea(window.getPos(), size);
    }

    public void drawPanels() {
        if (!detached) return;
        controller.drawPanels(false);
        HotbarBankPanel.drawFramework(gui);
    }

    public void drawControls() {
        if (!PanelSettingsOverlay.isOpen(gui)) controller.drawControl();
    }

    public void drawSettings(int x, int y, float partialTicks) {
        if (PanelSettingsOverlay.isOpen(gui)) PanelSettingsOverlay.draw(gui, x, y, partialTicks);
    }
}
