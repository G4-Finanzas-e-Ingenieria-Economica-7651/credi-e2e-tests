package com.credi.e2e.pages;

import java.util.Map;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object for Store Point of Sale ({@code /store/pos}).
 */
public class PosPage extends BasePage {

    /**
     * Creates a PosPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public PosPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the POS client selector and active product catalog are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("pos-client-select"));
        waitForVisible(byTestId("pos-product-list"));
    }

    /**
     * Selects a customer from the POS dropdown whose option label contains the given text.
     *
     * @param textFragment customer name or document fragment
     * @throws IllegalArgumentException if no client option matches {@code textFragment}
     */
    public void selectClientContaining(String textFragment) {
        wait.until(d -> {
            WebElement el = d.findElement(byTestId("pos-client-select"));
            return new Select(el).getOptions().stream()
                    .anyMatch(opt -> opt.getText().contains(textFragment));
        });
        WebElement selectEl = waitForVisible(byTestId("pos-client-select"));
        Select select = new Select(selectEl);
        for (WebElement opt : select.getOptions()) {
            if (opt.getText().contains(textFragment)) {
                select.selectByValue(opt.getAttribute("value"));
                return;
            }
        }
        throw new IllegalArgumentException("Client option not found containing: " + textFragment);
    }

    /**
     * Returns the selected client's available credit KPI text.
     *
     * @return formatted available credit
     */
    public String getAvailableCreditText() {
        return getTextTestId("pos-client-available");
    }

    /**
     * Checks whether the reactive POS online/offline connectivity badge is visible.
     *
     * @return {@code true} when {@code pos-online-badge} is displayed
     */
    public boolean isOnlineBadgeVisible() {
        return isTestIdVisible("pos-online-badge");
    }

    /**
     * Returns the text displayed inside the POS connectivity badge.
     *
     * @return badge text such as {@code En linea} or {@code Sin conexion}
     */
    public String getOnlineBadgeText() {
        return getTextTestId("pos-online-badge");
    }

    /**
     * Filters the active POS catalog list by product name, brand, or code.
     *
     * @param query search filter string
     */
    public void filterSearch(String query) {
        setInputValueWithEvents("pos-product-search-input", query == null ? "" : query);
    }

    /**
     * Clears the POS product search filter.
     */
    public void clearSearch() {
        filterSearch("");
    }

    /**
     * Selects a POS category filter chip.
     *
     * @param category category chip suffix (e.g. {@code Todos}, {@code Abarrotes})
     */
    public void selectCategory(String category) {
        clickTestId("pos-cat-" + category);
    }

    /**
     * Checks whether the blocked/inactive client alert banner is visible.
     *
     * @return {@code true} if the client-blocked alert is shown
     */
    public boolean isBlockedAlertVisible() {
        waitForVisible(byTestId("pos-client-blocked-alert"));
        return isTestIdVisible("pos-client-blocked-alert");
    }

    /**
     * Returns the visible text of a catalog product card in POS.
     *
     * @param productCode product code
     * @return product card text
     */
    public String getProductCardText(String productCode) {
        scrollToTestId("pos-product-card-" + productCode);
        return getTextTestId("pos-product-card-" + productCode);
    }

    /**
     * Adds one unit of the specified product to the POS cart and waits for its cart row.
     *
     * @param productCode product code (e.g. {@code ABA-001})
     */
    public void addProduct(String productCode) {
        scrollToTestId("pos-add-product-" + productCode);
        clickTestId("pos-add-product-" + productCode);
        waitForVisible(byTestId("pos-cart-item-" + productCode));
    }

    /**
     * Sets an explicit integer or decimal quantity in the cart input box for a product.
     *
     * @param productCode product code
     * @param quantity numeric string such as {@code 0.500}
     */
    public void setCartQuantity(String productCode, String quantity) {
        String testId = "pos-cart-qty-input-" + productCode;
        typeNumberAndBlur(testId, quantity);
    }

    /**
     * Returns the visible text of a cart line item including its formatted subtotal.
     *
     * @param productCode product code
     * @return cart row text
     */
    public String getCartItemText(String productCode) {
        return getTextTestId("pos-cart-item-" + productCode);
    }

