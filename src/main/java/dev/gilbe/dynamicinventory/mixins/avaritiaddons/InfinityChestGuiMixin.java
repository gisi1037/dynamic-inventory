package dev.gilbe.dynamicinventory.mixins.avaritiaddons;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.gilbe.dynamicinventory.client.ClientGateAccess;
import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.NativeContainerHooks;
import dev.gilbe.dynamicinventory.client.SlotLockControls;

@Pseudo
@Mixin(targets = "wanion.avaritiaddons.block.chest.infinity.GuiInfinityChest", remap = false)
public abstract class InfinityChestGuiMixin extends GuiContainer implements ContainerPanelAccess {

    private static final String OWNER = "Lwanion/avaritiaddons/block/chest/infinity/GuiInfinityChest;";

    @Unique
    private int dynamicinventory$mouseX, dynamicinventory$mouseY;

    protected InfinityChestGuiMixin(net.minecraft.inventory.Container container) {
        super(container);
    }

    @Shadow
    private Slot getSlotAtPosition(int x, int y) {
        throw new AssertionError();
    }

    @Override
    public Slot dynamicinventory$slotAt(int x, int y) {
        return getSlotAtPosition(x, y);
    }

    @Override
    public Slot dynamicinventory$hoveredSlot() {
        return getSlotAtPosition(dynamicinventory$mouseX, dynamicinventory$mouseY);
    }

    @Unique
    private NativeContainerHooks dynamicinventory$hooks() {
        return (NativeContainerHooks) this;
    }

    @Inject(method = { "func_73863_a", "drawScreen" }, at = @At("HEAD"))
    private void dynamicinventory$beforeDraw(int x, int y, float ticks, CallbackInfo ci) {
        dynamicinventory$mouseX = x;
        dynamicinventory$mouseY = y;
        dynamicinventory$hooks().dynamicinventory$beforeDraw(x, y);
    }

    @WrapOperation(
        method = { "func_73863_a", "drawScreen" },
        at = { @At(value = "INVOKE", target = OWNER + "func_146976_a(FII)V"),
            @At(value = "INVOKE", target = OWNER + "drawGuiContainerBackgroundLayer(FII)V") })
    private void dynamicinventory$drawBackground(@Coerce GuiContainer gui, float ticks, int x, int y,
        Operation<Void> original) {
        dynamicinventory$hooks().dynamicinventory$drawBackground(gui, () -> original.call(gui, ticks, x, y), x, y);
    }

    @WrapOperation(
        method = { "func_73863_a", "drawScreen" },
        at = { @At(value = "INVOKE", target = OWNER + "func_146979_b(II)V"),
            @At(value = "INVOKE", target = OWNER + "drawGuiContainerForegroundLayer(II)V") })
    private void dynamicinventory$drawForeground(@Coerce GuiContainer gui, int x, int y, Operation<Void> original) {
        dynamicinventory$hooks().dynamicinventory$drawForeground(gui, () -> original.call(gui, x, y), x, y);
    }

    @Inject(method = "drawSlot", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$skipHiddenSlot(Slot slot, CallbackInfo ci) {
        if (!slot.func_111238_b()) ci.cancel();
    }

    @Inject(method = "drawSlot", at = @At("RETURN"))
    private void dynamicinventory$lockMark(Slot slot, CallbackInfo ci) {
        if (slot.func_111238_b()) SlotLockControls.draw(slot, slot.xDisplayPosition, slot.yDisplayPosition);
    }

    @Inject(method = "isMouseOverSlot", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$skipHiddenHit(Slot slot, int x, int y, CallbackInfoReturnable<Boolean> result) {
        if (!slot.func_111238_b()) result.setReturnValue(false);
    }

    @Inject(method = { "func_73864_a", "mouseClicked" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$press(int x, int y, int button, CallbackInfo ci) {
        if (dynamicinventory$hooks().dynamicinventory$press(x, y, button)) ci.cancel();
    }

    @Inject(method = { "func_146273_a", "mouseClickMove" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$drag(int x, int y, int button, long elapsed, CallbackInfo ci) {
        if (dynamicinventory$hooks().dynamicinventory$drag(x, y)) ci.cancel();
    }

    @Inject(method = { "func_146286_b", "mouseMovedOrUp" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$release(int x, int y, int button, CallbackInfo ci) {
        if (dynamicinventory$hooks().dynamicinventory$releasePointer(x, y, button)) ci.cancel();
    }

    // The native bounds check produces 0 or 1 between the height read and the initial slot ID of -1.
    @Group(name = "dynamicinventory$outsideBounds", min = 4, max = 4)
    @ModifyConstant(
        method = { "func_73864_a", "func_146286_b" },
        constant = { @Constant(intValue = 0), @Constant(intValue = 1) },
        slice = @Slice(
            from = @At(value = "FIELD", target = OWNER + "field_147000_g:I"),
            to = @At(value = "CONSTANT", args = "intValue=-1", ordinal = 0)),
        require = 0)
    private int dynamicinventory$outsideSrg(int original, int x, int y, int button) {
        return dynamicinventory$hooks().dynamicinventory$outside(original != 0, x, y) ? 1 : 0;
    }

    @Group(name = "dynamicinventory$outsideBounds", min = 4, max = 4)
    @ModifyConstant(
        method = { "mouseClicked", "mouseMovedOrUp" },
        constant = { @Constant(intValue = 0), @Constant(intValue = 1) },
        slice = @Slice(
            from = @At(value = "FIELD", target = OWNER + "ySize:I"),
            to = @At(value = "CONSTANT", args = "intValue=-1", ordinal = 0)),
        require = 0)
    private int dynamicinventory$outsideMcp(int original, int x, int y, int button) {
        return dynamicinventory$outsideSrg(original, x, y, button);
    }

    @Inject(method = { "func_146984_a", "handleMouseClick" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$beforeChestPacket(Slot slot, int id, int button, int mode, CallbackInfo ci) {
        if (dynamicinventory$panel() == null) return;
        ClientGateAccess access = (ClientGateAccess) mc.getNetHandler();
        if (access == null || !access.dynamicinventory$openingGate()
            .allowsInput(mc.thePlayer, inventorySlots.windowId)
            || dynamicinventory$hooks()
                .dynamicinventory$quickMove(slot, slot == null ? id : slot.slotNumber, button, mode))
            ci.cancel();
    }
}
