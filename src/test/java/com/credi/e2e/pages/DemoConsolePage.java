package com.credi.e2e.pages;

import java.time.Duration;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page Object for the hidden presenter console ({@code /demo}): demo key dialog, server pill,
 * step navigation, step list, automatic restore points and confirmed restore actions.
 */
public class DemoConsolePage extends BasePage {

    private static final Duration SLOW_SERVER_TIMEOUT = Duration.ofSeconds(90);
    private static final int MAX_ACTION_CLICKS = 40;

    private final WebDriverWait slowWait;

    /**
     * Creates a DemoConsolePage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public DemoConsolePage(WebDriver driver) {
        super(driver);
        this.slowWait = new WebDriverWait(driver, SLOW_SERVER_TIMEOUT);
        this.slowWait.ignoring(StaleElementReferenceException.class);
    }

    /** Waits until the console header is rendered. */
    public void waitForLoaded() {
        waitForVisible(byTestId("demo-header"));
    }

    /**
     * Opens the demo key dialog, types the key and submits it.
     *
     * @param key demo key to store and validate
     */
    public void setDemoKey(String key) {
        clickTestId("demo-key-btn");
        typeTestId("demo-key-input", key);
        clickTestId("demo-key-save");
    }

    /** Waits (up to 90 s for a sleeping server) until the health pill reads "Servidor listo". */
    public void waitForServerReady() {
        slowWait.until(d -> "Servidor listo".equals(readTestId("demo-server-pill")));
    }

    /** Waits until the demo key was validated against the server (system date is shown). */
    public void waitForKeyValidated() {
        slowWait.until(d -> isTestIdVisible("demo-system-date"));
    }

    /**
     * Returns the system date shown in the header after the key was validated.
     *
     * @return date text formatted dd/MM/yyyy
     */
    public String getSystemDateText() {
        return getTextTestId("demo-system-date");
    }

    /**
     * Returns the key validation message shown in the header (e.g. "Clave inválida").
     *
     * @return message text once visible
     */
    public String waitForKeyMessage() {
        return slowWait.until(d -> readTestId("demo-key-message"));
    }

    /**
     * Returns the step counter text, e.g. "Paso 2 de 20".
     *
     * @return counter text
     */
    public String getStepCounterText() {
        return getTextTestId("demo-step-counter");
    }

    /**
     * Returns the current step title.
     *
     * @return title text
     */
    public String getStepTitle() {
        return getTextTestId("demo-step-title");
    }

    /**
     * Waits until the step counter starts with the given text.
     *
     * @param prefix expected counter prefix, e.g. "Paso 1 de"
     */
    public void waitForStepCounterStartingWith(String prefix) {
        wait.until(d -> {
            String text = readTestId("demo-step-counter");
            return text != null && text.startsWith(prefix);
        });
    }

    /** Clicks the "Siguiente" button. */
    public void clickNext() {
        clickTestId("demo-next-btn");
    }

    /** Clicks the "Anterior" button. */
    public void clickPrevious() {
        clickTestId("demo-prev-btn");
    }

    /**
     * Presses "Siguiente" (action by action, then step by step) until the step counter reaches the
     * given step, so each step entered along the way saves its restore point.
     *
     * @param index target step index
     */
    public void advanceToStep(int index) {
        String prefix = "Paso " + index + " de";
        for (int i = 0; i < MAX_ACTION_CLICKS; i++) {
            String text = readTestId("demo-step-counter");
            if (text != null && text.startsWith(prefix)) {
                return;
            }
            clickNext();
        }
        waitForStepCounterStartingWith(prefix);
    }

    /**
     * Makes the step list visible: on wide screens it is always shown, on narrow ones the "Pasos"
     * button opens it as a panel.
     */
    public void openStepList() {
        var toggles = driver.findElements(byTestId("demo-list-btn"));
        if (!toggles.isEmpty() && toggles.get(0).isDisplayed()) {
            clickTestId("demo-list-btn");
        }
        waitForVisible(byTestId("demo-list-panel"));
    }

    /**
     * Waits until the open step list marks a restore point for the given step.
     *
     * @param index step index whose "paso-N" checkpoint should exist
     */
    public void waitForCheckpointMarker(int index) {
        wait.until(d -> isTestIdVisible("demo-list-saved-" + index));
    }

    /**
     * Returns whether the open step list marks a restore point for the given step.
     *
     * @param index step index to check
     * @return true when the marker is visible
     */
    public boolean hasCheckpointMarker(int index) {
        return isTestIdVisible("demo-list-saved-" + index);
    }

    /**
     * Jumps to a step from the open step list.
     *
     * @param index target step index
     */
    public void jumpToStep(int index) {
        clickTestId("demo-list-item-" + index);
    }

    /** Clicks "Reiniciar demo" (opens the confirmation dialog). */
    public void clickReset() {
        clickTestId("demo-reset-btn");
    }

    /**
     * Returns the text of the confirmation dialog message.
     *
     * @return message describing exactly what will happen
     */
    public String getConfirmMessage() {
        return getTextTestId("demo-confirm-message");
    }

    /** Accepts the open confirmation dialog. */
    public void acceptConfirmation() {
        clickTestId("demo-confirm-accept");
    }

    /**
     * Waits for a toast containing the given text and returns the full toast text.
     *
     * @param fragment text expected inside the toast
     * @return full toast text
     */
    public String waitForToastContaining(String fragment) {
        return slowWait.until(d -> {
            String text = readTestId("demo-toast");
            return text != null && text.contains(fragment) ? text : null;
        });
    }

    private String readTestId(String testId) {
        var elements = driver.findElements(byTestId(testId));
        if (elements.isEmpty() || !elements.get(0).isDisplayed()) {
            return null;
        }
        return elements.get(0).getText().trim();
    }
}
