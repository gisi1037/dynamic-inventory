package dev.gilbe.dynamicinventory.client;

import java.nio.file.Files;

public final class ResourcePanelVisibilityFixtures {

    private ResourcePanelVisibilityFixtures() {}

    public static void main(String[] args) throws Exception {
        var file = Files.createTempDirectory("panel-visibility")
            .resolve("player-panels.json")
            .toFile();
        String player = PlayerPanelProfiles.key("dynamicinventory:player", "test.Player", "test.PlayerGui");
        String terminal = PlayerPanelProfiles.key("dynamicinventory:ae2", "test.Terminal", "test.TerminalGui");
        PlayerPanelProfiles.initialize(file);
        InventoryViewSettings.fluidPanelVisible = true;
        check(player, false, true);
        PlayerPanelProfiles.setGlobal(PlayerPanelProfile.DEFAULT.resources(true, true));
        PlayerPanelProfiles.save(
            terminal,
            PlayerPanelProfiles.resolve(terminal)
                .resources(false, false));
        PlayerPanelProfiles.initialize(file);
        check(player, true, true);
        check(terminal, false, false);
        var changed = PlayerPanelProfiles.resolve(terminal)
            .resources(false, true)
            .detached(true)
            .withBounds(200, 120, 1000, 8000)
            .withAppearance(1, 2, 1, 1)
            .visible(true)
            .withMinimumMargin(7);
        PlayerPanelProfiles.save(terminal, changed);
        PlayerPanelProfiles.initialize(file);
        check(terminal, false, true);
        PlayerPanelProfiles.applyGlobalPanels(PlayerPanelSet.DEFAULT, player, changed.resources(true, false));
        check(player, true, false);
        check(terminal, false, true);
        PlayerPanelProfiles.inherit(terminal);
        PlayerPanelProfiles.initialize(file);
        check(terminal, true, false);
        System.out.println("PASS independent Pins and Fluids settings, reload, global promotion and reset");
    }

    private static void check(String key, boolean pins, boolean fluids) {
        var profile = PlayerPanelProfiles.resolve(key);
        if (profile.pinsVisible() != pins || profile.fluidsVisible() != fluids) throw new AssertionError(key);
    }
}
