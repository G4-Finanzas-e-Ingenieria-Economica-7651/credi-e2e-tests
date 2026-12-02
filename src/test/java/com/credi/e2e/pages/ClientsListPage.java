package com.credi.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Store Clients Portfolio List ({@code /store/clients}).
 */
public class ClientsListPage extends BasePage {

    private static final By CLIENT_CARD_LOCATOR = By.cssSelector("[data-testid^='client-card-']");

    /**
     * Creates a ClientsListPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public ClientsListPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the new-client CTA and client list or empty state are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("clients-new-btn"));
        wait.until(d -> isTestIdVisible("clients-list") || isTestIdVisible("clients-list-empty"));
    }

    /**
     * Clicks the new-client button and waits for navigation to {@code /store/clients/new}.
     */
    public void clickNewClient() {
        clickTestId("clients-new-btn");
        waitForUrlContains("/store/clients/new");
    }

    /**
     * Filters clients by DNI, client code, or full name.
     *
     * @param query search filter text
     */
    public void search(String query) {
        typeTestId("clients-search-input", query);
    }

    /**
     * Clicks a health status filter chip ({@code TODOS}, {@code AL_DIA}, {@code CON_ATRASO}, {@code BLOQUEADO}).
     *
     * @param health filter chip value
     */
    public void filterByHealth(String health) {
        clickTestId("clients-filter-" + health);
    }

    /**
     * Checks whether a client card for the given client code is visible.
     *
     * @param clientCode client code such as {@code CLI-001}
     * @return {@code true} if the client card is displayed
     */
    public boolean isClientCardVisible(String clientCode) {
        return isTestIdVisible("client-card-" + clientCode);
    }

    /**
     * Returns the visible text inside a specific client card.
     *
     * @param clientCode client code
     * @return client card text
     */
    public String getClientCardText(String clientCode) {
        return getTextTestId("client-card-" + clientCode);
    }

    /**
     * Returns the health status badge text for a specific client card.
     *
     * @param clientCode client code (e.g. {@code CLI-001})
     * @return client health badge text
     */
    public String getClientBadgeText(String clientCode) {
        return getTextTestId("client-badge-" + clientCode);
    }

    /**
     * Checks whether any client card is currently rendered in the list.
     *
     * @return {@code true} if at least one client card is present
     */
    public boolean hasAnyClientCard() {
        return !driver.findElements(CLIENT_CARD_LOCATOR).isEmpty();
    }

    /**
     * Checks whether the clients empty state card is currently visible.
     *
     * @return {@code true} if {@code clients-list-empty} is displayed
     */
    public boolean isEmptyStateVisible() {
        return isTestIdVisible("clients-list-empty");
    }

    /**
     * Opens the account statement view for a client card.
     *
     * @param clientCode client code
     */
    public void openClientAccount(String clientCode) {
        clickTestId("client-account-link-" + clientCode);
        waitForUrlContains("/store/accounts");
    }

    /**
     * Opens the credit conditions editor for a client card.
     *
     * @param clientCode client code
     */
    public void openClientEdit(String clientCode) {
        clickTestId("client-edit-link-" + clientCode);
        waitForUrlContains("/edit");
    }

    /**
     * Opens a contextual field help popover by key.
     *
     * @param fieldKey contextual help key
     */
    public void openFieldHelp(String fieldKey) {
        clickTestId("help-btn-" + fieldKey);
        waitForVisible(byTestId("help-popover-" + fieldKey));
    }

    /**
     * Closes an open contextual field help popover by key.
     *
     * @param fieldKey contextual help key
     */
    public void closeFieldHelp(String fieldKey) {
        clickTestId("help-close-" + fieldKey);
        waitForInvisible(byTestId("help-popover-" + fieldKey));
    }

    /**
     * Returns the "due today" pill text of a client card.
     *
     * @param clientCode client code (e.g. {@code CLI-001})
     * @return visible due-today text
     */
    public String getClientDueTodayText(String clientCode) {
        return getTextTestId("client-due-today-" + clientCode);
    }
}
