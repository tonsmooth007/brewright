package io.github.tonsmooth.config;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Enumeration of supported Playwright browser channels.
 * <p>
 * Each constant maps to the lowercase string value that Playwright's
 * {@code BrowserType.LaunchOptions#setChannel(String)} API expects.
 * </p>
 * <p>
 * The enum also exposes a {@link #resolve(String)} utility that validates an
 * arbitrary string against the known channels and gracefully falls back to
 * {@link #CHROME} when an unknown or {@code null} value is supplied.
 * </p>
 *
 * <p><b>Usage example:</b></p>
 * <pre>{@code
 * String channel = BrowserChannel.resolve(config.browserChannel());
 * launchOptions.setChannel(channel);
 * }</pre>
 *
 * @see PlaywrightConfig#browserChannel()
 */
public enum BrowserChannel {

    /** Google Chrome stable release channel. */
    CHROME("chrome"),

    /** Microsoft Edge stable release channel. */
    MSEDGE("msedge"),

    /** Mozilla Firefox stable release channel. */
    FIREFOX("firefox"),

    /** Apple WebKit / Safari channel. */
    WEBKIT("webkit");

    /** The lowercase string value passed to the Playwright launch API. */
    private final String value;

    /**
     * Pre-computed set of all valid channel string values, used for fast
     * O(1) membership testing in {@link #resolve(String)}.
     */
    private static final Set<String> VALID_VALUES = Arrays.stream(values())
            .map(BrowserChannel::getValue)
            .collect(Collectors.toSet());

    /**
     * Constructs a {@code BrowserChannel} with the given Playwright channel string.
     *
     * @param value the lowercase channel string recognised by Playwright
     */
    BrowserChannel(String value) {
        this.value = value;
    }

    /**
     * Returns the lowercase Playwright channel string for this constant.
     *
     * @return the channel string (e.g. {@code "chrome"}, {@code "msedge"})
     */
    public String getValue() {
        return value;
    }

    /**
     * Resolves a browser channel string to a valid Playwright channel value.
     * <p>
     * The comparison is case-insensitive and trims surrounding whitespace.
     * If {@code input} is {@code null} or does not match any known channel,
     * a warning is printed to standard output and {@code "chrome"} is returned
     * as the safe default.
     * </p>
     *
     * @param input the raw channel string read from configuration (may be {@code null})
     * @return a valid Playwright channel string; never {@code null}
     */
    public static String resolve(String input) {
        if (input != null && VALID_VALUES.contains(input.toLowerCase().trim())) {
            return input.toLowerCase().trim();
        }
        System.out.println("[PlaywrightConfig] Invalid browser.channel value: \""
                + input + "\". Valid values: " + VALID_VALUES + ". Falling back to \"chrome\".");
        return CHROME.getValue();
    }
}
