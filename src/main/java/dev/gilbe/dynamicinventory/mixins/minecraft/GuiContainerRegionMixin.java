package dev.gilbe.dynamicinventory.mixins.minecraft;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.inventory.Slot;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.gilbe.dynamicinventory.client.AePinnedPanel;
import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.DetachedChestPanel;
import dev.gilbe.dynamicinventory.client.FluidSlotsView;
import dev.gilbe.dynamicinventory.client.NativeContainerHooks;
import dev.gilbe.dynamicinventory.client.NativeInventoryPanel;
import dev.gilbe.dynamicinventory.client.SlotLockControls;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.compat.ae2.PatternTargetPopup;
import dev.gilbe.dynamicinventory.compat.enderio.ConduitLayout;
import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;

@Mixin(GuiContainer.class)
public abstract class GuiContainerRegionMixin extends GuiScreen implements ContainerPanelAccess, NativeContainerHooks {

    @Shadow
    protected int xSize;
    @Shadow
    protected int ySize;
    @Shadow
    protected int guiLeft;
    @Shadow
    protected int guiTop;

    @Shadow
    protected boolean field_147007_t;

    @Shadow
    private net.minecraft.inventory.Slot theSlot;

    @Shadow
    private net.minecraft.inventory.Slot getSlotAtPosition(int x, int y) {
        throw new AssertionError();
    }

    @Shadow
    private void func_146977_a(Slot slot) {
        throw new AssertionError();
    }

