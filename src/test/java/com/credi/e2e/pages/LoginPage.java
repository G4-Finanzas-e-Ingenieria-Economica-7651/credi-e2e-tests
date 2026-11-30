package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;

/**
 * Page Object for the Unified Multi-Profile Login screen ({@code /login}).
 */
public class LoginPage extends BasePage {

    /**
     * Creates a LoginPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public LoginPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the login form submit button is visible.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("login-submit-btn"));
    }

    /**
     * Selects the login profile tab ({@code store}, {@code client}, or {@code admin}).
     *
     * @param profile target profile tab identifier suffix
     */
    public void selectProfile(String profile) {
        clickTestId("login-profile-" + profile);
    }

    /**
     * Enters the username or email into the identifier input.
     *
     * @param identifier user login identifier
     */
    public void enterIdentifier(String identifier) {
        typeTestId("login-identifier-input", identifier);
    }

    /**
     * Enters the password into the password input.
     *
     * @param password user password
     */
    public void enterPassword(String password) {
        typeTestId("login-password-input", password);
    }

    /**
     * Clicks the login submit button.
     */
    public void submit() {
        clickTestId("login-submit-btn");
    }

    /**
     * Logs in by selecting the profile tab, entering credentials, and submitting the form.
     *
     * @param profile target profile tab ({@code store}, {@code client}, or {@code admin})
     * @param identifier username or email
     * @param password account password
     */
    public void loginAs(String profile, String identifier, String password) {
        waitForLoaded();
        selectProfile(profile);
        enterIdentifier(identifier);
        enterPassword(password);
        submit();
    }

    /**
     * Logs in using a seeded demo preset button from the demo drawer.
     *
     * @param identifier seeded account identifier matching {@code demo-fill-<identifier>}
     */
    public void loginWithDemo(String identifier) {
        waitForLoaded();
        clickTestId("login-demo-toggle");
        waitForVisible(byTestId("login-demo-panel"));
        clickTestId("demo-fill-" + identifier);
        submit();
    }

    /**
     * Returns the authentication error banner text after waiting for it to appear.
     *
     * @return trimmed error banner message
     */
    public String getErrorBannerText() {
        return getTextTestId("login-error-banner");
    }

    /**
     * Checks whether the required-identifier validation error is visible.
     *
     * @return {@code true} if identifier validation error is displayed
     */
    public boolean isIdentifierErrorVisible() {
        waitForVisible(byTestId("login-identifier-error"));
        return isTestIdVisible("login-identifier-error");
    }

    /**
     * Checks whether the password policy validation error is visible.
     *
     * @return {@code true} if password validation error is displayed
     */
    public boolean isPasswordErrorVisible() {
        waitForVisible(byTestId("login-password-error"));
        return isTestIdVisible("login-password-error");
    }

    /**
     * Opens the Help Center native {@code <dialog>} from the login header button.
     */
    public void openHelpCenter() {
        clickTestId("login-help-center-btn");
        waitForDialogOpen("help-center-modal");
    }

    /**
     * Toggles plaintext visibility on the login password field.
     */
    public void togglePasswordVisibility() {
        clickTestId("login-toggle-password-btn");
    }

    /**
     * Returns whether the password visibility toggle reports pressed state.
     *
     * @return {@code true} if {@code aria-pressed="true"}
     */
    public boolean isPasswordTogglePressed() {
        return "true".equals(getAttributeTestId("login-toggle-password-btn", "aria-pressed"));
    }

    /**
     * Opens the password recovery native {@code <dialog>} from the login screen.
     */
    public void openForgotPasswordModal() {
        clickTestId("login-forgot-password-btn");
        waitForDialogOpen("recover-modal");
    }

    /**
     * Submits a password recovery request for the specified identifier.
     *
     * @param identifier username or email to recover
     */
    public void submitRecovery(String identifier) {
        typeTestId("recover-identifier-input", identifier);
        clickTestId("recover-submit-btn");
    }

    /**
     * Closes the password recovery modal and waits until it disappears.
     */
    public void closeRecoveryModal() {
        clickTestId("recover-modal-close");
        waitForDialogClosed("recover-modal");
    }

