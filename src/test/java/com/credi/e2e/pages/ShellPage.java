package com.credi.e2e.pages;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Page Object for the shared Shell Layout navigation sidebar, responsive menus,
 * offline sync status, change-password {@code <dialog>}, and Help Center {@code <dialog>}.
 */
public class ShellPage extends BasePage {

    /**
     * Creates a ShellPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public ShellPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Clicks a desktop sidebar navigation item by its route identifier.
     *
     * @param itemId route identifier suffix (e.g. {@code pos}, {@code stores}, {@code purchases})
     */
    public void navigateSidebar(String itemId) {
        clickTestId("nav-sidebar-" + itemId);
    }

    /**
     * Navigates to a route using whichever shell menu is visible at the active viewport
     * (desktop sidebar, tablet horizontal strip, mobile bottom bar, or mobile "Mas" sheet).
     *
     * @param itemId route identifier suffix (e.g. {@code catalog}, {@code pos}, {@code simulator})
     */
    public void navigateResponsive(String itemId) {
        if (isTestIdVisible("nav-sidebar-" + itemId)) {
            clickTestId("nav-sidebar-" + itemId);
            return;
        }
        if (isTestIdVisible("nav-tablet-" + itemId)) {
            clickTestId("nav-tablet-" + itemId);
            return;
        }
        if (isTestIdVisible("nav-mobile-" + itemId)) {
            clickTestId("nav-mobile-" + itemId);
            return;
        }
        openMobileMoreSheet();
        navigateMobileSheet(itemId);
    }

    /**
     * Checks whether a desktop sidebar navigation link is visible for the current role.
     *
     * @param itemId route identifier suffix
     * @return {@code true} if the sidebar item is displayed
     */
    public boolean isSidebarItemVisible(String itemId) {
        return isTestIdVisible("nav-sidebar-" + itemId);
    }

    /**
     * Clicks the visible sign-out button (sidebar on desktop or topbar on compact viewports)
     * and waits for redirection to {@code /login}.
     */
    public void logout() {
        if (isTestIdVisible("nav-sidebar-logout")) {
            clickTestId("nav-sidebar-logout");
        } else {
            clickTestId("nav-topbar-logout");
        }
        waitForUrlContains("/login");
    }

    /**
     * Opens the Help Center native {@code <dialog>} from the sidebar or topbar help button.
     */
    public void openHelpCenter() {
        if (isTestIdVisible("nav-sidebar-help")) {
            clickTestId("nav-sidebar-help");
        } else {
            clickTestId("nav-topbar-help");
        }
        waitForDialogOpen("help-center-modal");
    }

    /**
     * Checks whether the Help Center native {@code <dialog>} is open.
     *
     * @return {@code true} when open
     */
    public boolean isHelpCenterOpen() {
        return isDialogOpen("help-center-modal");
    }

    /**
     * Selects a role guide tab inside the Help Center modal.
     *
     * @param tab tab key ({@code store}, {@code client}, or {@code admin})
     */
    public void selectHelpTab(String tab) {
        clickTestId("help-tab-" + tab);
    }

    /**
     * Closes the Help Center modal via the footer button and waits for it to disappear.
     */
    public void closeHelpCenter() {
        clickTestId("help-center-done-btn");
        waitForDialogClosed("help-center-modal");
    }

    /**
     * Opens the mobile "Mas" bottom-sheet native {@code <dialog>}.
     */
    public void openMobileMoreSheet() {
        clickTestId("nav-mobile-more");
        waitForDialogOpen("mobile-more-sheet");
    }

    /**
     * Checks whether the mobile "Mas" bottom-sheet {@code <dialog>} is open.
     *
     * @return {@code true} when open
     */
    public boolean isMobileMoreSheetOpen() {
        return isDialogOpen("mobile-more-sheet");
    }

