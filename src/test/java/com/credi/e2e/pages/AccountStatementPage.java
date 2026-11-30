package com.credi.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object for Store Client Account Statement ({@code /store/accounts}).
 */
public class AccountStatementPage extends BasePage {

    private static final By PURCHASE_CARD_LOCATOR = By.cssSelector("[data-testid^='account-purchase-']");

    /**
     * Creates an AccountStatementPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public AccountStatementPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the account statement page finishes loading either client data or empty state.
     */
    public void waitForLoaded() {
        wait.until(d -> isTestIdVisible("account-client-name")
                || isTestIdVisible("account-statement-empty"));
    }

    /**
     * Selects a client from the statement client dropdown matching the given text fragment.
     *
     * @param textFragment client name or document number fragment
     * @throws IllegalArgumentException if no client option matches {@code textFragment}
     */
    public void selectClientContaining(String textFragment) {
        wait.until(d -> {
            WebElement el = d.findElement(byTestId("account-client-select"));
            return new Select(el).getOptions().stream()
                    .anyMatch(opt -> opt.getText().contains(textFragment));
        });
        WebElement selectEl = waitForVisible(byTestId("account-client-select"));
        Select select = new Select(selectEl);
        for (WebElement opt : select.getOptions()) {
            if (opt.getText().contains(textFragment)) {
                select.selectByValue(opt.getAttribute("value"));
                wait.until(d -> getClientNameText().contains(textFragment)
                        || getTextTestId("account-client-name").length() > 0);
                waitForInvisible(byTestId("account-statement-loading"));
                waitForVisible(byTestId("account-client-name"));
                return;
            }
        }
        throw new IllegalArgumentException("Account statement client option not found containing: " + textFragment);
    }

    /**
     * Returns the selected client full name heading text.
     *
     * @return client full name
     */
    public String getClientNameText() {
        return getTextTestId("account-client-name");
    }

    /**
     * Returns the client health status badge text.
     *
     * @return health badge text
     */
    public String getHealthBadgeText() {
        return getTextTestId("account-health-badge");
    }

    /**
     * Returns the {@code TOTAL A PAGAR HOY} hero figure text.
     *
     * @return formatted total due today
     */
    public String getTotalDueText() {
        return getTextTestId("account-total-due");
    }

    /**
     * Returns the approved credit line card value text.
     *
     * @return formatted credit line
     */
    public String getCreditLineText() {
        return getTextTestId("account-credit-line");
    }

    /**
     * Returns the available credit card value text.
     *
     * @return formatted available credit
     */
    public String getAvailableCreditText() {
        return getTextTestId("account-available-credit");
    }

    /**
     * Returns the moratory interest line amount from the Art. 1257 breakdown.
     *
     * @return formatted moratory interest
     */
    public String getImputationMoraText() {
        return getTextTestId("account-imputation-mora");
    }

    /**
     * Returns the compensatory interest line amount from the Art. 1257 breakdown.
     *
     * @return formatted compensatory interest
     */
    public String getImputationCompText() {
        return getTextTestId("account-imputation-comp");
    }

    /**
     * Returns the capital line amount from the Art. 1257 breakdown.
     *
     * @return formatted capital amount
     */
    public String getImputationCapitalText() {
        return getTextTestId("account-imputation-capital");
    }

    /**
     * Switches to counter-facing client preview mode ({@code Vista cliente}).
     */
    public void switchToClientView() {
        clickTestId("account-view-client");
        waitForVisible(byTestId("account-client-preview"));
    }

    /**
     * Switches back to merchant view mode ({@code Vista comercio}).
     */
    public void switchToStoreView() {
        clickTestId("account-view-store");
        waitForVisible(byTestId("account-imputation-card"));
    }

    /**
     * Checks whether the client-facing preview container is visible.
     *
     * @return {@code true} if {@code account-client-preview} is displayed
     */
    public boolean isClientPreviewVisible() {
        return isTestIdVisible("account-client-preview");
    }

    /**
     * Returns the text content inside the client-facing preview container.
     *
     * @return client preview text
     */
    public String getClientPreviewText() {
        return getTextTestId("account-client-preview");
    }

    /**
     * Checks whether the legal Art. 1257 imputation card is visible.
     *
     * @return {@code true} if visible
     */
    public boolean isImputationCardVisible() {
        return isTestIdVisible("account-imputation-card");
    }

    /**
     * Returns the {@code href} attribute of the statement WhatsApp link.
     *
     * @return WhatsApp URL string
     */
    public String getWhatsappHref() {
        return getAttributeTestId("account-whatsapp-btn", "href");
    }

    /**
     * Clicks the statement PDF export button.
     */
    public void clickPdfExport() {
        clickTestId("account-pdf-btn");
    }

    /**
     * Checks whether the empty clients state is displayed on the statements page.
     *
     * @return {@code true} if {@code account-statement-empty} is visible
     */
    public boolean isEmptyStateVisible() {
        return isTestIdVisible("account-statement-empty");
    }

    /**
     * Checks whether any purchase card is rendered on the account statement.
     *
     * @return {@code true} if one or more purchase cards are present
     */
    public boolean hasAnyPurchaseCard() {
        return !driver.findElements(PURCHASE_CARD_LOCATOR).isEmpty();
    }

    /**
     * Toggles the installment schedule drawer for a purchase on the account statement.
     *
     * @param ticketCode purchase ticket code
     */
    public void togglePurchaseSchedule(String ticketCode) {
        clickTestId("account-toggle-schedule-" + ticketCode);
        waitForVisible(byTestId("account-schedule-" + ticketCode));
    }

    /**
     * Checks whether the expanded schedule for a purchase is visible on the account statement.
     *
     * @param ticketCode purchase ticket code
     * @return {@code true} if visible
     */
    public boolean isPurchaseScheduleVisible(String ticketCode) {
        return isTestIdVisible("account-schedule-" + ticketCode);
    }

    /**
     * Returns the visible text inside an expanded purchase schedule container.
     *
     * @param ticketCode purchase ticket code
     * @return schedule text
     */
    public String getPurchaseScheduleText(String ticketCode) {
        return getTextTestId("account-schedule-" + ticketCode);
    }

    /**
     * Returns the visible text inside a purchase summary card on the account statement.
     *
     * @param ticketCode purchase ticket code
     * @return purchase card text
     */
    public String getPurchaseCardText(String ticketCode) {
        return getTextTestId("account-purchase-" + ticketCode);
    }
}
