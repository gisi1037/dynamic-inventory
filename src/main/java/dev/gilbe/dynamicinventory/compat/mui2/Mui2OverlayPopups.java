package dev.gilbe.dynamicinventory.compat.mui2;

import net.minecraft.client.gui.GuiScreen;

import com.cleanroommc.modularui.api.IMuiScreen;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;

/** Temporary GregTech dialogs share the native overlay layer above the inventory. */
public final class Mui2OverlayPopups {

    private Mui2OverlayPopups() {}

    static boolean isOverlay(boolean mainPanel, String name) {
        return !mainPanel && (name.equals("circuit_selector") || name.equals("manual_slots_panel")
            || name.startsWith("cover.machine_controller.")
            || name.startsWith("cover.wireless_controller.")
            || name.startsWith("cover.advanced_wireless_controller."));
    }

    static boolean isOverlay(ModularPanel panel) {
        return isOverlay(panel.isMainPanel(), panel.getName());
    }

    public static boolean covers(GuiScreen gui, int x, int y) {
        return gui instanceof IMuiScreen mui && covers(mui.getScreen(), x, y);
    }

    static boolean covers(ModularScreen screen, int x, int y) {
        for (ModularPanel panel : screen.getPanelManager()
            .getOpenPanels()) {
            if (isOverlay(panel) && panel.isEnabled()
                && panel.getArea()
                    .isInside(x, y))
                return true;
        }
        return false;
    }
}
