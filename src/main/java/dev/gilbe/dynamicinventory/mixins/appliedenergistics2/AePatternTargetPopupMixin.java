package dev.gilbe.dynamicinventory.mixins.appliedenergistics2;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.client.gui.implementations.GuiPatternTerm;
import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.NativeInventoryPanel;
import dev.gilbe.dynamicinventory.compat.ae2.PatternTargetPopup;

@Mixin(value = GuiPatternTerm.class, remap = false)
public abstract class AePatternTargetPopupMixin implements PatternTargetPopup {

    @Unique
    private Widget dynamicinventory$targetWidget;

    @Unique
    private int dynamicinventory$popupLeft, dynamicinventory$popupTop, dynamicinventory$popupButtons;

    @Override
    public void dynamicinventory$patternTargetWidget(Widget widget) {
        dynamicinventory$targetWidget = widget;
    }

    @Inject(
        method = "drawTargetPanel",
        at = @At(value = "INVOKE", target = "Lappeng/client/gui/widgets/GuiPatternTargetPanel;draw(II)V"),
        cancellable = true)
    private void dynamicinventory$deferPopup(CallbackInfo ci) {
        // Layout has just run with the native terminal bounds, even when the outer container was moved.
        ContainerPanelAccess access = (ContainerPanelAccess) this;
        dynamicinventory$popupLeft = access.dynamicinventory$left();
        dynamicinventory$popupTop = access.dynamicinventory$top();
        ci.cancel();
    }

    @Override
    public void dynamicinventory$drawPatternTargetPopup(int mouseX, int mouseY) {
        Widget widget = dynamicinventory$targetWidget;
        if (widget == null || !widget.isVisible()) return;
        int x = mouseX - dynamicinventory$popupLeft;
        int y = mouseY - dynamicinventory$popupTop;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(dynamicinventory$popupLeft, dynamicinventory$popupTop, 300);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            widget.draw(x, y);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
        if (!widget.contains(x, y)) return;
        ContainerPanelAccess access = (ContainerPanelAccess) this;
        ItemStack icon = widget.hoveredSuffixIcon(x, y);
        if (icon != null) {
            access.dynamicinventory$itemTooltip(icon, mouseX, mouseY);
        } else {
            List<String> tooltip = widget.getTooltip(x, y);
            if (tooltip != null) access.dynamicinventory$textTooltip(tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean dynamicinventory$patternTargetCovers(int x, int y) {
        return dynamicinventory$targetWidget != null
            && dynamicinventory$targetWidget.contains(x - dynamicinventory$popupLeft, y - dynamicinventory$popupTop);
    }

    @Override
    public boolean dynamicinventory$handlePatternTargetMouse() {
        Widget widget = dynamicinventory$targetWidget;
        if (widget == null) return false;
        GuiScreen screen = (GuiScreen) (Object) this;
        Minecraft mc = Minecraft.getMinecraft();
        int x = Mouse.getEventX() * screen.width / mc.displayWidth - dynamicinventory$popupLeft;
        int y = screen.height - Mouse.getEventY() * screen.height / mc.displayHeight - 1 - dynamicinventory$popupTop;
        int button = Mouse.getEventButton();
        if (button >= 0) {
            int mask = 1 << button;
            if (Mouse.getEventButtonState()) {
                if (!widget.mouseClicked(x, y, button)) return false;
                dynamicinventory$popupButtons |= mask;
                return true;
            }
            if ((dynamicinventory$popupButtons & mask) == 0) return false;
            dynamicinventory$popupButtons &= ~mask;
            if (button == 0) widget.mouseReleased();
            return true;
        }
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) return widget.mouseWheel(x, y, NativeInventoryPanel.wheelSteps(wheel));
        return (dynamicinventory$popupButtons & 1) != 0 && widget.mouseDragged(y);
    }
}