    /**
     * Checks whether the password recovery native {@code <dialog>} is open.
     *
     * @return {@code true} when open
     */
    public boolean isRecoveryModalOpen() {
        return isDialogOpen("recover-modal");
    }

    /**
     * Checks whether the public onboarding card is displayed on the login screen.
     *
     * @return {@code true} when visible
     */
    public boolean isPublicOnboardingVisible() {
        waitForVisible(byTestId("login-public-onboarding"));
        return isTestIdVisible("login-public-onboarding");
    }

    /**
     * Clicks the public store affiliation link and waits for navigation to {@code /afiliar-tienda}.
     */
    public void clickAffiliateStoreLink() {
        clickTestId("login-affiliate-store-link");
        waitForUrlContains("/afiliar-tienda");
    }

    /**
     * Opens the public request tracking native {@code <dialog>} from the login onboarding card.
     */
    public void openTrackRequestDialog() {
        clickTestId("login-track-request-btn");
        waitForDialogOpen("track-request-dialog");
    }

    /**
     * Searches for an {@code AFI-...} or {@code SOL-...} tracking code inside the tracking dialog.
     *
     * @param code tracking code to inspect
     */
    public void lookupRequestInDialog(String code) {
        typeTestId("track-request-code-input", code);
        clickTestId("track-request-submit-btn");
        wait.until(d -> isTestIdVisible("track-request-result") || isTestIdVisible("track-request-error"));
    }

    /**
     * Returns the visible result summary inside the request tracking dialog.
     *
     * @return tracking result text
     */
    public String getTrackRequestResultText() {
        return getTextTestId("track-request-result");
    }

    /**
     * Closes the public request tracking dialog and waits until it disappears.
     */
    public void closeTrackRequestDialog() {
        clickTestId("track-request-close-btn");
        waitForDialogClosed("track-request-dialog");
    }

    /**
     * Clicks the {@code Completar verificacion OTP} action inside the tracking dialog and waits for
     * {@code /afiliar-tienda}.
     */
    public void clickCompleteOtpFromTrackDialog() {
        clickTestId("track-complete-otp-btn");
        waitForUrlContains("/afiliar-tienda");
    }

    /**
     * Returns the {@code aria-invalid} attribute on the login identifier input.
     *
     * @return attribute value ({@code true} or {@code false})
     */
    public String getIdentifierAriaInvalid() {
        return getAttributeTestId("login-identifier-input", "aria-invalid");
    }

    /**
     * Returns the {@code aria-invalid} attribute on the login password input.
     *
     * @return attribute value ({@code true} or {@code false})
     */
    public String getPasswordAriaInvalid() {
        return getAttributeTestId("login-password-input", "aria-invalid");
    }

    /**
     * Checks whether the session-expired warning banner is visible on the login screen.
     *
     * @return {@code true} when {@code login-session-expired-banner} is displayed
     */
    public boolean isSessionExpiredBannerVisible() {
        waitForVisible(byTestId("login-session-expired-banner"));
        return isTestIdVisible("login-session-expired-banner");
    }

    /**
     * Returns the session-expired banner text.
     *
     * @return session-expired banner text
     */
    public String getSessionExpiredBannerText() {
        return getTextTestId("login-session-expired-banner");
    }

    /**
     * Returns the password recovery confirmation banner text.
     *
     * @return recovery success banner text
     */
    public String getRecoverySuccessText() {
        return getTextTestId("recover-success-banner");
    }

    /**
     * Returns the generated {@code SOL-...} tracking code from the recovery confirmation banner.
     *
     * @return tracking code text
     */
    public String getRecoveryTrackingCode() {
        return getTextTestId("recover-tracking-code");
    }

    /**
     * Returns the support channel text shown inside the recovery confirmation banner.
     *
     * @return support channel text
     */
    public String getRecoverySupportChannel() {
        return getTextTestId("recover-support-channel");
    }

    /**
     * Clicks the quick inspect button on the recovery banner to open the tracking dialog.
     */
    public void clickInspectRecoveryStatus() {
        clickTestId("recover-inspect-status-btn");
        waitForDialogOpen("track-request-dialog");
    }
}
