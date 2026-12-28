package dev.gilbe.dynamicinventory.compat.ae2;

import java.util.List;

import net.minecraft.item.ItemStack;

/** Client hooks for the native Send to interface popup in the bundled AE2 terminal. */
public interface PatternTargetPopup {

    void dynamicinventory$patternTargetWidget(Widget widget);

    void dynamicinventory$drawPatternTargetPopup(int mouseX, int mouseY);

    boolean dynamicinventory$handlePatternTargetMouse();

    boolean dynamicinventory$patternTargetCovers(int x, int y);

    interface Widget {

        boolean isVisible();

        boolean contains(int x, int y);

        void draw(int x, int y);

        ItemStack hoveredSuffixIcon(int x, int y);

        List<String> getTooltip(int x, int y);

        boolean mouseClicked(int x, int y, int button);

        boolean mouseDragged(int y);

        void mouseReleased();

        boolean mouseWheel(int x, int y, int wheel);
    }
}
