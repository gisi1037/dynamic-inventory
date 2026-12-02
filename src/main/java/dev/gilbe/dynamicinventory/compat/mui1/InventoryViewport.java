package dev.gilbe.dynamicinventory.compat.mui1;

import com.gtnewhorizons.modularui.api.widget.Widget;
import com.gtnewhorizons.modularui.common.widget.Scrollable;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class InventoryViewport extends Scrollable {

    private final int storageSlots;
    private boolean updatingVisibility;
    private boolean detached;

    public InventoryViewport() {
        this(dev.gilbe.dynamicinventory.inventory.InventoryLayout.storageSlots());
    }

    public InventoryViewport(int storageSlots) {
        this.storageSlots = storageSlots;
    }

    public int getStorageSlots() {
        return storageSlots;
    }

    boolean isUpdatingVisibility() {
        return updatingVisibility;
    }

    void setDetached(boolean detached) {
        if (this.detached == detached) return;
        this.detached = detached;
        onFirstRebuild();
    }

    @Override
    public boolean childrenMustBeInBounds() {
        return !detached;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void drawChildren(float partialTicks) {
        if (!detached) {
            super.drawChildren(partialTicks);
            return;
        }
        for (Widget widget : getChildren())
            if (widget instanceof PlayerInventorySlotWidget && widget.getAbsolutePos().x >= 0)
                widget.drawInternal(partialTicks);
    }

    @Override
    public void setHorizontalScrollOffset(int offset) {
        updateVisibility(() -> super.setHorizontalScrollOffset(offset));
    }

    @Override
    public void setVerticalScrollOffset(int offset) {
        updateVisibility(() -> super.setVerticalScrollOffset(offset));
    }

    @Override
    public void onFirstRebuild() {
        if (!detached) updateVisibility(() -> super.onFirstRebuild());
    }

    @Override
    public void onRebuild() {
        super.onRebuild();
        // The native callback also synchronizes enabled slots to the server after a GUI-scale change.
        onFirstRebuild();
    }

    private void updateVisibility(Runnable update) {
        boolean previous = updatingVisibility;
        updatingVisibility = true;
        try {
            update.run();
        } finally {
            updatingVisibility = previous;
        }
    }
}
