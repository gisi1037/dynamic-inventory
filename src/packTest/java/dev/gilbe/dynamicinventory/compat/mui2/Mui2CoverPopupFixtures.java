package dev.gilbe.dynamicinventory.compat.mui2;

public final class Mui2CoverPopupFixtures {

    private Mui2CoverPopupFixtures() {}

    public static void main(String[] args) {
        check(Mui2OverlayPopups.isOverlay(false, "circuit_selector"), "Overlay the native circuit dialog");
        check(
            Mui2OverlayPopups.isOverlay(false, "manual_slots_panel"),
            "Overlay the Crafting Input Bus and Buffer Item Storage popup");
        check(!Mui2OverlayPopups.isOverlay(true, "manual_slots_panel"), "Keep primary Item Storage panels in layout");
        for (String id : new String[] { "cover.machine_controller", "cover.wireless_controller",
            "cover.advanced_wireless_controller" }) {
            check(Mui2OverlayPopups.isOverlay(false, id + ".NORTH"), "Overlay the in-machine cover popup " + id);
            check(!Mui2OverlayPopups.isOverlay(true, id + ".NORTH"), "Leave the standalone cover screen alone " + id);
        }
        check(!Mui2OverlayPopups.isOverlay(true, "circuit_selector"), "Preserve the primary panel");
        check(
            !Mui2OverlayPopups.isOverlay(false, "cover.wireless_fluid_detector.NORTH"),
            "Other covers retain their layout");
        check(!Mui2OverlayPopups.isOverlay(false, "parametersPanel"), "Keep persistent panels in layout");
        check(
            Mui2OverlayPopups.isOverlay(false, "gt:splitter:rules_manager", false),
            "Layer the Nanopart Splitter popup over inventory");
        check(
            Mui2OverlayPopups.isOverlay(false, "unknown_machine_popup", false),
            "Layer new machine popups without listing their names");
        check(
            !Mui2OverlayPopups.isOverlay(true, "unknown_machine_popup", false),
            "Keep the main panel in layout even if it is discovered after startup");
        System.out
            .println("PASS circuit, Item Storage, and controller overlays, standalone covers, and other native panels");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
