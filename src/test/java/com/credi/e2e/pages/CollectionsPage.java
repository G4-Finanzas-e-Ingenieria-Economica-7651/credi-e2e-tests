package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object for Collections and Legal Allocation ({@code /store/collections}).
 */
public class CollectionsPage extends BasePage {

    /**
     * Creates a CollectionsPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public CollectionsPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the collections cashbox badge and client selector are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("collections-cashbox-badge"));
        waitForVisible(byTestId("collections-client-select"));
    }

    /**
     * Filters the collection client dropdown using the search input box.
     *
     * @param query DNI or client name fragment
     */
    public void searchClient(String query) {
        typeTestId("collections-search-input", query);
    }

    /**
     * Selects a client from the collection selector matching the text fragment and waits for summary.
     *
     * @param textFragment client name or document number fragment
     * @throws IllegalArgumentException if no client option matches {@code textFragment}
     */
    public void selectClientContaining(String textFragment) {
        wait.until(d -> {
            WebElement el = d.findElement(byTestId("collections-client-select"));
            return new Select(el).getOptions().stream()
                    .anyMatch(opt -> opt.getText().contains(textFragment));
        });
        WebElement selectEl = waitForVisible(byTestId("collections-client-select"));
        Select select = new Select(selectEl);
        for (WebElement opt : select.getOptions()) {
            if (opt.getText().contains(textFragment)) {
                select.selectByValue(opt.getAttribute("value"));
                waitForInvisible(byTestId("collections-pending-loading"));
                wait.until(d -> isTestIdVisible("collections-summary-card")
                        || isTestIdVisible("collections-pending-empty"));
                return;
            }
        }
        throw new IllegalArgumentException("Collection client option not found containing: " + textFragment);
    }

    /**
     * Returns the {@code TOTAL A PAGAR HOY} hero value text.
     *
     * @return formatted total due text
     */
    public String getTotalDueText() {
        return getTextTestId("collections-total-due");
    }

    /**
     * Checks whether the collection amount input carries the {@code readonly} attribute.
     *
     * @return {@code true} if readonly
     */
    public boolean isAmountInputReadonly() {
        WebElement input = waitForVisible(byTestId("collections-amount-input"));
        return input.getAttribute("readonly") != null;
    }

    /**
     * Selects a payment tender tab ({@code EFECTIVO}, {@code YAPE_PLIN}, or {@code POS}) and waits for the
     * conditional operation number input to appear or disappear.
     *
     * @param method payment method enum suffix
     */
    public void selectMethod(String method) {
        clickTestId("collections-method-" + method);
        if ("EFECTIVO".equals(method)) {
            waitForInvisible(byTestId("collections-operation-input"));
        } else {
            waitForVisible(byTestId("collections-operation-input"));
        }
    }

    /**
     * Checks whether the conditional operation number input is currently visible.
     *
     * @return {@code true} if visible
     */
    public boolean isOperationInputVisible() {
        return isTestIdVisible("collections-operation-input");
    }

    /**
     * Enters the operation voucher number for digital/POS tenders.
     *
     * @param opNumber operation reference code
     */
    public void enterOperationNumber(String opNumber) {
        typeTestId("collections-operation-input", opNumber);
    }

    /**
     * Checks whether the Art. 1257 legal imputation card and its 3 allocation bars are visible.
     *
     * @return {@code true} if imputation card and all 3 bars are visible
     */
    public boolean isAllocationCardVisible() {
        return isTestIdVisible("collections-imputation-card")
                && isTestIdVisible("collections-bar-mora")
                && isTestIdVisible("collections-bar-comp")
                && isTestIdVisible("collections-bar-capital");
    }

    /**
     * Returns the full text of the Art. 1257 imputation preview card.
     *
     * @return imputation card text
     */
    public String getImputationCardText() {
        return getTextTestId("collections-imputation-card");
    }

    /**
     * Returns the projected available credit text after payment.
     *
     * @return formatted projected available credit
     */
    public String getProjectedAvailableText() {
        return getTextTestId("collections-projected-available");
    }

    /**
     * Clicks the submit collection and emit receipt button.
     */
    public void submitCollection() {
        clickTestId("collections-submit-btn");
    }

    /**
     * Returns the collection submission error banner text.
     *
     * @return submission error text
     */
    public String getSubmitErrorText() {
        return getTextTestId("collections-submit-error");
    }

    /**
     * Waits for and checks visibility of the emitted official payment receipt card.
     *
     * @return {@code true} when the receipt card is visible
     */
    public boolean isReceiptCardVisible() {
        waitForVisible(byTestId("collections-receipt-card"));
        return isTestIdVisible("collections-receipt-card");
    }

    /**
     * Returns the full text inside the emitted payment receipt card.
     *
     * @return receipt card text
     */
    public String getReceiptCardText() {
        waitForVisible(byTestId("collections-receipt-card"));
        return getTextTestId("collections-receipt-card");
    }

    /**
     * Returns the emitted readable receipt folio label (e.g. {@code Comprobante PAG-0002}).
     *
     * @return receipt code label text
     */
    public String getReceiptCodeText() {
        waitForVisible(byTestId("collections-receipt-code"));
        return getTextTestId("collections-receipt-code");
    }

    /**
     * Checks whether the empty pending collections state is displayed for an up-to-date client.
     *
     * @return {@code true} if {@code collections-pending-empty} is visible
     */
    public boolean isPendingEmptyVisible() {
        waitForVisible(byTestId("collections-pending-empty"));
        return isTestIdVisible("collections-pending-empty");
    }

    /**
     * Returns the text of the empty pending collections card.
     *
     * @return empty pending card text
     */
    public String getPendingEmptyText() {
        return getTextTestId("collections-pending-empty");
    }
}
