package com.credi.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Client Portal views
 * ({@code /client/account}, {@code /client/purchases}, {@code /client/payments}).
 */
public class ClientPortalPage extends BasePage {

    private static final By RECEIPT_BTN_LOCATOR = By.cssSelector("[data-testid^='client-payment-receipt-btn-']");

    /**
     * Creates a ClientPortalPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public ClientPortalPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the client portal home greeting is loaded.
     */
    public void waitForAccountLoaded() {
        waitForVisible(byTestId("client-greeting"));
    }

    /**
     * Returns the personalized greeting text.
     *
     * @return greeting heading text
     */
    public String getGreetingText() {
        return getTextTestId("client-greeting");
    }

    /**
     * Returns the store context label shown above the client greeting.
     *
     * @return store context subtitle text
     */
    public String getStoreLabelText() {
        return getTextTestId("client-store-label");
    }

    /**
     * Returns the full text inside the warm-cream "Debes pagar hoy" hero card.
     *
     * @return due-today card text
     */
    public String getDueTodayCardText() {
        return getTextTestId("client-due-today-card");
    }

    /**
     * Returns the full text inside the "Credito disponible" card.
     *
     * @return available-credit card text
     */
    public String getAvailableCardText() {
        return getTextTestId("client-available-card");
    }

    /**
     * Returns the total due today hero figure text.
     *
     * @return formatted total due amount
     */
    public String getTotalDueText() {
        return getTextTestId("client-total-due");
    }

    /**
     * Returns the available credit figure text.
     *
     * @return formatted available credit amount
     */
    public String getAvailableCreditText() {
        return getTextTestId("client-available-credit");
    }

    /**
     * Checks whether the contracted credit terms card is visible.
     *
     * @return {@code true} if {@code client-conditions-card} is displayed
     */
    public boolean isConditionsCardVisible() {
        return isTestIdVisible("client-conditions-card");
    }

    /**
     * Returns the full text inside the contracted credit terms card.
     *
     * @return conditions card text
     */
    public String getConditionsCardText() {
        return getTextTestId("client-conditions-card");
    }

    /**
     * Clicks the download statement PDF button on the client home page.
     */
    public void clickDownloadPdf() {
        clickTestId("client-download-pdf-btn");
    }

    /**
     * Navigates from Mi Cuenta to Mis Compras via the summary link.
     */
    public void goToPurchases() {
        clickTestId("client-view-purchases-link");
        waitForUrlContains("/client/purchases");
    }

    /**
     * Filters client purchases by modality chip ({@code TODAS}, {@code CUOTAS}, or {@code PAGO_UNICO}) and waits
     * until the chip reports selected state.
     *
     * @param modality modality chip suffix
     */
    public void filterPurchases(String modality) {
        String testId = "client-purchases-filter-" + modality;
        clickTestId(testId);
        wait.until(d -> "true".equals(d.findElement(byTestId(testId)).getAttribute("aria-selected")));
    }

    /**
     * Waits for and checks visibility of the client purchases list or empty state.
     *
     * @return {@code true} if list or empty state is displayed
     */
    public boolean isPurchasesListVisible() {
        wait.until(d -> isTestIdVisible("client-purchases-list") || isTestIdVisible("client-purchases-empty"));
        return isTestIdVisible("client-purchases-list") || isTestIdVisible("client-purchases-empty");
    }

    /**
     * Checks whether a specific purchase card is currently visible on {@code /client/purchases}.
     *
     * @param ticketCode purchase ticket code (e.g. {@code REC-8102})
     * @return {@code true} if visible
     */
    public boolean isPurchaseCardVisible(String ticketCode) {
        return isTestIdVisible("client-purchase-card-" + ticketCode);
    }

    /**
     * Waits explicitly until a specific purchase card is visible on {@code /client/purchases}.
     *
     * @param ticketCode purchase ticket code (e.g. {@code REC-8102})
     * @return {@code true} once the card is displayed
     */
    public boolean awaitPurchaseCardVisible(String ticketCode) {
        waitForVisible(byTestId("client-purchase-card-" + ticketCode));
        return isPurchaseCardVisible(ticketCode);
    }

    /**
     * Waits explicitly until a specific purchase card disappears from {@code /client/purchases}.
     *
     * @param ticketCode purchase ticket code (e.g. {@code REC-8840})
     * @return {@code true} once the card is no longer visible
     */
    public boolean awaitPurchaseCardInvisible(String ticketCode) {
        waitForInvisible(byTestId("client-purchase-card-" + ticketCode));
        return !isPurchaseCardVisible(ticketCode);
    }

    /**
     * Expands the installment schedule drawer for a purchase on {@code /client/purchases}.
     *
     * @param ticketCode purchase ticket code
     */
    public void expandPurchaseSchedule(String ticketCode) {
        clickTestId("client-purchase-expand-" + ticketCode);
        waitForVisible(byTestId("client-purchase-schedule-" + ticketCode));
    }

    /**
     * Checks whether a purchase's expanded installment schedule is visible.
     *
     * @param ticketCode purchase ticket code
     * @return {@code true} if visible
     */
    public boolean isPurchaseScheduleVisible(String ticketCode) {
        return isTestIdVisible("client-purchase-schedule-" + ticketCode);
    }

    /**
     * Waits for and checks visibility of the client payments list or empty state.
     *
     * @return {@code true} if payments list or empty state is displayed
     */
    public boolean isPaymentsListVisible() {
        wait.until(d -> isTestIdVisible("client-payments-list") || isTestIdVisible("client-payments-empty"));
        return isTestIdVisible("client-payments-list") || isTestIdVisible("client-payments-empty");
    }

    /**
     * Opens the printable receipt native {@code <dialog>} for the first payment card.
     */
    public void openFirstPaymentReceipt() {
        click(RECEIPT_BTN_LOCATOR);
        waitForDialogOpen("client-payment-receipt-modal");
    }

    /**
     * Checks whether the client payment receipt native {@code <dialog>} is open.
     *
     * @return {@code true} when open
     */
    public boolean isReceiptModalOpen() {
        return isDialogOpen("client-payment-receipt-modal");
    }

    /**
     * Closes the client payment receipt native {@code <dialog>} and waits until it closes.
     */
    public void closePaymentReceiptModal() {
        clickTestId("client-payment-close-btn");
        waitForDialogClosed("client-payment-receipt-modal");
    }

    /**
     * Returns whether the "Por vencer" upcoming card is visible.
     *
     * @return {@code true} if the upcoming card is displayed
     */
    public boolean isUpcomingCardVisible() {
        return isTestIdVisible("client-upcoming-card");
    }

    /**
     * Returns the visible text of the "Por vencer" upcoming card (label and due date).
     *
     * @return upcoming card text
     */
    public String getUpcomingCardText() {
        return getTextTestId("client-upcoming-card");
    }

    /**
     * Returns the upcoming total amount text.
     *
     * @return formatted upcoming total
     */
    public String getUpcomingTotalText() {
        return getTextTestId("client-upcoming-total");
    }
}
