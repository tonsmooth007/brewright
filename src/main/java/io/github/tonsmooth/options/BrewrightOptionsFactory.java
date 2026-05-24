package io.github.tonsmooth.options;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.junit.Options;
import com.microsoft.playwright.junit.OptionsFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.tonsmooth.config.BrowserChannel;
import io.github.tonsmooth.config.PlaywrightConfig;

import java.util.List;

/**
 * Brewright Playwright {@link OptionsFactory} that builds launch options from the project's
 * typed configuration ({@link PlaywrightConfig}).
 *
 * <p>This class is referenced by the {@code @UsePlaywright} annotation on test classes
 * or the JUnit 5 Playwright extension, and is responsible for configuring:</p>
 * <ul>
 *   <li><b>Headless mode</b> – controlled by {@code browser.headless}.</li>
 *   <li><b>Browser channel</b> – enabled by {@code enable.channel} and resolved from {@code playwright.properties} via
 *       {@link BrowserChannel#resolve(String)}, with a safe fallback to {@code "chrome"}.</li>
 *   <li><b>Viewport</b> – set to {@code null} so the browser uses its native maximised size.</li>
 *   <li><b>Slow motion</b> – controlled by {@code browser.slowMo}.</li>
 *   <li><b>Window maximised</b> – controlled by {@code browser.maximized}.</li>
 *   <li><b>HTTPS errors</b> – controlled by {@code browser.ignoreHttpsErrors}.</li>
 * </ul>
 *
 * <p>A fresh {@link PlaywrightConfig} proxy is requested for each {@link #getOptions()} call
 * so runtime system property overrides are reflected when options are built.</p>
 *
 * @see PlaywrightConfig
 * @see BrowserChannel
 */
public class BrewrightOptionsFactory implements OptionsFactory {

    private static final Logger log = LoggerFactory.getLogger(BrewrightOptionsFactory.class);

    /**
     * Builds and returns the {@link Options} object that the Playwright JUnit extension
     * uses to create the browser and browser context for every test.
     *
     * <p>The returned options configure:</p>
     * <ol>
     *   <li>Headless execution from {@code browser.headless}</li>
     *   <li>Browser channel resolved from configuration when {@code enable.channel=true}</li>
     *   <li>Null viewport (browser-native size)</li>
     *   <li>Slow motion and maximized window behavior from configuration</li>
     *   <li>HTTPS error behavior from configuration</li>
     * </ol>
     *
     * @return fully configured {@link Options}; never {@code null}
     */
    @Override
    public Options getOptions() {
        var config = PlaywrightConfig.getInstance();
        boolean channelEnabled = config.channelEnabled();
        String resolvedChannel = channelEnabled ? BrowserChannel.resolve(config.browserChannel()) : null;
        boolean headless = config.browserHeadless();
        double slowMo = Math.max(0, config.browserSlowMo());
        boolean maximized = config.browserMaximized();
        boolean ignoreHttpsErrors = config.browserIgnoreHttpsErrors();

        log.info("Initialising Playwright browser — channel: [{}], channelEnabled: [{}], headless: [{}], slowMo: [{}ms]",
                resolvedChannel, channelEnabled, headless, (long) slowMo);
        log.debug("Base URL configured: {}", config.applicationUrl());
        log.debug("Default timeout: {}ms | Navigation timeout: {}ms",
                (long) config.defaultTimeout(), (long) config.defaultNavigationTimeout());

        var options = new Options();

        options.setHeadless(headless);

        options.setBaseUrl(config.applicationUrl());

        if (maximized) {
            options.setContextOptions(new Browser.NewContextOptions().setViewportSize(null));
            options.setLaunchOptions(new BrowserType.LaunchOptions().setSlowMo(slowMo).setArgs(List.of("--start-maximized")));
        }

        if (ignoreHttpsErrors) {
            options.setIgnoreHTTPSErrors(true);
        }

        if (channelEnabled) {
            options.setChannel(resolvedChannel);
        }

        return options;
    }
}
