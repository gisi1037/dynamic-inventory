package dev.gilbe.dynamicinventory.compat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * One launch identity for early offhand setup, runtime guards and the build's dependency pins.
 * This class uses only the JDK: early mixins call it before Forge or Minecraft classes are safe to load.
 * Daily profiles remain experimental until their separate runtime qualification passes.
 */
public enum IntegrationProfile {

    ISOLATED("isolated", "rc2", false, false),
    RC2_MUI2("rc2-mui2", "rc2", false, false),
    RC2_BACKHAND("rc2-backhand", "rc2", true, false),
    RC2("rc2-integration", "rc2", true, true),
    DAILY_2026_10_19("daily-2026-10-19", "daily-2026-10-19", true, true),
    DAILY_2026_10_27_803("daily-2026-10-27-803", "daily-2026-10-27-803", true, true),
    RELEASE_2_9_0("gtnh-2.9.0", "gtnh-2.9.0", true, true),
    RELEASE_2_9_1("gtnh-2.9.1", "gtnh-2.9.1", true, true),
    RELEASE_2_9_2("gtnh-2.9.2", "gtnh-2.9.2", true, true),
    DAILY_DEVELOPMENT("daily-development", "gtnh-2.9.2", true, true),
    DAILY_865("daily-865", "gtnh-2.9.2", true, true);

    private static final Properties PINS = loadPins();
    // Freeze once, before inventory classes load. Changing a system property mid-session
    // must not silently switch the canonical offhand/storage layout.
    private static final IntegrationProfile CURRENT = named(
        System.getProperty("dynamicinventory.profile", PINS.getProperty("default.profile", "isolated")));
    private final String name;
    private final String prefix;
    private final boolean backhand;
    private final boolean pack;

    IntegrationProfile(String name, String prefix, boolean backhand, boolean pack) {
        this.name = name;
        this.prefix = prefix;
        this.backhand = backhand;
        this.pack = pack;
    }

    public static IntegrationProfile selected() {
        return CURRENT;
    }

    public static IntegrationProfile named(String name) {
        for (IntegrationProfile profile : values()) if (profile.name.equals(name)) return profile;
        throw new IllegalArgumentException("Unknown Dynamic Inventory integration profile: " + name);
    }

    public String profileName() {
        return name;
    }

    public boolean usesBackhand() {
        return backhand;
    }

    public boolean usesPackAdapters() {
        return pack;
    }

    public boolean usesRelease29Adapters() {
        return this == RELEASE_2_9_0 || usesFluidAdapters();
    }

    public boolean usesFluidAdapters() {
        return this == RELEASE_2_9_1 || skipsUnreviewedIntegrations();
    }

    public boolean skipsUnreviewedIntegrations() {
        return this == RELEASE_2_9_2 || this == DAILY_DEVELOPMENT || this == DAILY_865;
    }

    public boolean usesRollingModContracts() {
        return this == DAILY_DEVELOPMENT || this == DAILY_865;
    }

    /** Keys are Maven project names, matching the shared Gradle pins. No version ranges. */
    public String version(String project) {
        String value = profilePin(project);
        if (value == null || value.trim()
            .isEmpty()) throw new IllegalStateException("Missing integration pin: " + prefix + "." + project);
        return value;
    }

    /** Optional native contracts share this table with the required profile bridges. */
    public static String reviewedVersion(String modId) {
        String key = "reviewed." + modId;
        String override = CURRENT.profilePin(key);
        return override == null ? pin(key) : override;
    }

    public static String alternateReviewedVersion(String modId) {
        return CURRENT.profilePin("reviewedAlternate." + modId);
    }

    private String profilePin(String key) {
        String override = this == DAILY_865 ? PINS.getProperty(name + "." + key) : null;
        return override == null ? PINS.getProperty(prefix + "." + key) : override;
    }

    private static String pin(String key) {
        String value = PINS.getProperty(key);
        if (value == null || value.trim()
            .isEmpty()) throw new IllegalStateException("Missing integration pin: " + key);
        return value;
    }

    public String packTarget() {
        return version("target");
    }

    private static Properties loadPins() {
        Properties pins = new Properties();
        try (InputStream input = IntegrationProfile.class.getResourceAsStream("/integration-profiles.properties")) {
            if (input == null) throw new IllegalStateException("Missing integration-profiles.properties");
            pins.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read exact integration pins", e);
        }
        return pins;
    }
}