    /**
     * Returns the formatted total credit amount shown in the POS cart.
     *
     * @return cart total text
     */
    public String getCartTotalText() {
        return getTextTestId("pos-cart-total");
    }

    /**
     * Returns the cart item count indicator text.
     *
     * @return cart count text
     */
    public String getCartCountText() {
        return getTextTestId("pos-cart-count");
    }

    /**
     * Increments the quantity of an item already in the POS cart.
     *
     * @param productCode product code
     */
    public void incrementProduct(String productCode) {
        clickTestId("pos-cart-inc-" + productCode);
    }

    /**
     * Checks whether the add-product button is enabled for the selected client.
     *
     * @param productCode product code
     * @return {@code true} if enabled
     */
    public boolean isAddProductEnabled(String productCode) {
        return isTestIdEnabled("pos-add-product-" + productCode);
    }

    /**
     * Checks whether the single end-of-cycle payment modality card button is enabled.
     *
     * @return {@code true} if {@code PAGO_UNICO} can be selected
     */
    public boolean isModalitySingleEnabled() {
        return isTestIdEnabled("pos-modality-single");
    }

    /**
     * Waits until the single-payment modality button becomes disabled due to cart constraints.
     */
    public void awaitModalitySingleDisabled() {
        wait.until(d -> !isTestIdEnabled("pos-modality-single"));
    }

    /**
     * Returns the explanatory note displayed when single payment is blocked.
     *
     * @return disabled single-pay note text
     */
    public String getSinglePayDisabledNoteText() {
        return getTextTestId("pos-single-pay-disabled-note");
    }

    /**
     * Checks whether the mixed exclusive-modality cart conflict alert is visible.
     *
     * @return {@code true} when {@code pos-modality-conflict-alert} is displayed
     */
    public boolean isModalityConflictVisible() {
        waitForVisible(byTestId("pos-modality-conflict-alert"));
        return isTestIdVisible("pos-modality-conflict-alert");
    }

    /**
     * Returns the mixed exclusive-modality conflict alert message.
     *
     * @return conflict alert text
     */
    public String getModalityConflictText() {
        return getTextTestId("pos-modality-conflict-alert");
    }

    /**
     * Selects single end-of-cycle payment modality ({@code PAGO_UNICO}).
     */
    public void selectModalitySingle() {
        clickTestId("pos-modality-single");
    }

    /**
     * Selects installment financing modality ({@code CUOTAS}) and chooses the installment count.
     *
     * @param months installment count string (e.g. {@code 2})
     */
    public void selectModalityInstallments(String months) {
        clickTestId("pos-modality-installments");
        selectTestIdByVisibleTextContaining("pos-installments-select", months + " cuotas");
    }

    /**
     * Checks whether the installments modality card button is enabled.
     *
     * @return {@code true} if installment modality can be selected
     */
    public boolean isModalityInstallmentsEnabled() {
        return isTestIdEnabled("pos-modality-installments");
    }

    /**
     * Waits until the installments modality button becomes disabled due to cart or client constraints.
     */
    public void awaitModalityInstallmentsDisabled() {
        wait.until(d -> !isTestIdEnabled("pos-modality-installments"));
    }

    /**
     * Returns the explanatory note displayed when installment modality is blocked.
     *
     * @return disabled modality note text
     */
    public String getModalityDisabledNoteText() {
        return getTextTestId("pos-modality-disabled-note");
    }

    /**
     * Checks whether the instant credit approval banner is visible.
     *
     * @return {@code true} if credit is approved
     */
    public boolean isApprovedBannerVisible() {
        waitForVisible(byTestId("pos-validation-ok"));
        return isTestIdVisible("pos-validation-ok");
    }

    /**
     * Returns the instant credit approval banner text.
     *
     * @return approval banner text
     */
    public String getApprovedBannerText() {
        return getTextTestId("pos-validation-ok");
    }

    /**
     * Checks whether the instant credit rejection banner is visible.
     *
     * @return {@code true} if credit limit is exceeded
     */
    public boolean isRejectedBannerVisible() {
        waitForVisible(byTestId("pos-validation-rejected"));
        return isTestIdVisible("pos-validation-rejected");
    }

