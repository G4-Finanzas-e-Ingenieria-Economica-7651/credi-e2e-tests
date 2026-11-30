package com.credi.e2e.base;

import com.credi.e2e.config.E2EConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.HasCdp;
import org.openqa.selenium.logging.LogEntries;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for all Credi Selenium 4 E2E test suites.
 *
 * <p>Manages ChromeDriver lifecycle via Selenium Manager, configures headless execution and
 * browser logging, and writes failure screenshots to {@code target/screenshots/}.</p>
 */
public abstract class BaseE2ETest {

    protected WebDriver driver;
    protected WebDriverWait wait;
    private boolean networkOfflineApplied;

    @RegisterExtension
    protected final TestWatcher screenshotOnFailure = new TestWatcher() {
        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            if (driver instanceof TakesScreenshot ts) {
                try {
                    Path dir = E2EConfig.getScreenshotsDir();
                    Files.createDirectories(dir);
                    String className = context.getTestClass().map(Class::getSimpleName).orElse("UnknownTest");
                    String methodName = context.getTestMethod().map(m -> m.getName()).orElse("unknownMethod");
                    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                    Path dest = dir.resolve(className + "_" + methodName + "_" + timestamp + ".png");
                    byte[] png = ts.getScreenshotAs(OutputType.BYTES);
                    Files.write(dest, png);
                } catch (IOException ignored) {
                    // Best-effort screenshot capture must not mask the test assertion failure.
                }
            }
            quitDriver();
        }

        @Override
        public void testSuccessful(ExtensionContext context) {
            quitDriver();
        }

        @Override
        public void testAborted(ExtensionContext context, Throwable cause) {
            quitDriver();
        }
    };

    /**
     * Constructs a base E2E test instance.
     */
    protected BaseE2ETest() {
    }

    /**
     * Initializes a fresh ChromeDriver instance before each E2E test method.
     */
    @BeforeEach
    void setUpDriver() {
        ChromeOptions options = new ChromeOptions();
        if (E2EConfig.isHeadless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--window-size=1440,900",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--remote-allow-origins=*"
        );
        LoggingPreferences logPrefs = new LoggingPreferences();
        logPrefs.enable(LogType.BROWSER, Level.ALL);
        options.setCapability("goog:loggingPrefs", logPrefs);

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        networkOfflineApplied = false;
    }

    private void quitDriver() {
        if (driver != null) {
            if (networkOfflineApplied) {
                try {
                    setNetworkOffline(false);
                } catch (Exception ignored) {
                    // Best-effort network condition cleanup before closing the browser session.
                }
            }
            driver.quit();
            driver = null;
        }
    }

    /**
     * Emulates offline or online Chrome network conditions via Chrome DevTools Protocol (CDP).
     *
     * @param offline {@code true} to simulate disconnected network, {@code false} to restore online connectivity
     */
    protected void setNetworkOffline(boolean offline) {
        if (driver instanceof HasCdp cdp) {
            cdp.executeCdpCommand("Network.enable", Map.of());
            cdp.executeCdpCommand("Network.emulateNetworkConditions", Map.of(
                    "offline", offline,
                    "latency", 0,
                    "downloadThroughput", offline ? 0 : -1,
                    "uploadThroughput", offline ? 0 : -1));
            networkOfflineApplied = offline;
        }
    }

    /**
     * Sets exact viewport dimensions and touch/mobile emulation via Chrome DevTools Protocol and WebDriver window.
     *
     * @param width target viewport width in CSS pixels
     * @param height target viewport height in CSS pixels
     * @param mobile {@code true} for coarse mobile touch viewport emulation
     */
    protected void setViewportSize(int width, int height, boolean mobile) {
        driver.manage().window().setSize(new Dimension(width, height));
        if (driver instanceof HasCdp cdp) {
            cdp.executeCdpCommand("Emulation.setDeviceMetricsOverride", Map.of(
                    "width", width,
                    "height", height,
                    "deviceScaleFactor", 1,
                    "mobile", mobile));
        }
    }

    /**
     * Clears any CDP viewport override and restores the default desktop {@code 1440x900} window size.
     */
    protected void resetViewportToDesktop() {
        if (driver instanceof HasCdp cdp) {
            cdp.executeCdpCommand("Emulation.clearDeviceMetricsOverride", Map.of());
        }
        driver.manage().window().setSize(new Dimension(1440, 900));
    }

    /**
     * Waits until the Credi PWA Service Worker controls the active document when Service Workers are supported.
     */
    protected void waitForServiceWorkerReady() {
        wait.until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                "return !('serviceWorker' in navigator) || Boolean(navigator.serviceWorker.controller);")));
    }

    /**
     * Navigates to a route relative to {@link E2EConfig#getBaseUrl()}.
     *
     * @param path relative frontend route starting with {@code /}
     */
    protected void open(String path) {
        driver.get(E2EConfig.getBaseUrl() + path);
    }

    /**
     * Reads the persisted Credi JWT bearer token from browser storage.
     *
     * @return stored token string, or {@code null} when absent
     */
    protected String getStoredAuthToken() {
        Object result = ((JavascriptExecutor) driver).executeScript(
                "return window.localStorage.getItem('credi_access_token') "
                        + "|| window.sessionStorage.getItem('credi_access_token');");
        return result == null ? null : result.toString();
    }

    /**
     * Drains accumulated browser console log entries before verifying a specific UI action.
     */
    protected void clearBrowserLogs() {
        driver.manage().logs().get(LogType.BROWSER);
    }

    /**
     * Asserts that no severe JavaScript or browser console errors were emitted since the last drain.
     */
    protected void assertNoSevereBrowserErrors() {
        LogEntries entries = driver.manage().logs().get(LogType.BROWSER);
        List<String> severeMessages = entries.getAll().stream()
                .filter(entry -> entry.getLevel() == Level.SEVERE)
                .map(LogEntry::getMessage)
                .toList();
        assertThat(severeMessages).isEmpty();
    }
}
