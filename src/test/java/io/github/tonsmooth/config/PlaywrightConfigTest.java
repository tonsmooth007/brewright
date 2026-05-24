package io.github.tonsmooth.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PlaywrightConfig")
class PlaywrightConfigTest {

    /** Restore any system properties set during a test so they don't bleed into later ones. */
    private String savedTimeout;
    private String savedNavTimeout;
    private String savedEnableChannel;
    private String savedChannel;
    private String savedUrl;
    private String savedHeadless;
    private String savedSlowMo;
    private String savedMaximized;
    private String savedIgnoreHttpsErrors;
    private String savedArtifactsDir;
    private String savedScreenshotArtifacts;
    private String savedTraceArtifacts;
    private String savedReportName;
    private String savedReportFileName;

    @AfterEach
    void restoreSystemProperties() {
        restoreProperty("default.timeout", savedTimeout);
        restoreProperty("default.navigation.timeout", savedNavTimeout);
        restoreProperty("enable.channel", savedEnableChannel);
        restoreProperty("browser.channel", savedChannel);
        restoreProperty("application.url", savedUrl);
        restoreProperty("browser.headless", savedHeadless);
        restoreProperty("browser.slowMo", savedSlowMo);
        restoreProperty("browser.maximized", savedMaximized);
        restoreProperty("browser.ignoreHttpsErrors", savedIgnoreHttpsErrors);
        restoreProperty("artifacts.dir", savedArtifactsDir);
        restoreProperty("artifacts.screenshot.enabled", savedScreenshotArtifacts);
        restoreProperty("artifacts.trace.enabled", savedTraceArtifacts);
        restoreProperty("report.name", savedReportName);
        restoreProperty("report.file.name", savedReportFileName);
    }

    // ------------------------------------------------------------------ factory

    @Test
    @DisplayName("getInstance() returns a non-null config proxy")
    void getInstance_returnsNonNull() {
        assertNotNull(PlaywrightConfig.getInstance());
    }

    @Test
    @DisplayName("getInstance() returns a new (or equivalent) instance each time")
    void getInstance_isCallable_multipleTimesWithoutError() {
        PlaywrightConfig c1 = PlaywrightConfig.getInstance();
        PlaywrightConfig c2 = PlaywrightConfig.getInstance();
        // Both must be usable, even if they are different proxy objects
        assertNotNull(c1);
        assertNotNull(c2);
    }

    // ------------------------------------------------------------------ default values (from playwright.properties)

    @Test
    @DisplayName("defaultTimeout() has a positive default value")
    void defaultTimeout_defaultValue_isPositive() {
        double timeout = PlaywrightConfig.getInstance().defaultTimeout();
        assertTrue(timeout > 0, "defaultTimeout should be positive, was: " + timeout);
    }

    @Test
    @DisplayName("defaultNavigationTimeout() has a positive default value")
    void defaultNavigationTimeout_defaultValue_isPositive() {
        double navTimeout = PlaywrightConfig.getInstance().defaultNavigationTimeout();
        assertTrue(navTimeout > 0, "defaultNavigationTimeout should be positive, was: " + navTimeout);
    }

    @Test
    @DisplayName("browserChannel() returns a non-null, non-blank default")
    void browserChannel_defaultValue_isNonBlank() {
        String channel = PlaywrightConfig.getInstance().browserChannel();
        assertNotNull(channel);
        assertFalse(channel.isBlank(), "browserChannel should not be blank");
    }

    @Test
    @DisplayName("applicationUrl() returns a non-null, non-blank default")
    void applicationUrl_defaultValue_isNonBlank() {
        String url = PlaywrightConfig.getInstance().applicationUrl();
        assertNotNull(url);
        assertFalse(url.isBlank(), "applicationUrl should not be blank");
    }

    @Test
    @DisplayName("applicationUrl() default value starts with 'http'")
    void applicationUrl_defaultValue_startsWithHttp() {
        String url = PlaywrightConfig.getInstance().applicationUrl();
        assertTrue(url.startsWith("http"), "applicationUrl should start with 'http', was: " + url);
    }

    @Test
    @DisplayName("browser option defaults are usable")
    void browserOptions_defaultValues_areUsable() {
        PlaywrightConfig config = PlaywrightConfig.getInstance();

        assertFalse(config.browserHeadless(), "browserHeadless should default to false");
        assertTrue(config.channelEnabled(), "channelEnabled should default to true");
        assertTrue(config.browserSlowMo() >= 0, "browserSlowMo should be zero or positive");
        assertTrue(config.browserMaximized(), "browserMaximized should default to true");
        assertTrue(config.browserIgnoreHttpsErrors(), "browserIgnoreHttpsErrors should default to true");
    }

    @Test
    @DisplayName("artifact option defaults are usable")
    void artifactOptions_defaultValues_areUsable() {
        PlaywrightConfig config = PlaywrightConfig.getInstance();

        assertNotNull(config.artifactsDir());
        assertFalse(config.artifactsDir().isBlank(), "artifactsDir should not be blank");
        assertTrue(config.screenshotOnFailureEnabled(), "screenshots should default to enabled");
        assertTrue(config.traceOnFailureEnabled(), "traces should default to enabled");
        assertNotNull(config.reportName());
        assertFalse(config.reportName().isBlank(), "reportName should not be blank");
        assertNotNull(config.reportFileName());
        assertFalse(config.reportFileName().isBlank(), "reportFileName should not be blank");
    }