    /**
     * Returns the credit rejection banner text including the exact excess amount.
     *
     * @return rejection banner text
     */
    public String getRejectedBannerText() {
        return getTextTestId("pos-validation-rejected");
    }

    /**
     * Checks whether the purchase submit button is enabled.
     *
     * @return {@code true} when purchase submission is allowed
     */
    public boolean isSubmitEnabled() {
        return isTestIdEnabled("pos-submit-btn");
    }

    /**
     * Clicks the register-credit-purchase submit button.
     */
    public void submitPurchase() {
        clickTestId("pos-submit-btn");
    }

    /**
     * Waits explicitly until the purchase confirmation banner becomes visible.
     */
    public void waitForPurchaseSuccess() {
        waitForVisible(byTestId("pos-purchase-success"));
    }

    /**
     * Waits for and returns the purchase confirmation banner text.
     *
     * @return purchase confirmation message
     */
    public String getPurchaseSuccessText() {
        return getTextTestId("pos-purchase-success");
    }

    /**
     * Checks whether the offline-queued purchase confirmation banner is visible.
     *
     * @return {@code true} when {@code pos-offline-queued-banner} is displayed
     */
    public boolean isOfflineQueuedBannerVisible() {
        waitForVisible(byTestId("pos-offline-queued-banner"));
        return isTestIdVisible("pos-offline-queued-banner");
    }

    /**
     * Returns the offline-queued sale confirmation banner text.
     *
     * @return queued confirmation message
     */
    public String getOfflineQueuedBannerText() {
        return getTextTestId("pos-offline-queued-banner");
    }

    /**
     * Cancels the active draft sale and resets the cart.
     */
    public void cancelSale() {
        clickTestId("pos-cancel-btn");
    }

    /**
     * Checks whether the empty cart placeholder is visible.
     *
     * @return {@code true} when cart is empty
     */
    public boolean isCartEmptyVisible() {
        waitForVisible(byTestId("pos-cart-empty"));
        return isTestIdVisible("pos-cart-empty");
    }

    /**
     * Checks whether the fixed operational clock badge is visible in the POS header.
     *
     * @return {@code true} when {@code pos-fixed-clock-badge} is displayed
     */
    public boolean isFixedClockBadgeVisible() {
        return isTestIdVisible("pos-fixed-clock-badge");
    }

    /**
     * Returns the fixed operational clock badge text.
     *
     * @return fixed clock badge text
     */
    public String getFixedClockBadgeText() {
        return getTextTestId("pos-fixed-clock-badge");
    }

    /**
     * Sets the zero-grace checkbox state under the installments modality and waits for recalculation.
     *
     * @param enabled {@code true} to apply cycle grace days, {@code false} for zero-grace mode
     */
    public void setApplyGracePeriod(boolean enabled) {
        setCheckbox("pos-grace-toggle", enabled);
    }

    /**
     * Returns the visible text inside the "En cuotas" modality card (showing installment amount).
     *
     * @return installments modality card text
     */
    public String getModalityInstallmentsText() {
        return getTextTestId("pos-modality-installments");
    }

    /**
     * Returns the first-installment date label displayed inside the POS installments dropdown option.
     *
     * @param months installment count (e.g. {@code 3})
     * @return matching option text
     */
    public String getInstallmentOptionText(String months) {
        return getSelectOptionTexts("pos-installments-select").stream()
                .filter(text -> text.contains(months + " cuotas"))
                .findFirst()
                .orElse("");
    }