    @Override
    public void dynamicinventory$drawPlayerSlots(int x, int y) {
        GuiContainer gui = (GuiContainer) (Object) this;
        ContainerInventoryRegion region = ContainerInventoryRegion.of(gui.inventorySlots);
        theSlot = dynamicinventory$panel.isPlayerSection(x, y) ? getSlotAtPosition(x, y) : null;
        if (theSlot != null && theSlot.inventory != region.inventory) theSlot = null;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(guiLeft, guiTop, 0);
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            for (int i = 0; i < region.getOrdinarySlotCount(); i++) {
                Slot slot = gui.inventorySlots.getSlot(region.id(i));
                if (slot.func_111238_b() && slot.xDisplayPosition >= -guiLeft && slot.yDisplayPosition >= -guiTop)
                    func_146977_a(slot);
            }
            if (theSlot != null) {
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                int left = theSlot.xDisplayPosition, top = theSlot.yDisplayPosition;
                drawGradientRect(left, top, left + 16, top + 16, 0x80FFFFFF, 0x80FFFFFF);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    @Inject(method = "isMouseOverSlot", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$excludeSlotsUnderPatternPopup(Slot slot, int x, int y,
        CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof PatternTargetPopup popup && popup.dynamicinventory$patternTargetCovers(x, y))
            cir.setReturnValue(false);
    }

    @Override
    public boolean dynamicinventory$draggingItems() {
        return field_147007_t;
    }

    @Override
    public net.minecraft.inventory.Slot dynamicinventory$hoveredSlot() {
        return theSlot;
    }

    @Override
    public net.minecraft.inventory.Slot dynamicinventory$slotAt(int x, int y) {
        return getSlotAtPosition(x, y);
    }

    @Override
    public void dynamicinventory$itemTooltip(net.minecraft.item.ItemStack stack, int x, int y) {
        renderToolTip(stack, x, y);
    }

    @Override
    public void dynamicinventory$textTooltip(java.util.List<String> text, int x, int y) {
        drawHoveringText(text, x, y, fontRendererObj);
    }

    @Shadow
    protected abstract void drawGuiContainerBackgroundLayer(float ticks, int x, int y);

    @Shadow
    protected abstract void drawGuiContainerForegroundLayer(int x, int y);

    @Unique
    private NativeInventoryPanel dynamicinventory$panel;

    @Unique
    private DetachedChestPanel dynamicinventory$floating;

    @Override
    public DetachedChestPanel dynamicinventory$floating() {
        return dynamicinventory$floating;
    }

    @Override
    public void dynamicinventory$floating(DetachedChestPanel panel) {
        dynamicinventory$floating = panel;
    }

    @Override
    public java.util.List<net.minecraft.client.gui.GuiButton> dynamicinventory$buttons() {
        return buttonList;
    }

    @Override
    public NativeInventoryPanel dynamicinventory$panel() {
        return dynamicinventory$panel;
    }

    @Override
    public void dynamicinventory$panel(NativeInventoryPanel panel) {
        dynamicinventory$panel = panel;
    }

    @Override
    public int dynamicinventory$width() {
        return xSize;
    }

    @Override
    public int dynamicinventory$height() {
        return ySize;
    }

    @Override
    public int dynamicinventory$left() {
        return guiLeft;
    }

    @Override
    public int dynamicinventory$top() {
        return guiTop;
    }

    @Override
    public void dynamicinventory$bounds(int w, int h, int x, int y) {
        xSize = w;
        ySize = h;
        guiLeft = x;
        guiTop = y;
    }

    @Inject(method = "drawScreen", at = @At("HEAD"))
    private void dynamicinventory$dragFrame(int x, int y, float ticks, CallbackInfo ci) {
        dynamicinventory$beforeDraw(x, y);
    }

    @Override
    public void dynamicinventory$beforeDraw(int x, int y) {
        if (this instanceof ConduitLayout conduit) conduit.dynamicinventory$refreshFilters();
        if (dynamicinventory$panel != null) {
            dynamicinventory$panel.updateModeOrigin();
            dynamicinventory$panel.updateAeDragFrame(x, y);
        }
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        if (floating != null) floating.updateDragFrame();
    }

    @Redirect(
        method = "drawScreen",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGuiContainerBackgroundLayer(FII)V"))
    private void dynamicinventory$background(GuiContainer gui, float ticks, int x, int y) {
        dynamicinventory$drawBackground(gui, () -> drawGuiContainerBackgroundLayer(ticks, x, y), x, y);
    }

    @Override
    public void dynamicinventory$drawBackground(GuiContainer gui, Runnable draw, int x, int y) {
        if (dynamicinventory$panel == null) draw.run();
        else dynamicinventory$panel.background(draw);
        dev.gilbe.dynamicinventory.client.HotbarBankPanel.draw(gui);
        FluidSlotsView.drawPanel(gui, x, y);
    }

    @Redirect(
        method = "drawScreen",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGuiContainerForegroundLayer(II)V"))
    private void dynamicinventory$foreground(GuiContainer gui, int x, int y) {
        dynamicinventory$drawForeground(gui, () -> drawGuiContainerForegroundLayer(x, y), x, y);
    }

    @Override
    public void dynamicinventory$drawForeground(GuiContainer gui, Runnable draw, int x, int y) {
        if (dynamicinventory$panel == null) draw.run();
        else dynamicinventory$panel.foreground(draw, x, y);
        if (PackCompatibility.aePinnedPanel()) {
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(-guiLeft, -guiTop, 0);
                AePinnedPanel.draw(gui, x, y);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$bar(int x, int y, int button, CallbackInfo ci) {
        if (dynamicinventory$press(x, y, button)) ci.cancel();
    }

    @Override
    public boolean dynamicinventory$press(int x, int y, int button) {
        if (FluidSlotsView.pointer(this, x, y, button, true)) {
            return true;
        }
        SlotLockControls.beginClick();
        if (SlotLockControls.isToggle(button) && SlotLockControls.toggle(dynamicinventory$slotAt(x, y), button)) {
            return true;
        }
        if (dynamicinventory$panel != null && dynamicinventory$panel.pointerAePanels(x, y, button, true)) {
            return true;
        }
        if (dev.gilbe.dynamicinventory.client.HotbarBankPanel
            .pointer((GuiContainer) (Object) this, x, y, button, true)) {
            return true;
        }
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        if (floating != null && floating.pointer(x, y, button, true)) {
            return true;
        }
        return dynamicinventory$panel != null && dynamicinventory$panel.scrollbar(x, y);
    }

    @Inject(method = "func_146977_a", at = @At("RETURN"))
    private void dynamicinventory$lockMark(net.minecraft.inventory.Slot slot, CallbackInfo ci) {
        if (slot.func_111238_b()) SlotLockControls.draw(slot, slot.xDisplayPosition, slot.yDisplayPosition);
    }

    @Inject(method = "handleMouseClick", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$panelQuickMove(net.minecraft.inventory.Slot slot, int id, int button, int mode,
        CallbackInfo ci) {
        if (dynamicinventory$quickMove(slot, id, button, mode)) ci.cancel();
    }

    @Override
    public boolean dynamicinventory$quickMove(net.minecraft.inventory.Slot slot, int id, int button, int mode) {
        if (mode != 1 || (button != 0 && button != 1)) return false;
        if (FluidSlotsView.shiftClick(this, slot, button)) return true;
        if (PackCompatibility.aePinnedPanel() && AePinnedPanel.depositMatching(this, id)) return true;
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        return floating != null && floating.quickMoveToMain(id);
    }

    @Inject(method = "mouseClickMove", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$move(int x, int y, int button, long elapsed, CallbackInfo ci) {
        if (dynamicinventory$drag(x, y)) ci.cancel();
    }

    @Override
    public boolean dynamicinventory$drag(int x, int y) {
        if (FluidSlotsView.pointer(this, x, y, -1, false)) {
            return true;
        }
        if (dynamicinventory$panel != null && dynamicinventory$panel.pointerAePanels(x, y, -1, false)) {
            return true;
        }
        if (dev.gilbe.dynamicinventory.client.HotbarBankPanel.pointer((GuiContainer) (Object) this, x, y, -1, false)) {
            return true;
        }
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        return floating != null && floating.pointer(x, y, -1, false);
    }

    @Inject(method = "mouseMovedOrUp", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$release(int x, int y, int button, CallbackInfo ci) {
        if (dynamicinventory$releasePointer(x, y, button)) ci.cancel();
    }

    @Override
    public boolean dynamicinventory$releasePointer(int x, int y, int button) {
        if (FluidSlotsView.pointer(this, x, y, button, false)) {
            return true;
        }
        if (SlotLockControls.finishToggle(this, button)) {
            return true;
        }
        if (dynamicinventory$panel != null && dynamicinventory$panel.pointerAePanels(x, y, button, false)) {
            return true;
        }
        if (dev.gilbe.dynamicinventory.client.HotbarBankPanel
            .pointer((GuiContainer) (Object) this, x, y, button, false)) {
            return true;
        }
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        return floating != null && floating.pointer(x, y, button, false);
    }

    // Reviewed vanilla locals: outside flag after guiLeft/guiTop in press and release respectively.
    @ModifyVariable(method = "mouseClicked", at = @At("STORE"), index = 10, require = 1, allow = 1)
    private boolean dynamicinventory$outsidePress(boolean original, int x, int y, int button) {
        return dynamicinventory$outside(original, x, y);
    }

    @ModifyVariable(method = "mouseMovedOrUp", at = @At("STORE"), index = 7, require = 1, allow = 1)
    private boolean dynamicinventory$outsideRelease(boolean original, int x, int y, int button) {
        return dynamicinventory$outside(original, x, y);
    }

    @Override
    public boolean dynamicinventory$outside(boolean original, int x, int y) {
        var fluids = FluidSlotsView.bounds(this);
        if (fluids != null && fluids.contains(x, y)) return false;
        dev.gilbe.dynamicinventory.client.InventoryPanelLayout.Rect hotbars = dev.gilbe.dynamicinventory.client.HotbarBankPanel
            .bounds((GuiContainer) (Object) this);
        if (hotbars != null && hotbars.contains(x, y)) return false;
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        return floating != null && floating.detached() ? !floating.inside(x, y) : original;
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$page(char character, int key, CallbackInfo ci) {
        DetachedChestPanel floating = DetachedChestPanel.of(this);
        if (key == Keyboard.KEY_ESCAPE && (dynamicinventory$panel != null && dynamicinventory$panel.cancelAeDrag()
            || floating != null && floating.cancel())) {
            ci.cancel();
            return;
        }
        if (dynamicinventory$panel != null && (key == Keyboard.KEY_PRIOR || key == Keyboard.KEY_NEXT)) {
            dynamicinventory$panel.scroll(key == Keyboard.KEY_NEXT ? 1 : -1);
            ci.cancel();
        }
    }
}
