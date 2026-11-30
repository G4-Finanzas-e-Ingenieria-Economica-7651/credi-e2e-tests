package com.credi.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for System Admin Stores management ({@code /admin/stores}).
 */
public class AdminStoresPage extends BasePage {

    private static final By RUC_VALIDATION_MSG = By.xpath(
            "//input[@data-testid='store-ruc-input']/following-sibling::p[contains(@class,'text-danger')]");

    /**
     * Creates an AdminStoresPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public AdminStoresPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the stores management tabs and list header are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("stores-tab-active"));
        waitForVisible(byTestId("store-submit-btn"));
    }

    /**
     * Filters the store list by RUC or commercial name.
     *
     * @param query search string
     */
    public void search(String query) {
        typeTestId("stores-search-input", query);
    }

    /**
     * Returns the active stores count KPI text.
     *
     * @return active stores count string
     */
    public String getActiveCountText() {
        return getTextTestId("stores-active-count");
    }

    /**
     * Returns the inactive stores count KPI text.
     *
     * @return inactive stores count string
     */
    public String getInactiveCountText() {
        return getTextTestId("stores-inactive-count");
    }

    /**
     * Fills and submits the store registration form.
     *
     * @param ruc 11-digit RUC number
     * @param name commercial name
     * @param line business line label matching the select option
     * @param address physical store address
     * @param phone contact phone number
     * @param adminEmail administrator email address
     */
    public void createStore(
            String ruc,
            String name,
            String line,
            String address,
            String phone,
            String adminEmail) {
        typeTestId("store-ruc-input", ruc);
        typeTestId("store-name-input", name);
        selectTestIdByValue("store-line-select", line);
        typeTestId("store-address-input", address);
        typeTestId("store-phone-input", phone);
        typeTestId("store-admin-email-input", adminEmail);
        clickTestId("store-submit-btn");
    }

    /**
     * Returns the confirmation banner text after creating a store.
     *
     * @return created banner text including store name and admin email
     */
    public String getCreatedBannerText() {
        return getTextTestId("store-created-banner");
    }

    /**
     * Returns the generated temporary password displayed after store creation.
     *
     * @return temporary password string
     */
    public String getTempPassword() {
        return getTextTestId("store-temp-password");
    }

    /**
     * Returns the backend API error banner text from the store creation form.
     *
     * @return form error message
     */
    public String getFormErrorText() {
        return getTextTestId("store-form-error");
    }

    /**
     * Returns the inline client-side RUC validation error message.
     *
     * @return RUC validation message text
     */
    public String getRucValidationErrorText() {
        return getText(RUC_VALIDATION_MSG);
    }

    /**
     * Deactivates an active store by clicking deactivate and confirming inline.
     *
     * @param ruc 11-digit RUC of the store to deactivate
     */
    public void deactivateStore(String ruc) {
        clickTestId("store-deactivate-btn-" + ruc);
        clickTestId("store-confirm-deactivate-" + ruc);
        waitForInvisible(byTestId("store-card-" + ruc));
    }

    /**
     * Switches to the Inactive stores tab and waits for inactive store rows or empty state.
     */
    public void switchToInactiveTab() {
        clickTestId("stores-tab-inactive");
        wait.until(d -> "true".equals(d.findElement(byTestId("stores-tab-inactive")).getAttribute("aria-selected"))
                && !isTestIdVisible("stores-list-loading")
                && (isTestIdVisible("stores-list-empty")
                || !d.findElements(By.cssSelector("[data-testid^='store-reactivate-btn-']")).isEmpty()));
    }

    /**
     * Switches to the Active stores tab and waits for active store rows or empty state.
     */
    public void switchToActiveTab() {
        clickTestId("stores-tab-active");
        wait.until(d -> "true".equals(d.findElement(byTestId("stores-tab-active")).getAttribute("aria-selected"))
                && !isTestIdVisible("stores-list-loading")
                && (isTestIdVisible("stores-list-empty")
                || !d.findElements(By.cssSelector("[data-testid^='store-deactivate-btn-']")).isEmpty()));
    }

    /**
     * Reactivates an inactive store and waits until it leaves the inactive list.
     *
     * @param ruc 11-digit RUC of the store to reactivate
     */
    public void reactivateStore(String ruc) {
        clickTestId("store-reactivate-btn-" + ruc);
        waitForInvisible(byTestId("store-card-" + ruc));
    }

    /**
     * Waits until a store card with the given RUC becomes visible.
     *
     * @param ruc 11-digit RUC
     */
    public void waitForStoreCardVisible(String ruc) {
        waitForVisible(byTestId("store-card-" + ruc));
    }

    /**
     * Checks whether a store card for the specified RUC is currently visible.
     *
     * @param ruc 11-digit RUC
     * @return {@code true} if the card is visible
     */
    public boolean isStoreCardVisible(String ruc) {
        return isTestIdVisible("store-card-" + ruc);
    }

    /**
     * Waits until an affiliation request card with the given tracking code becomes visible.
     *
     * @param trackingCode {@code AFI-...} tracking code
     */
    public void waitForAffiliationCardVisible(String trackingCode) {
        scrollToTestId("admin-affiliation-card-" + trackingCode);
        waitForVisible(byTestId("admin-affiliation-card-" + trackingCode));
    }

    /**
     * Approves a verified store affiliation request and waits for the approval banner.
     *
     * @param trackingCode {@code AFI-...} tracking code
     */
    public void approveAffiliation(String trackingCode) {
        scrollToTestId("admin-approve-affiliation-" + trackingCode);
        clickTestId("admin-approve-affiliation-" + trackingCode);
        waitForVisible(byTestId("admin-affiliation-approved-banner"));
    }

    /**
     * Returns the approved affiliation confirmation banner text.
     *
     * @return approval banner text
     */
    public String getApprovedAffiliationBannerText() {
        return getTextTestId("admin-affiliation-approved-banner");
    }

    /**
     * Returns the generated temporary password for an approved store affiliation.
     *
     * @return temporary password string
     */
    public String getApprovedAffiliationTempPassword() {
        return getTextTestId("admin-affiliation-temp-password");
    }
}
