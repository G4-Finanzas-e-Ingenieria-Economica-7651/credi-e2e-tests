package com.credi.e2e.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Central configuration for Credi Selenium 4 E2E test execution.
 *
 * <p>Reads environment variables {@code E2E_BASE_URL}, {@code E2E_API_URL}, and {@code E2E_HEADLESS}
 * with system property fallbacks and deterministic local defaults.</p>
 */
public final class E2EConfig {

    private static final String DEFAULT_BASE_URL = "http://localhost:4200";
    private static final String DEFAULT_API_URL = "http://localhost:8080";

    private E2EConfig() {
    }

    /**
     * Returns the base URL of the running Credi frontend application without a trailing slash.
     *
     * @return configured frontend base URL
     */
    public static String getBaseUrl() {
        return resolveUrl("E2E_BASE_URL", "e2e.baseUrl", DEFAULT_BASE_URL);
    }

    /**
     * Returns the base URL of the running Credi backend REST API without a trailing slash.
     *
     * @return configured backend API URL
     */
    public static String getApiUrl() {
        return resolveUrl("E2E_API_URL", "e2e.apiUrl", DEFAULT_API_URL);
    }

    /**
     * Returns whether ChromeDriver should execute in headless mode.
     *
     * @return {@code true} unless {@code E2E_HEADLESS=false} is configured
     */
    public static boolean isHeadless() {
        String env = System.getenv("E2E_HEADLESS");
        if (env != null && !env.isBlank()) {
            return Boolean.parseBoolean(env);
        }
        String prop = System.getProperty("e2e.headless");
        if (prop != null && !prop.isBlank()) {
            return Boolean.parseBoolean(prop);
        }
        return true;
    }

    /**
     * Returns the directory where failure screenshots are written.
     *
     * @return path to {@code target/screenshots}
     */
    public static Path getScreenshotsDir() {
        return Paths.get("target", "screenshots");
    }

    private static String resolveUrl(String envKey, String propKey, String defaultValue) {
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env.replaceAll("/+$", "");
        }
        String prop = System.getProperty(propKey);
        if (prop != null && !prop.isBlank()) {
            return prop.replaceAll("/+$", "");
        }
        return defaultValue;
    }
}
