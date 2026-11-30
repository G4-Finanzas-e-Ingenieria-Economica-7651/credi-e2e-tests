package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;

/**
 * Page Object for System Admin Users and Account Requests management ({@code /admin/users}).
 */
public class AdminUsersPage extends BasePage {

    /**
     * Creates an AdminUsersPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public AdminUsersPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the users management tabs and search input are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("users-tab-users"));
        waitForVisible(byTestId("users-search-input"));
    }

    /**
     * Switches to the Usuarios tab and waits for the search input.
     */
    public void switchToUsersTab() {
        clickTestId("users-tab-users");
        waitForVisible(byTestId("users-search-input"));
    }

    /**
     * Switches to the Solicitudes pendientes tab and waits for the requests section.
     */
    public void switchToRequestsTab() {
        clickTestId("users-tab-requests");
        waitForVisible(byTestId("admin-account-requests-section"));
    }

    /**
     * Checks whether the users pagination footer is visible.
     *
     * @return {@code true} when {@code users-pagination} is displayed
     */
    public boolean isPaginationVisible() {
        return isTestIdVisible("users-pagination");
    }

    /**
     * Returns the pagination summary text.
     *
     * @return pagination summary label
     */
    public String getPaginationSummaryText() {
        return getTextTestId("users-pagination-summary");
    }

    /**
     * Waits until an account request card with the given tracking code is visible.
     *
     * @param trackingCode {@code SOL-...} tracking code
     */
    public void waitForAccountRequestCardVisible(String trackingCode) {
        scrollToTestId("admin-account-request-card-" + trackingCode);
        waitForVisible(byTestId("admin-account-request-card-" + trackingCode));
    }

    /**
     * Returns the visible text of an account request card keyed by tracking code.
     *
     * @param trackingCode {@code SOL-...} tracking code
     * @return request card text
     */
    public String getAccountRequestCardText(String trackingCode) {
        return getTextTestId("admin-account-request-card-" + trackingCode);
    }

    /**
     * Opens the resolve request dialog for the specified tracking code and status action.
     *
     * @param trackingCode {@code SOL-...} tracking code
     * @param actionSuffix {@code atendida} or {@code rechazada}
     */
    public void openResolveDialog(String trackingCode, String actionSuffix) {
        scrollToTestId("admin-resolve-" + actionSuffix + "-" + trackingCode);
        clickTestId("admin-resolve-" + actionSuffix + "-" + trackingCode);
        waitForDialogOpen("admin-resolve-request-dialog");
    }

    /**
     * Enters a resolution note and confirms resolution in the dialog.
     *
     * @param note resolution note text
     */
    public void confirmResolveRequest(String note) {
        typeTestId("admin-resolve-note-input", note);
        clickTestId("admin-resolve-confirm-btn");
        waitForDialogClosed("admin-resolve-request-dialog");
    }
}