    /**
     * Clicks a secondary route inside the open mobile "Mas" bottom-sheet {@code <dialog>}.
     *
     * @param itemId route identifier suffix ({@code catalog}, {@code simulator}, {@code cutoffs})
     */
    public void navigateMobileSheet(String itemId) {
        clickTestId("nav-sheet-" + itemId);
        waitForDialogClosed("mobile-more-sheet");
    }

    /**
     * Closes the mobile "Mas" bottom-sheet {@code <dialog>}.
     */
    public void closeMobileMoreSheet() {
        clickTestId("mobile-more-close");
        waitForDialogClosed("mobile-more-sheet");
    }

    /**
     * Opens the self-service change-password native {@code <dialog>}.
     */
    public void openChangePasswordDialog() {
        clickTestId("shell-change-password-btn");
        waitForDialogOpen("change-password-dialog");
    }

    /**
     * Checks whether the change-password native {@code <dialog>} is open.
     *
     * @return {@code true} when open
     */
    public boolean isChangePasswordDialogOpen() {
        return isDialogOpen("change-password-dialog");
    }

    /**
     * Fills and submits the change-password form inside the native {@code <dialog>}.
     *
     * @param currentPassword current user password
     * @param newPassword new password meeting policy
     * @param confirmPassword confirmation matching {@code newPassword}
     */
    public void submitChangePassword(String currentPassword, String newPassword, String confirmPassword) {
        typeTestId("change-password-current-input", currentPassword);
        typeTestId("change-password-new-input", newPassword);
        typeTestId("change-password-confirm-input", confirmPassword);
        clickTestId("change-password-submit-btn");
    }

    /**
     * Waits for and returns the change-password error message inside the dialog.
     *
     * @return error alert text
     */
    public String getChangePasswordErrorText() {
        return getTextTestId("change-password-error");
    }

    /**
     * Waits for and returns the change-password confirmation banner text inside the dialog.
     *
     * @return confirmation alert text
     */
    public String getChangePasswordSuccessText() {
        return getTextTestId("change-password-success");
    }

    /**
     * Closes the change-password native {@code <dialog>} and waits for dismissal.
     */
    public void closeChangePasswordDialog() {
        clickTestId("change-password-close-btn");
        waitForDialogClosed("change-password-dialog");
    }

    /**
     * Opens the self-service profile and privacy native {@code <dialog>} and waits until profile data is ready.
     */
    public void openProfileModal() {
        clickTestId("shell-profile-btn");
        waitForDialogOpen("profile-account-dialog");
        waitForVisible(byTestId("profile-fullname-input"));
    }

    /**
     * Checks whether the self-service profile native {@code <dialog>} is open.
     *
     * @return {@code true} when open
     */
    public boolean isProfileModalOpen() {
        return isDialogOpen("profile-account-dialog");
    }

    /**
     * Updates the authenticated user's profile fields and saves changes.
     *
     * @param fullName full name
     * @param phone phone number
     * @param address physical address
     */
    public void updateProfile(String fullName, String phone, String address) {
        typeTestId("profile-fullname-input", fullName);
        typeTestId("profile-phone-input", phone);
        typeTestId("profile-address-input", address);
        clickTestId("profile-save-btn");
        waitForVisible(byTestId("profile-save-success"));
    }

    /**
     * Returns the profile save confirmation banner text.
     *
     * @return save success text
     */
    public String getProfileSaveSuccessText() {
        return getTextTestId("profile-save-success");
    }

    /**
     * Returns the current value of the profile phone input.
     *
     * @return phone input value
     */
    public String getProfilePhoneValue() {
        return getAttributeTestId("profile-phone-input", "value");
    }

    /**
     * Returns the current value of the profile address input.
     *
     * @return address input value
     */
    public String getProfileAddressValue() {
        return getAttributeTestId("profile-address-input", "value");
    }

    /**
     * Returns the pending obligations pill text inside the profile modal.
     *
     * @return pending obligations pill text
     */
    public String getProfilePendingObligationsText() {
        return getTextTestId("profile-pending-obligations");
    }

