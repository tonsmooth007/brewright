package io.github.tonsmooth.options;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.junit.Options;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BrewrightOptionsFactory")
class BrewrightOptionsFactoryTest {

    private final BrewrightOptionsFactory optionsFactory = new BrewrightOptionsFactory();
    private String savedEnableChannel;
    private String savedBrowserChannel;
    private String savedBrowserHeadless;

    @AfterEach
    void restoreSystemProperties() {
        restoreProperty("enable.channel", savedEnableChannel);
        restoreProperty("browser.channel", savedBrowserChannel);
        restoreProperty("browser.headless", savedBrowserHeadless);
    }

    // ------------------------------------------------------------------ getOptions()

    @Test
    @DisplayName("getOptions() returns a non-null Options instance")
    void getOptions_returnsNonNull() {
        Options options = optionsFactory.getOptions();
        assertNotNull(options);
    }

    @Test
    @DisplayName("getOptions() does not enable headless mode by default")
    void getOptions_headless_isNotEnabledByDefault() {
        Options options = optionsFactory.getOptions();
        assertFalse(Boolean.TRUE.equals(options.headless),
                "Browser should not be launched in headless mode by default");
    }

    @Test
    @DisplayName("getOptions() enables headless mode when browser.headless is true")
    void getOptions_headlessEnabled_setsHeadlessTrue() {
        savedBrowserHeadless = System.getProperty("browser.headless");
        System.setProperty("browser.headless", "true");

        Options options = optionsFactory.getOptions();

        assertEquals(Boolean.TRUE, options.headless);
    }

    @Test
    @DisplayName("getOptions() sets a non-null channel")
    void getOptions_channel_isNonNull() {
        Options options = optionsFactory.getOptions();
        assertNotNull(options.channel, "Browser channel must not be null");
        assertFalse(options.channel.isBlank(), "Browser channel must not be blank");
    }

    @Test
    @DisplayName("getOptions() applies configured channel when enable.channel is true")
    void getOptions_channelEnabled_appliesConfiguredChannel() {
        savedEnableChannel = System.getProperty("enable.channel");
        savedBrowserChannel = System.getProperty("browser.channel");
        System.setProperty("enable.channel", "true");
        System.setProperty("browser.channel", "msedge");

        Options options = optionsFactory.getOptions();

        assertEquals("msedge", options.channel);
    }

    @Test
    @DisplayName("getOptions() leaves channel unset when enable.channel is false")
    void getOptions_channelDisabled_channelIsNull() {
        savedEnableChannel = System.getProperty("enable.channel");
        System.setProperty("enable.channel", "false");

        Options options = optionsFactory.getOptions();

        assertNull(options.channel, "Browser channel should be unset when enable.channel=false");
    }

    @Test
    @DisplayName("getOptions() ignores browser.channel when enable.channel is false")
    void getOptions_channelDisabled_ignoresBrowserChannel() {
        savedEnableChannel = System.getProperty("enable.channel");
        savedBrowserChannel = System.getProperty("browser.channel");
        System.setProperty("enable.channel", "false");
        System.setProperty("browser.channel", "msedge");

        Options options = optionsFactory.getOptions();

        assertNull(options.channel, "Browser channel should stay unset even when browser.channel is configured");
    }

    @Test
    @DisplayName("getOptions() ignoreHTTPSErrors is true")
    void getOptions_ignoreHTTPSErrors_isTrue() {
        Options options = optionsFactory.getOptions();
        assertTrue(options.ignoreHTTPSErrors,
                "HTTPS errors should be ignored for test environments");
    }

    @Test
    @DisplayName("getOptions() sets context options with no explicit viewport (null / empty)")
    void getOptions_contextOptions_viewportIsNull() {
        Options options = optionsFactory.getOptions();
        assertNotNull(options.contextOptions, "contextOptions must not be null");
        // Playwright represents a null viewport as Optional.empty() in newer API versions
        boolean isNullViewport =
                options.contextOptions.viewportSize == null
                || (options.contextOptions.viewportSize instanceof java.util.Optional<?> opt
                    && opt.isEmpty());
        assertTrue(isNullViewport, "Viewport should be null/empty (browser-native size)");
    }

    @Test
    @DisplayName("getOptions() sets launch options with slow motion and --start-maximized arg")
    void getOptions_launchOptions_slowMotionAndMaximizedArg() {
        Options options = optionsFactory.getOptions();
        BrowserType.LaunchOptions launchOptions = options.launchOptions;
        assertNotNull(launchOptions, "launchOptions must not be null");
        assertNotNull(launchOptions.slowMo, "slowMo should be set");
        assertTrue(launchOptions.slowMo > 0, "slowMo should be positive");
        assertNotNull(launchOptions.args, "args should not be null");
        assertTrue(launchOptions.args.contains("--start-maximized"),
                "Launch args should contain '--start-maximized'");
    }

    @Test
    @DisplayName("getOptions() is idempotent — two calls return consistently configured Options")
    void getOptions_isIdempotent() {
        Options first = optionsFactory.getOptions();
        Options second = optionsFactory.getOptions();

        assertEquals(first.channel, second.channel);
        assertEquals(first.headless, second.headless);
        assertEquals(first.ignoreHTTPSErrors, second.ignoreHTTPSErrors);
    }

    @Test
    @DisplayName("BrewrightOptionsFactory implements OptionsFactory")
    void brewrightOptionsFactory_implementsOptionsFactory() {
        assertInstanceOf(com.microsoft.playwright.junit.OptionsFactory.class, optionsFactory);
    }

    private void restoreProperty(String key, String savedValue) {
        if (savedValue == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, savedValue);
        }
    }
}
