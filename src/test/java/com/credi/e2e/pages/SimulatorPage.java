package com.credi.e2e.pages;

import java.util.List;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object for French-Method Installment Simulator ({@code /store/simulator}).
 */
public class SimulatorPage extends BasePage {

    /**
     * Creates a SimulatorPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public SimulatorPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the simulator form and initial calculation finish loading.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("simulator-calculate-btn"));
        waitForCalculationReady();
    }

    /**
     * Selects a customer whose dropdown label contains the given fragment and waits for recalculation.
     *
     * @param textFragment customer name or document number fragment
     * @throws IllegalArgumentException if no client option matches {@code textFragment}
     */
    public void selectClientContaining(String textFragment) {
        wait.until(d -> {
            WebElement el = d.findElement(byTestId("simulator-client-select"));
            return new Select(el).getOptions().stream()
                    .anyMatch(opt -> opt.getText().contains(textFragment));
        });
        WebElement selectEl = waitForVisible(byTestId("simulator-client-select"));
        Select select = new Select(selectEl);
        for (WebElement opt : select.getOptions()) {
            if (opt.getText().contains(textFragment)) {
                select.selectByValue(opt.getAttribute("value"));
                waitForCalculationReady();
                return;
            }
        }
        throw new IllegalArgumentException("Simulator client option not found containing: " + textFragment);
    }

    /**
     * Switches the simulator dropdown to custom free-parameter mode.
     */
    public void selectCustomMode() {
        selectTestIdByValue("simulator-client-select", "CUSTOM");
        waitForVisible(byTestId("simulator-custom-params"));
    }

    /**
     * Configures custom rate type, period, and annual/periodic percentage.
     *
     * @param type rate type ({@code EFECTIVA} or {@code NOMINAL})
     * @param period rate period ({@code ANUAL}, {@code MENSUAL}, etc.)
     * @param percent rate value in percent
     */
    public void setCustomRate(String type, String period, String percent) {
        selectTestIdByValue("simulator-rate-type-select", type);
        selectTestIdByValue("simulator-rate-period-select", period);
        typeTestId("simulator-rate-percent-input", percent);
    }

    /**
     * Enters the principal amount to simulate.
     *
     * @param amount principal amount string
     */
    public void setAmount(String amount) {
        typeTestId("simulator-amount-input", amount);
    }

    /**
     * Selects the exact number of monthly installments.
     *
     * @param installments installment count string (e.g. {@code 3})
     */
    public void setInstallments(String installments) {
        selectTestIdByVisibleText("simulator-installments-select", installments);
    }

    /**
     * Returns all available installment count option labels for the active client or mode.
     *
     * @return list of installment option strings
     */
    public List<String> getInstallmentOptionTexts() {
        return getSelectOptionTexts("simulator-installments-select");
    }

    /**
     * Sets the simulation purchase timestamp via DOM events using {@code YYYY-MM-DDTHH:mm}.
     *
     * @param isoLocalDateTime purchase timestamp string
     */
    public void setPurchaseDateTime(String isoLocalDateTime) {
        setInputValueWithEvents("simulator-date-input", isoLocalDateTime);
    }

    /**
     * Triggers schedule calculation and waits until the backend response is rendered.
     */
    public void calculate() {
        clickTestId("simulator-calculate-btn");
        waitForCalculationReady();
    }

    /**
     * Waits until loading spinner disappears and the calculated summary card is visible.
     */
    public void waitForCalculationReady() {
        waitForInvisible(byTestId("simulator-result-loading"));
        wait.until(d -> isTestIdVisible("simulator-calculated-card")
                || isTestIdVisible("simulator-result-error")
                || isTestIdVisible("simulator-result-empty"));
    }

    /**
     * Returns the first payment due date text.
     *
     * @return formatted first payment date
     */
    public String getFirstPaymentText() {
        return getTextTestId("simulator-first-payment");
    }

    /**
     * Returns the total grace days text.
     *
     * @return grace days text
     */
    public String getGraceDaysText() {
        return getTextTestId("simulator-grace-days");
    }

    /**
     * Returns the 7-decimal equivalent TEM text.
     *
     * @return TEM percentage text
     */
    public String getTemText() {
        return getTextTestId("simulator-tem");
    }

    /**
     * Returns the capitalized principal {@code P'} text.
     *
     * @return capitalized principal text
     */
    public String getCapitalizedPrincipalText() {
        return getTextTestId("simulator-capitalized-principal");
    }

    /**
     * Returns the constant French installment {@code R} text.
     *
     * @return constant installment text
     */
    public String getConstantInstallmentText() {
        return getTextTestId("simulator-constant-installment");
    }

    /**
     * Returns the footer total payable and total interest summary text.
     *
     * @return total summary text
     */
    public String getTotalSummaryText() {
        return getTextTestId("simulator-total-summary");
    }

    /**
     * Returns the text of an individual installment schedule row.
     *
     * @param period 1-based installment number
     * @return installment row text
     */
    public String getInstallmentRowText(int period) {
        return getTextTestId("simulator-installment-row-" + period);
    }

    /**
     * Checks whether the warm cream grace period row is visible.
     *
     * @return {@code true} if grace row is displayed
     */
    public boolean isGraceRowVisible() {
        return isTestIdVisible("simulator-grace-row");
    }

    /**
     * Checks whether an installment row is visible for the given period.
     *
     * @param period 1-based installment number
     * @return {@code true} if row is displayed
     */
    public boolean isInstallmentRowVisible(int period) {
        return isTestIdVisible("simulator-installment-row-" + period);
    }

    /**
     * Checks whether the over-limit credit warning banner is visible.
     *
     * @return {@code true} if credit warning is shown
     */
    public boolean isCreditWarningVisible() {
        waitForVisible(byTestId("simulator-credit-warning"));
        return isTestIdVisible("simulator-credit-warning");
    }

    /**
     * Checks whether the offline 360/30 calculation badge is displayed.
     *
     * @return {@code true} when {@code simulator-offline-badge} is visible
     */
    public boolean isOfflineBadgeVisible() {
        waitForVisible(byTestId("simulator-offline-badge"));
        return isTestIdVisible("simulator-offline-badge");
    }

    /**
     * Returns the text displayed inside the offline calculation badge.
     *
     * @return offline badge text
     */
    public String getOfflineBadgeText() {
        return getTextTestId("simulator-offline-badge");
    }

    /**
     * Returns the formula summary card text ({@code simulator-formula-box}).
     *
     * @return formula summary text
     */
    public String getFormulaBoxText() {
        return getTextTestId("simulator-formula-box");
    }

    /**
     * Sets the zero-grace toggle state in the simulator form.
     *
     * @param enabled {@code true} to apply cycle grace days, {@code false} for zero-grace mode
     */
    public void setApplyGracePeriod(boolean enabled) {
        setCheckbox("simulator-grace-toggle", enabled);
    }
}
