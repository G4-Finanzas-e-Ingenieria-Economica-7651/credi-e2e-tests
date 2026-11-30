package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;

/**
 * Page Object for the mandatory first-login password change screen ({@code /cambiar-clave}).
 */
public class ForcePasswordChangePage extends BasePage {

    /**
     * Creates a ForcePasswordChangePage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public ForcePasswordChangePage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the mandatory password change form is visible.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("force-current-password-input"));
        waitForVisible(byTestId("force-password-submit-btn"));
    }

    /**
     * Completes and submits the mandatory password change form.
     *
     * @param currentPassword temporary or current password
     * @param newPassword new password satisfying policy
     * @param confirmPassword confirmation matching {@code newPassword}
     */
    public void changePassword(String currentPassword, String newPassword, String confirmPassword) {
        typeTestId("force-current-password-input", currentPassword);
        typeTestId("force-new-password-input", newPassword);
        typeTestId("force-confirm-password-input", confirmPassword);
        clickTestId("force-password-submit-btn");
    }

    /**
     * Returns the visible form-level error banner text.
     *
     * @return error banner text
     */
    public String getErrorBannerText() {
        return getTextTestId("force-password-error-banner");
    }

    /**
     * Logs out from the mandatory password change screen and waits for {@code /login}.
     */
    public void logout() {
        clickTestId("force-password-logout-btn");
        waitForUrlContains("/login");
    }
}
