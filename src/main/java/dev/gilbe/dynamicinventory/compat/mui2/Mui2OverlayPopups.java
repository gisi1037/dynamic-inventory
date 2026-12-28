package dev.gilbe.dynamicinventory.compat.mui2;

import net.minecraft.client.gui.GuiScreen;

import com.cleanroommc.modularui.api.IMuiScreen;
import com.cleanroommc.modularui.screen.ModularPanel;

/** Machine dialogs live in the native overlay layer above the inventory. */
public final class Mui2OverlayPopups {

    private Mui2OverlayPopups() {}

    static boolean isOverlay(boolean mainPanel, String name) {
        return isOverlay(mainPanel, name, true);
    }

    static boolean isOverlay(boolean mainPanel, String name, boolean openedWithScreen) {
        return !mainPanel && (!openedWithScreen || name.equals("circuit_selector")
            || name.equals("manual_slots_panel")
            || name.startsWith("cover.machine_controller.")
            || name.startsWith("cover.wireless_controller.")
            || name.startsWith("cover.advanced_wireless_controller."));
    }

    static boolean contains(ModularPanel panel, int x, int y) {
        return panel.isEnabled() && panel.getArea()
            .isInside(x, y);
    }

    public static boolean covers(GuiScreen gui, int x, int y) {
        return gui instanceof IMuiScreen mui && mui.getScreen() instanceof Mui2PanelAccess access
            && access.dynamicinventory$detachedPanels()
                .popupCovers(mui.getScreen(), x, y);
    }
}
