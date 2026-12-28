package dev.gilbe.dynamicinventory.mixins.binnie;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import binnie.core.craftgui.geometry.IPoint;
import binnie.core.craftgui.minecraft.GuiCraftGUI;
import binnie.core.craftgui.minecraft.Window;
import binnie.core.craftgui.minecraft.control.ControlPlayerInventory;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.NativeContainerHooks;
import dev.gilbe.dynamicinventory.client.NativeInventoryPanel;
import dev.gilbe.dynamicinventory.compat.binnie.AcclimatiserContainer;

@Mixin(value = GuiCraftGUI.class, remap = false)
public abstract class AcclimatiserGuiMixin extends GuiContainer implements ContainerPanelAccess {

    @Shadow
    @Final
    private Window window;

    @Unique
    private boolean dynamicinventory$playerPress;

    protected AcclimatiserGuiMixin(Container container) {
        super(container);
    }

    @Inject(method = { "func_73866_w_", "initGui" }, at = @At("RETURN"))
    private void dynamicinventory$hideOldPlayerGrid(CallbackInfo ci) {
        if (!(inventorySlots instanceof AcclimatiserContainer) || InventoryUi.getBinding(inventorySlots) == null)
            return;
        for (var widget : window.getWidgets()) {
            if (!(widget instanceof ControlPlayerInventory)) continue;
            window.deleteChild(widget);
            break;
        }
    }

    @Inject(method = { "func_73863_a", "drawScreen" }, at = @At("HEAD"))
    private void dynamicinventory$beforeFrame(int x, int y, float ticks, CallbackInfo ci) {
        NativeInventoryPanel panel = dynamicinventory$panel();
        if (panel == null) return;
        ((NativeContainerHooks) this).dynamicinventory$beforeDraw(x, y);
        window.setPosition(new IPoint(panel.nativeHeaderLeft(), panel.nativeHeaderTop()));
    }

    @Redirect(
        method = { "func_73863_a", "drawScreen" },
        at = @At(value = "INVOKE", target = "Lbinnie/core/craftgui/minecraft/Window;setMousePosition(II)V"))
    private void dynamicinventory$prioritizePlayerPanel(Window root, int relativeX, int relativeY, int x, int y,
        float ticks) {
        NativeInventoryPanel panel = dynamicinventory$panel();
        if (panel != null && panel.isPlayerSection(x, y)) root.setMousePosition(-1, -1);
        else root.setMousePosition(relativeX, relativeY);
    }

    @Redirect(
        method = { "func_73863_a", "drawScreen" },
        at = @At(value = "INVOKE", target = "Lbinnie/core/craftgui/minecraft/Window;render()V"))
    private void dynamicinventory$drawWindow(Window root, int x, int y, float ticks) {
        NativeInventoryPanel panel = dynamicinventory$panel();
        if (panel == null) {
            root.render();
            return;
        }
        NativeContainerHooks hooks = (NativeContainerHooks) this;
        hooks.dynamicinventory$drawBackground(this, () -> {
            root.setPosition(new IPoint(guiLeft, guiTop));
            root.render();
        }, x, y);
        root.setPosition(new IPoint(panel.nativeHeaderLeft(), panel.nativeHeaderTop()));
        hooks.dynamicinventory$drawPlayerSlots(x, y);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(guiLeft, guiTop, 0);
            hooks.dynamicinventory$drawForeground(this, () -> {}, x, y);
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Inject(method = { "func_73863_a", "drawScreen" }, at = @At("RETURN"))
    private void dynamicinventory$playerTooltip(int x, int y, float ticks, CallbackInfo ci) {
        if (dynamicinventory$panel() == null || mc.thePlayer.inventory.getItemStack() != null) return;
        Slot slot = dynamicinventory$hoveredSlot();
        if (slot != null && slot.getHasStack()) renderToolTip(slot.getStack(), x, y);
    }

    @Inject(method = { "func_73864_a", "mouseClicked" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$playerClick(int x, int y, int button, CallbackInfo ci) {
        NativeInventoryPanel panel = dynamicinventory$panel();
        if (panel == null) return;
        if (panel.isPlayerSection(x, y)) {
            dynamicinventory$playerPress = true;
            super.mouseClicked(x, y, button);
            ci.cancel();
        } else if (((NativeContainerHooks) this).dynamicinventory$press(x, y, button)) ci.cancel();
    }

    @Inject(method = { "func_146286_b", "mouseMovedOrUp" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$playerRelease(int x, int y, int button, CallbackInfo ci) {
        if (dynamicinventory$panel() == null) return;
        if (dynamicinventory$playerPress) {
            if (button >= 0) dynamicinventory$playerPress = false;
            super.mouseMovedOrUp(x, y, button);
            ci.cancel();
        } else if (((NativeContainerHooks) this).dynamicinventory$releasePointer(x, y, button)) ci.cancel();
    }

    @Inject(method = { "func_73869_a", "keyTyped" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$playerKey(char character, int key, CallbackInfo ci) {
        if (dynamicinventory$panel() == null || dynamicinventory$hoveredSlot() == null) return;
        for (var hotbarKey : mc.gameSettings.keyBindsHotbar) {
            if (hotbarKey.getKeyCode() != key) continue;
            super.keyTyped(character, key);
            ci.cancel();
            return;
        }
        if (mc.gameSettings.keyBindDrop.getKeyCode() == key) {
            super.keyTyped(character, key);
            ci.cancel();
        }
    }

    @Inject(method = "getStackUnderMouse", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$stackUnderPlayerPointer(int x, int y, CallbackInfoReturnable<ItemStack> result) {
        NativeInventoryPanel panel = dynamicinventory$panel();
        if (panel == null || !panel.isPlayerSection(x, y)) return;
        Slot slot = dynamicinventory$slotAt(x, y);
        result.setReturnValue(slot == null || slot.inventory != mc.thePlayer.inventory ? null : slot.getStack());
    }
}
