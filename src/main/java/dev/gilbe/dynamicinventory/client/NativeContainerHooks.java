package dev.gilbe.dynamicinventory.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;

/** Shared panel hooks for container screens that replace the vanilla drawing or mouse handlers. */
public interface NativeContainerHooks {

    void dynamicinventory$beforeDraw(int x, int y);

    void dynamicinventory$drawBackground(GuiContainer gui, Runnable draw, int x, int y);

    void dynamicinventory$drawForeground(GuiContainer gui, Runnable draw, int x, int y);

    void dynamicinventory$drawPlayerSlots(int x, int y);

    boolean dynamicinventory$press(int x, int y, int button);

    boolean dynamicinventory$drag(int x, int y);

    boolean dynamicinventory$releasePointer(int x, int y, int button);

    boolean dynamicinventory$outside(boolean original, int x, int y);

    boolean dynamicinventory$quickMove(Slot slot, int id, int button, int mode);
}
