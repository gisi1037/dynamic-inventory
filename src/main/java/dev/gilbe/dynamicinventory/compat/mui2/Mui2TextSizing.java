package dev.gilbe.dynamicinventory.compat.mui2;

import java.util.LinkedHashSet;
import java.util.Set;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.widget.WidgetTree;
import com.cleanroommc.modularui.widget.sizer.ResizeNode;
import com.cleanroommc.modularui.widget.sizer.StandardResizer;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.IExpander;

/** A wrapped label's natural height depends on the width its layout actually gives it. */
public final class Mui2TextSizing {

    private Mui2TextSizing() {}

    public static void prepareFrame(ModularScreen screen) {
        Set<ResizeNode> layouts = new LinkedHashSet<>();
        for (ModularPanel panel : screen.getPanelManager()
            .getOpenPanels()) sampleText(panel, layouts);
        // Sample every label before resizing so siblings in the same list are measured together.
        for (ResizeNode layout : layouts) WidgetTree.resizeInternal(layout, false);
    }

    private static void sampleText(IWidget widget, Set<ResizeNode> layouts) {
        if (!widget.isValid() || !widget.isEnabled()) return;
        // Subclasses can implement their own drawing and text-change callbacks.
        if (widget.getClass() == TextWidget.class && ((Mui2TextFrameAccess) widget).dynamicinventory$sampleText()) {
            ResizeNode layout = widget.resizer();
            // Match WidgetTree.resizeInternal's choice of the layout responsible for this widget.
            for (ResizeNode parent = layout.getParent(); parent != null
                && (parent.dependsOnChildren() || parent.isLayout()); parent = layout.getParent()) {
                layout = parent;
            }
            layouts.add(layout);
        }
        for (IWidget child : widget.getChildren()) sampleText(child, layouts);
    }

    public static boolean awaitingWidth(StandardResizer resizer) {
        return !resizer.isWidthCalculated()
            && (resizer.widthDependsOnParent() || resizer.hasStartPos(GuiAxis.X) && resizer.hasEndPos(GuiAxis.X)
                || resizer.isExpanded() && resizer.getParent() instanceof IExpander expander
                    && expander.getExpandAxis()
                        .isHorizontal());
    }
}
