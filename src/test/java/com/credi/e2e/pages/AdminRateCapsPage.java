package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;

/**
 * Page Object for System Admin BCRP Rate Caps management ({@code /admin/rate-caps}).
 */
public class AdminRateCapsPage extends BasePage {

    /**
     * Creates an AdminRateCapsPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public AdminRateCapsPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the BCRP rate caps list and creation button are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("cap-submit-btn"));
        waitForVisible(byTestId("rate-caps-list"));
    }

    /**
     * Fills and submits a new BCRP rate cap version using ISO {@code YYYY-MM-DD} dates.
     *
     * @param currency currency code ({@code PEN} or {@code USD})
     * @param kind rate category ({@code COMPENSATORIA} or {@code MORATORIA})
     * @param percent annual maximum rate in percent
     * @param fromDateIso start validity date ({@code YYYY-MM-DD})
     * @param toDateIso end validity date ({@code YYYY-MM-DD})
     * @param source regulatory reference note
     */
    public void createRateCap(
            String currency,
            String kind,
            String percent,
            String fromDateIso,
            String toDateIso,
            String source) {
        selectTestIdByValue("cap-currency-select", currency);
        selectTestIdByValue("cap-kind-select", kind);
        typeTestId("cap-percent-input", percent);
        setInputValueWithEvents("cap-from-input", fromDateIso);
        setInputValueWithEvents("cap-to-input", toDateIso);
        typeTestId("cap-source-input", source);
        clickTestId("cap-submit-btn");
    }

    /**
     * Waits for and checks visibility of the rate cap creation success banner.
     *
     * @return {@code true} when the success banner is displayed
     */
    public boolean isCreatedBannerVisible() {
        waitForVisible(byTestId("rate-cap-created-banner"));
        return isTestIdVisible("rate-cap-created-banner");
    }

    /**
     * Returns the error message displayed on the rate cap form.
     *
     * @return form error text
     */
    public String getFormErrorText() {
        return getTextTestId("rate-cap-form-error");
    }

    /**
     * Checks whether a rate cap card for the specified currency and kind is visible.
     *
     * @param currency currency code ({@code PEN} or {@code USD})
     * @param kind rate category ({@code COMPENSATORIA} or {@code MORATORIA})
     * @return {@code true} if at least one matching card is visible
     */
    public boolean isRateCapCardVisible(String currency, String kind) {
        return isTestIdVisible("rate-cap-card-" + currency + "-" + kind);
    }

    /**
     * Returns the full text of the loaded rate cap list container.
     *
     * @return rate caps list text
     */
    public String getRateCapsListText() {
        return getTextTestId("rate-caps-list");
    }
}