    // ------------------------------------------------------------------ system-property overrides

    @Test
    @DisplayName("defaultTimeout() reflects system property override")
    void defaultTimeout_systemPropertyOverride_returnsOverriddenValue() {
        savedTimeout = System.getProperty("default.timeout");
        System.setProperty("default.timeout", "12345");

        double timeout = PlaywrightConfig.getInstance().defaultTimeout();
        assertEquals(12345.0, timeout);
    }

    @Test
    @DisplayName("defaultNavigationTimeout() reflects system property override")
    void defaultNavigationTimeout_systemPropertyOverride_returnsOverriddenValue() {
        savedNavTimeout = System.getProperty("default.navigation.timeout");
        System.setProperty("default.navigation.timeout", "99000");

        double navTimeout = PlaywrightConfig.getInstance().defaultNavigationTimeout();
        assertEquals(99000.0, navTimeout);
    }

    @Test
    @DisplayName("channelEnabled() reflects system property override")
    void channelEnabled_systemPropertyOverride_returnsOverriddenValue() {
        savedEnableChannel = System.getProperty("enable.channel");
        System.setProperty("enable.channel", "false");

        boolean channelEnabled = PlaywrightConfig.getInstance().channelEnabled();
        assertFalse(channelEnabled);
    }

    @Test
    @DisplayName("browserChannel() reflects system property override")
    void browserChannel_systemPropertyOverride_returnsOverriddenValue() {
        savedChannel = System.getProperty("browser.channel");
        System.setProperty("browser.channel", "msedge");

        String channel = PlaywrightConfig.getInstance().browserChannel();
        assertEquals("msedge", channel);
    }

    @Test
    @DisplayName("applicationUrl() reflects system property override")
    void applicationUrl_systemPropertyOverride_returnsOverriddenValue() {
        savedUrl = System.getProperty("application.url");
        System.setProperty("application.url", "https://staging.example.com");

        String url = PlaywrightConfig.getInstance().applicationUrl();
        assertEquals("https://staging.example.com", url);
    }

    @Test
    @DisplayName("browser options reflect system property overrides")
    void browserOptions_systemPropertyOverride_returnsOverriddenValues() {
        savedHeadless = System.getProperty("browser.headless");
        savedSlowMo = System.getProperty("browser.slowMo");
        savedMaximized = System.getProperty("browser.maximized");
        savedIgnoreHttpsErrors = System.getProperty("browser.ignoreHttpsErrors");
        System.setProperty("browser.headless", "true");
        System.setProperty("browser.slowMo", "0");
        System.setProperty("browser.maximized", "false");
        System.setProperty("browser.ignoreHttpsErrors", "false");

        PlaywrightConfig config = PlaywrightConfig.getInstance();

        assertTrue(config.browserHeadless());
        assertEquals(0.0, config.browserSlowMo());
        assertFalse(config.browserMaximized());
        assertFalse(config.browserIgnoreHttpsErrors());
    }

    @Test
    @DisplayName("artifact options reflect system property overrides")
    void artifactOptions_systemPropertyOverride_returnsOverriddenValues() {
        savedArtifactsDir = System.getProperty("artifacts.dir");
        savedScreenshotArtifacts = System.getProperty("artifacts.screenshot.enabled");
        savedTraceArtifacts = System.getProperty("artifacts.trace.enabled");
        System.setProperty("artifacts.dir", "target/custom-artifacts");
        System.setProperty("artifacts.screenshot.enabled", "false");
        System.setProperty("artifacts.trace.enabled", "false");

        PlaywrightConfig config = PlaywrightConfig.getInstance();

        assertEquals("target/custom-artifacts", config.artifactsDir());
        assertFalse(config.screenshotOnFailureEnabled());
        assertFalse(config.traceOnFailureEnabled());
    }

    @Test
    @DisplayName("reportName() reflects system property override")
    void reportName_systemPropertyOverride_returnsOverriddenValue() {
        savedReportName = System.getProperty("report.name");
        System.setProperty("report.name", "Checkout Smoke Report");

        String reportName = PlaywrightConfig.getInstance().reportName();

        assertEquals("Checkout Smoke Report", reportName);
    }

    @Test
    @DisplayName("reportFileName() reflects system property override")
    void reportFileName_systemPropertyOverride_returnsOverriddenValue() {
        savedReportFileName = System.getProperty("report.file.name");
        System.setProperty("report.file.name", "checkout-smoke.html");

        String reportFileName = PlaywrightConfig.getInstance().reportFileName();

        assertEquals("checkout-smoke.html", reportFileName);
    }

    // ------------------------------------------------------------------ helper

    private void restoreProperty(String key, String savedValue) {
        if (savedValue == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, savedValue);
        }
    }
}
