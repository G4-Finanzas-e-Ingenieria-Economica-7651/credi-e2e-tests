package com.credi.e2e.pages;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page Object for System Admin Audit Log viewer ({@code /admin/audit}).
 */
public class AdminAuditPage extends BasePage {

    private static final By AUDIT_ROW_LOCATOR = By.cssSelector("[data-testid^='audit-row-']");

    /**
     * Creates an AdminAuditPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public AdminAuditPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the audit filter button and either audit rows or empty state finish loading.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("audit-filter-btn"));
        wait.until(d -> isTestIdVisible("audit-list") || isTestIdVisible("audit-list-empty"));
    }

    /**
     * Applies action, entity, and start-date filters and triggers an audit query.
     *
     * @param action action filter string (or empty for all)
     * @param entity entity filter string (or empty for all)
     * @param fromDateIso start date in {@code YYYY-MM-DD} format (or empty)
     */
    public void filter(String action, String entity, String fromDateIso) {
        typeTestId("audit-action-input", action);
        typeTestId("audit-entity-input", entity);
        if (fromDateIso != null && !fromDateIso.isEmpty()) {
            setInputValueWithEvents("audit-from-input", fromDateIso);
        }
        List<WebElement> previousLists = driver.findElements(byTestId("audit-list"));
        clickTestId("audit-filter-btn");
        if (!previousLists.isEmpty()) {
            wait.until(ExpectedConditions.stalenessOf(previousLists.get(0)));
        }
        waitForInvisible(byTestId("audit-list-loading"));
        wait.until(d -> isTestIdVisible("audit-list") || isTestIdVisible("audit-list-empty"));
    }

    /**
     * Checks whether at least one audit log row card is visible.
     *
     * @return {@code true} if one or more {@code audit-row-*} cards are present
     */
    public boolean hasAnyAuditRow() {
        return !driver.findElements(AUDIT_ROW_LOCATOR).isEmpty();
    }

    /**
     * Returns the combined text of all rendered audit log entries.
     *
     * @return audit list container text
     */
    public String getAuditListText() {
        return getTextTestId("audit-list");
    }
}