    /**
     * Evaluates native HTML5 constraint validity and stepMismatch on a cart quantity input.
     *
     * @param productCode product code
     * @return map with {@code valid} and {@code stepMismatch} booleans
     */
    @SuppressWarnings("unchecked")
    public Map<String, Boolean> getCartInputValidity(String productCode) {
        WebElement input = waitForVisible(byTestId("pos-cart-qty-input-" + productCode));
        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return { valid: arguments[0].validity.valid, stepMismatch: arguments[0].validity.stepMismatch };",
                input);
        return (Map<String, Boolean>) raw;
    }

    /**
     * Checks whether the mobile sticky cart bar is currently visible.
     *
     * @return {@code true} when {@code pos-mobile-cart-bar} is displayed
     */
    public boolean isMobileCartBarVisible() {
        return isTestIdVisible("pos-mobile-cart-bar");
    }

    /**
     * Checks whether the mobile "Ver compra" jump button is visible.
     *
     * @return {@code true} when {@code pos-mobile-jump-cart-btn} is displayed
     */
    public boolean isMobileJumpCartBtnVisible() {
        return isTestIdVisible("pos-mobile-jump-cart-btn");
    }

    /**
     * Clicks the mobile sticky cart jump button to scroll smoothly to the cart panel.
     */
    public void clickMobileJumpToCart() {
        clickTestId("pos-mobile-jump-cart-btn");
    }

    /**
     * Waits until the live auto-synced offline purchase confirmation banner becomes visible.
     */
    public void waitForOfflineSyncedBanner() {
        waitForVisible(byTestId("pos-offline-synced-banner"));
    }

    /**
     * Returns the live auto-synced offline purchase banner text.
     *
     * @return synced banner text
     */
    public String getOfflineSyncedBannerText() {
        return getTextTestId("pos-offline-synced-banner");
    }

    /**
     * Checks whether the POS installment financial audit summary is visible.
     *
     * @return {@code true} if {@code pos-installment-audit-summary} is displayed
     */
    public boolean isInstallmentAuditSummaryVisible() {
        waitForVisible(byTestId("pos-installment-audit-summary"));
        return isTestIdVisible("pos-installment-audit-summary");
    }

    /**
     * Returns the full text of the POS installment financial audit summary.
     *
     * @return audit summary text
     */
    public String getInstallmentAuditSummaryText() {
        return getTextTestId("pos-installment-audit-summary");
    }

    /**
     * Returns the 7-decimal TEM text inside the POS installment audit summary.
     *
     * @return formatted TEM string
     */
    public String getAuditTemText() {
        return getTextTestId("pos-audit-tem");
    }

    /**
     * Returns the 7-decimal TCEA text inside the POS installment audit summary.
     *
     * @return formatted TCEA string
     */
    public String getAuditTceaText() {
        return getTextTestId("pos-audit-tcea");
    }

    /**
     * Expands the POS installment audit schedule table and waits for it to become visible.
     */
    public void expandAuditSchedule() {
        scrollToTestId("pos-audit-schedule-toggle");
        clickTestId("pos-audit-schedule-toggle");
        waitForVisible(byTestId("pos-audit-schedule-table"));
    }

    /**
     * Checks whether the expandable POS installment schedule table is visible.
     *
     * @return {@code true} when {@code pos-audit-schedule-table} is displayed
     */
    public boolean isAuditScheduleTableVisible() {
        return isTestIdVisible("pos-audit-schedule-table");
    }

    /**
     * Returns the visible text inside the expandable POS installment schedule table.
     *
     * @return schedule table text
     */
    public String getAuditScheduleTableText() {
        return getTextTestId("pos-audit-schedule-table");
    }

    /**
     * Checks whether the single-payment audit panel is visible in POS.
     *
     * @return {@code true} when {@code pos-single-payment-audit} is displayed
     */
    public boolean isSinglePaymentAuditVisible() {
        waitForVisible(byTestId("pos-single-payment-audit"));
        return isTestIdVisible("pos-single-payment-audit");
    }

    /**
     * Returns the visible text of the POS single-payment audit panel.
     *
     * @return single-payment audit text
     */
    public String getSinglePaymentAuditText() {
        return getTextTestId("pos-single-payment-audit");
    }

    /**
     * Checks whether the {@code Agotado} badge is rendered on a product card in POS.
     *
     * @param productCode product code
     * @return {@code true} when {@code pos-product-agotado-badge-*} is visible
     */
    public boolean isProductAgotadoBadgeVisible(String productCode) {
        waitForVisible(byTestId("pos-product-card-" + productCode));
        return isTestIdVisible("pos-product-agotado-badge-" + productCode);
    }

    /**
     * Returns the {@code title} tooltip attribute of the add-product button.
     *
     * @param productCode product code
     * @return button title attribute, or {@code null} if absent
     */
    public String getAddProductButtonTitle(String productCode) {
        return getAttributeTestId("pos-add-product-" + productCode, "title");
    }
}
