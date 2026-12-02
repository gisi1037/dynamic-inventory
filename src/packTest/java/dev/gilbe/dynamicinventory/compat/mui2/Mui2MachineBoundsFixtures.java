package dev.gilbe.dynamicinventory.compat.mui2;

import java.util.Collections;

import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.widget.sizer.Area;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

public final class Mui2MachineBoundsFixtures {

    private Mui2MachineBoundsFixtures() {}

    public static void main(String[] args) {
        var panel = new ModularPanel("ore_factory");
        var inventory = new PlayerInventoryWidgetGroup(new InventoryScrollWidget(9, true, 216), 3);
        ListWidget<IWidget, ?> outputs = new ListWidget<>();
        var recipeRow = Flow.row();
        outputs.child(
            Flow.column()
                .child(recipeRow));
        var controls = Flow.row();
        panel.child(inventory)
            .child(outputs)
            .child(controls);

        set(panel.getArea(), 40, 360);
        set(inventory.getArea(), 224, 176);
        set(outputs.getArea(), 54, 94);
        set(controls.getArea(), 191, 20);
        for (int y : new int[] { -500, 65, 1200 }) {
            set(recipeRow.getArea(), y, 16);
            var bounds = Mui2DetachedPanels.machineBounds(panel, inventory, Collections.emptyList());
            if (bounds.bottom() != 218) throw new AssertionError("Clipped recipe rows changed machine panel height");
        }
        set(controls.getArea(), 233, 16);
        if (Mui2DetachedPanels.machineBounds(panel, inventory, Collections.emptyList())
            .bottom() != 254) throw new AssertionError("Visible native controls must still extend the panel");
        System.out.println("PASS clipped output rows preserve a compact machine panel and visible controls");
    }

    private static void set(Area area, int y, int height) {
        area.x = 80;
        area.y = y;
        area.width = 196;
        area.height = height;
    }
}
