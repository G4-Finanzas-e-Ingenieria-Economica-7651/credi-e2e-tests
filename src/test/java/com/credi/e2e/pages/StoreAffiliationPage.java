package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;

/**
 * Page Object for the Public Store Affiliation screen ({@code /afiliar-tienda}).
 */
public class StoreAffiliationPage extends BasePage {

    /**
     * Creates a StoreAffiliationPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public StoreAffiliationPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the affiliation intro card and submit button are visible.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("affiliation-intro-card"));
        waitForVisible(byTestId("affiliation-submit-btn"));
    }

    /**
     * Returns the visible text of the public value proposition and prerequisites card.
     *
     * @return intro card text
     */
    public String getIntroCardText() {
        return getTextTestId("affiliation-intro-card");
    }

    /**
     * Fills and submits the public store affiliation registration form.
     *
     * @param ruc 11-digit RUC number
     * @param category business line option value (e.g. {@code Bodega})
     * @param legalName SUNAT legal name
     * @param commercialName commercial store name
     * @param address store address
     * @param ownerName owner full name
     * @param ownerDni 8-digit owner DNI
     * @param phone contact phone number
     * @param ownerEmail store administrator email
     */
    public void fillAndSubmit(
            String ruc,
            String category,
            String legalName,
            String commercialName,
            String address,
            String ownerName,
            String ownerDni,
            String phone,
            String ownerEmail) {
        typeTestId("affiliation-ruc-input", ruc);
        selectTestIdByValue("affiliation-category-select", category);
        typeTestId("affiliation-legal-name-input", legalName);
        typeTestId("affiliation-commercial-name-input", commercialName);
        typeTestId("affiliation-address-input", address);
        typeTestId("affiliation-owner-name-input", ownerName);
        typeTestId("affiliation-owner-dni-input", ownerDni);
        typeTestId("affiliation-phone-input", phone);
        typeTestId("affiliation-owner-email-input", ownerEmail);
        clickTestId("affiliation-submit-btn");
    }

    /**
     * Waits until the created affiliation confirmation card is displayed.
     */
    public void waitForCreatedCard() {
        waitForVisible(byTestId("affiliation-created-card"));
    }

    /**
     * Returns the generated {@code AFI-...} tracking code.
     *
     * @return tracking code text
     */
    public String getTrackingCode() {
        return getTextTestId("affiliation-tracking-code");
    }

    /**
     * Returns the 6-digit demo OTP code displayed in the academic verification banner.
     *
     * @return 6-digit verification code
     */
    public String getDemoOtpCode() {
        return getTextTestId("affiliation-demo-otp-code");
    }

    /**
     * Enters the 6-digit OTP code and submits contact verification.
     *
     * @param code 6-digit verification code
     */
    public void verifyWithCode(String code) {
        typeTestId("affiliation-verify-code-input", code);
        clickTestId("affiliation-verify-btn");
    }

    /**
     * Waits until the contact-verified confirmation banner becomes visible.
     */
    public void waitForVerifiedBanner() {
        waitForVisible(byTestId("affiliation-verified-banner"));
    }

    /**
     * Returns the contact-verified confirmation banner text.
     *
     * @return verified banner text
     */
    public String getVerifiedBannerText() {
        return getTextTestId("affiliation-verified-banner");
    }

    /**
     * Returns the affiliation form API/validation error banner text.
     *
     * @return form error text
     */
    public String getFormErrorText() {
        return getTextTestId("affiliation-form-error");
    }

    /**
     * Searches for an {@code AFI-...} tracking code in the public status lookup panel.
     *
     * @param trackingCode {@code AFI-...} tracking code
     */
    public void lookupAffiliation(String trackingCode) {
        typeTestId("affiliation-track-input", trackingCode);
        clickTestId("affiliation-track-btn");
        wait.until(d -> isTestIdVisible("affiliation-track-result") || isTestIdVisible("affiliation-track-error"));
    }

    /**
     * Returns the status badge text from the affiliation lookup result card.
     *
     * @return status badge text
     */
    public String getTrackStatusBadgeText() {
        return getTextTestId("affiliation-track-status-badge");
    }

    /**
     * Clicks the return-to-login link and waits for navigation to {@code /login}.
     */
    public void clickBackToLogin() {
        clickTestId("affiliation-back-login-link");
        waitForUrlContains("/login");
    }

    /**
     * Checks whether the in-lookup OTP verification box is visible for {@code PENDIENTE_VERIFICACION}.
     *
     * @return {@code true} when {@code affiliation-lookup-otp-box} is displayed
     */
    public boolean isLookupOtpBoxVisible() {
        waitForVisible(byTestId("affiliation-lookup-otp-box"));
        return isTestIdVisible("affiliation-lookup-otp-box");
    }

    /**
     * Clicks {@code Reenviar codigo} inside the lookup card and waits for the resend confirmation.
     */
    public void clickLookupResendCode() {
        clickTestId("affiliation-lookup-resend-btn");
        waitForVisible(byTestId("affiliation-lookup-resend-success"));
    }

    /**
     * Returns the demo OTP code displayed after clicking resend inside the lookup card.
     *
     * @return 6-digit demo OTP code
     */
    public String getLookupDemoOtpCode() {
        return getText(org.openqa.selenium.By.cssSelector("[data-testid='affiliation-lookup-demo-otp'] code"));
    }

    /**
     * Enters an OTP code into the lookup verification box, submits it and waits until the
     * tracked status badge reflects the verification.
     *
     * @param code 6-digit verification code
     */
    public void verifyLookupOtp(String code) {
        String statusBefore = getTrackStatusBadgeText();
        typeTestId("affiliation-lookup-otp-input", code);
        clickTestId("affiliation-lookup-verify-btn");
        wait.until(d -> !statusBefore.equals(getTrackStatusBadgeText()));
    }

    /**
     * Returns the lookup resend confirmation banner text.
     *
     * @return resend confirmation message
     */
    public String getLookupResendSuccessText() {
        return getTextTestId("affiliation-lookup-resend-success");
    }
}