    /**
     * Returns the Ley N. 29733 data retention notice text inside the profile modal.
     *
     * @return retention notice text
     */
    public String getProfileRetentionNoticeText() {
        return getTextTestId("profile-retention-notice");
    }

    /**
     * Checks whether the debt-guarded closure block alert banner is visible inside the profile modal.
     *
     * @return {@code true} when blocked banner is displayed
     */
    public boolean isProfileClosureBlockedBannerVisible() {
        return isTestIdVisible("profile-closure-blocked-banner");
    }

    /**
     * Returns the closure block alert text inside the profile modal.
     *
     * @return closure blocked text
     */
    public String getProfileClosureBlockedText() {
        return getTextTestId("profile-closure-blocked-banner");
    }

    /**
     * Checks whether the account closure submit button is enabled.
     *
     * @return {@code true} if enabled
     */
    public boolean isProfileClosureSubmitEnabled() {
        return isTestIdEnabled("profile-closure-submit-btn");
    }

    /**
     * Fills the closure reason and submits the account deactivation request.
     *
     * @param reason user-provided closure reason
     */
    public void submitAccountClosure(String reason) {
        typeTestId("profile-closure-reason-input", reason);
        clickTestId("profile-closure-submit-btn");
        waitForVisible(byTestId("profile-closure-success-banner"));
    }

    /**
     * Returns the generated {@code SOL-...} closure tracking code.
     *
     * @return closure tracking code
     */
    public String getProfileClosureTrackingCode() {
        return getTextTestId("profile-closure-tracking-code");
    }

    /**
     * Closes the self-service profile native {@code <dialog>} and waits for dismissal.
     */
    public void closeProfileModal() {
        clickTestId("profile-account-close-btn");
        waitForDialogClosed("profile-account-dialog");
    }

    /**
     * Waits for and checks whether the reactive offline/sync status banner is visible.
     *
     * @return {@code true} when {@code offline-mode-banner} is displayed
     */
    public boolean isOfflineBannerVisible() {
        waitForVisible(byTestId("offline-mode-banner"));
        return isTestIdVisible("offline-mode-banner");
    }

    /**
     * Returns the visible text of the offline/sync status banner.
     *
     * @return banner text
     */
    public String getOfflineBannerText() {
        return getTextTestId("offline-mode-banner");
    }

    /**
     * Checks whether the pending offline queue count badge is currently visible.
     *
     * @return {@code true} when {@code offline-queue-badge} is displayed
     */
    public boolean isOfflineQueueBadgeVisible() {
        return isTestIdVisible("offline-queue-badge");
    }

    /**
     * Returns the pending offline queue badge text.
     *
     * @return queue count label such as {@code 1 pendiente}
     */
    public String getOfflineQueueBadgeText() {
        return getTextTestId("offline-queue-badge");
    }

    /**
     * Triggers manual sync when the sync button is visible and enabled, then waits for the queue badge to clear.
     */
    public void waitForOfflineQueueCleared() {
        wait.until(d -> {
            if (!isTestIdVisible("offline-queue-badge")) {
                return true;
            }
            if (isTestIdVisible("offline-sync-btn")) {
                WebElement syncBtn = d.findElement(byTestId("offline-sync-btn"));
                if (syncBtn.isEnabled()) {
                    try {
                        syncBtn.click();
                    } catch (Exception ignored) {
                        // Auto-sync effect may already be running and clearing the queue.
                    }
                }
            }
            return !isTestIdVisible("offline-queue-badge");
        });
    }

    /**
     * Returns the {@code class} attribute of the shell layout sidebar {@code <aside>}.
     *
     * @return sidebar class attribute value
     */
    public String getSidebarClassAttribute() {
        return wait.until(d -> {
            List<WebElement> found = d.findElements(By.tagName("aside"));
            return found.isEmpty() ? null : found.get(0).getAttribute("class");
        });
    }
}
