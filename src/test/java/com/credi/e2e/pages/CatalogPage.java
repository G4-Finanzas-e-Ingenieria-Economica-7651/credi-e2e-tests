package com.credi.e2e.pages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Page Object for Store Product and Service Catalog ({@code /store/catalog}).
 */
public class CatalogPage extends BasePage {

    private static final By PRODUCT_CARD_LOCATOR = By.cssSelector("[data-testid^='catalog-card-']");
    private static final By PRODUCT_IMG_LOCATOR = By.cssSelector("[data-testid^='catalog-card-'] img");
    private static final By STOCK_OPTION_LOCATOR = By.cssSelector("[data-testid^='catalog-stock-option-']");
    private static final By FORM_CONTROLS_LOCATOR = By.cssSelector("input, select, textarea, label");

    /**
     * Creates a CatalogPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public CatalogPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the catalog page and submit button are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("catalog-submit-btn"));
        wait.until(d -> isTestIdVisible("catalog-list") || isTestIdVisible("catalog-list-empty"));
    }

    /**
     * Types a search query into the catalog search input.
     *
     * @param query product code, description, or brand filter
     */
    public void search(String query) {
        setInputValueWithEvents("catalog-search-input", query == null ? "" : query);
    }

    /**
     * Clears the catalog search input.
     */
    public void clearSearch() {
        search("");
    }

    /**
     * Enters a product description into the product form without submitting.
     *
     * @param description product description text
     */
    public void enterDescription(String description) {
        typeTestId("catalog-description-input", description);
    }

    /**
     * Clicks the curated stock photo search button.
     */
    public void clickStockPhotoSearch() {
        clickTestId("catalog-stock-search-btn");
    }

    /**
     * Waits until the curated stock photo suggestion grid is visible.
     */
    public void waitForStockResults() {
        waitForVisible(byTestId("catalog-stock-results"));
    }

    /**
     * Checks whether curated stock photo suggestions are currently displayed.
     *
     * @return {@code true} when {@code catalog-stock-results} is visible
     */
    public boolean hasStockResults() {
        return isTestIdVisible("catalog-stock-results");
    }

    /**
     * Returns the count of displayed stock photo suggestion cards.
     *
     * @return number of rendered {@code catalog-stock-option-*} buttons
     */
    public int getStockOptionCount() {
        return driver.findElements(STOCK_OPTION_LOCATOR).size();
    }

    /**
     * Selects a stock photo suggestion card by zero-based index and waits for the image preview.
     *
     * @param index zero-based suggestion index
     */
    public void selectStockOption(int index) {
        clickTestId("catalog-stock-option-" + index);
        waitForVisible(byTestId("catalog-image-preview"));
    }

    /**
     * Checks whether the product image preview thumbnail is visible in the form.
     *
     * @return {@code true} if {@code catalog-image-preview} is displayed
     */
    public boolean isImagePreviewVisible() {
        return isTestIdVisible("catalog-image-preview");
    }

    /**
     * Returns the {@code currentSrc} or {@code src} of the form image preview thumbnail.
     *
     * @return preview image source URL
     */
    public String getImagePreviewSrc() {
        WebElement img = waitForVisible(byTestId("catalog-image-preview"));
        String current = img.getAttribute("currentSrc");
        return current != null && !current.isBlank() ? current : img.getAttribute("src");
    }

    /**
     * Sets the single end-of-month payment checkbox state explicitly.
     *
     * @param allow {@code true} to allow single end-of-month payment
     */
    public void setAllowsSinglePayment(boolean allow) {
        setCheckbox("catalog-single-pay-checkbox", allow);
    }

    /**
     * Creates a new product by searching and selecting a curated stock photo by description name.
     *
     * @param code unique product code
     * @param unit unit of measure label
     * @param description product description used to search stock photos
     * @param category product category label
     * @param brand commercial brand
     * @param provider optional supplier name
     * @param cashPrice cash price string
     * @param creditPrice credit list price string
     * @param allowSinglePay whether single end-of-month payment is permitted
     * @param allowInstallments whether installment financing is permitted
     */
    public void createProductWithStockPhoto(
            String code,
            String unit,
            String description,
            String category,
            String brand,
            String provider,
            String cashPrice,
            String creditPrice,
            boolean allowSinglePay,
            boolean allowInstallments) {
        typeTestId("catalog-code-input", code);
        selectTestIdByValue("catalog-unit-select", unit);
        enterDescription(description);
        waitForStockResults();
        selectStockOption(0);
        selectTestIdByValue("catalog-category-select", category);
        typeTestId("catalog-brand-input", brand);
        typeTestId("catalog-provider-input", provider);
        typeTestId("catalog-cash-input", cashPrice);
        typeTestId("catalog-credit-input", creditPrice);
        setAllowsSinglePayment(allowSinglePay);
        setCheckbox("catalog-installments-checkbox", allowInstallments);
        clickTestId("catalog-submit-btn");
    }

    /**
     * Cancels product editing mode and resets the catalog form.
     */
    public void cancelEdit() {
        clickTestId("catalog-cancel-edit-btn");
    }

    /**
     * Returns all product codes currently rendered in the catalog list.
     *
     * @return list of product codes
     */
    public List<String> getVisibleProductCodes() {
        List<WebElement> cards = driver.findElements(PRODUCT_CARD_LOCATOR);
        List<String> codes = new ArrayList<>(cards.size());
        for (WebElement card : cards) {
            String testId = card.getAttribute("data-testid");
            if (testId != null && testId.startsWith("catalog-card-")) {
                codes.add(testId.substring("catalog-card-".length()));
            }
        }
        return codes;
    }

    /**
     * Scrolls through all visible product card images so lazy thumbnails load and returns any
     * image diagnostics failing {@code complete && naturalWidth > 0 && !currentSrc.endsWith(".svg")}.
     *
     * @return list of invalid image failure messages, empty when all product images loaded cleanly
     */
    public List<String> findInvalidProductImages() {
        List<WebElement> images = driver.findElements(PRODUCT_IMG_LOCATOR);
        List<String> failures = new ArrayList<>();
        JavascriptExecutor js = (JavascriptExecutor) driver;
        for (WebElement img : images) {
            scrollElementIntoView(img);
            try {
                wait.until(d -> Boolean.TRUE.equals(js.executeScript(
                        "const el = arguments[0]; return Boolean(el.complete && el.naturalWidth > 0);",
                        img)));
            } catch (Exception ignored) {
                // Fall through to capture the failing state details below.
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> info = (Map<String, Object>) js.executeScript(
                    "const el = arguments[0]; return {"
                            + "complete: Boolean(el.complete),"
                            + "naturalWidth: Number(el.naturalWidth || 0),"
                            + "currentSrc: String(el.currentSrc || el.src || ''),"
                            + "alt: String(el.alt || '')"
                            + "};",
                    img);
            boolean complete = Boolean.TRUE.equals(info.get("complete"));
            long width = ((Number) info.get("naturalWidth")).longValue();
            String src = String.valueOf(info.get("currentSrc"));
            String alt = String.valueOf(info.get("alt"));
            if (!complete || width <= 0 || src.toLowerCase(Locale.ROOT).endsWith(".svg")) {
                failures.add(alt + " -> complete=" + complete + ", width=" + width + ", src=" + src);
            }
        }
        return failures;
    }

    /**
     * Returns the {@code currentSrc} of the thumbnail rendered inside a specific product card.
     *
     * @param code product code
     * @return resolved image source URL
     */
    public String getProductCardImageSrc(String code) {
        WebElement card = waitForVisible(byTestId("catalog-card-" + code));
        WebElement img = card.findElement(By.tagName("img"));
        scrollElementIntoView(img);
        wait.until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                "const el = arguments[0]; return Boolean(el.complete && el.naturalWidth > 0);", img)));
        String current = img.getAttribute("currentSrc");
        return current != null && !current.isBlank() ? current : img.getAttribute("src");
    }

    /**
     * Clicks a status filter tab ({@code ACTIVO}, {@code AGOTADO}, {@code BAJA}, or {@code TODOS}/{@code ALL}).
     *
     * @param status status filter key
     */
    public void filterStatus(String status) {
        String normalized = "ALL".equalsIgnoreCase(status) ? "TODOS" : status.toUpperCase(Locale.ROOT);
        clickTestId("catalog-status-" + normalized);
    }

    /**
     * Returns the visible label of a status filter tab including its live item count.
     *
     * @param status status filter key ({@code ACTIVO}, {@code AGOTADO}, {@code BAJA}, or {@code TODOS}/{@code ALL})
     * @return tab button text
     */
    public String getStatusTabText(String status) {
        String normalized = "ALL".equalsIgnoreCase(status) ? "TODOS" : status.toUpperCase(Locale.ROOT);
        return getTextTestId("catalog-status-" + normalized);
    }

    /**
     * Returns whether the catalog pagination bar is visible.
     *
     * @return {@code true} when {@code catalog-pagination} is displayed
     */
    public boolean isPaginationVisible() {
        return isTestIdVisible("catalog-pagination");
    }

    /**
     * Returns the pagination indicator text (e.g. {@code Pagina 1 de 4}).
     *
     * @return pagination indicator label
     */
    public String getPageIndicatorText() {
        return getTextTestId("catalog-page-indicator");
    }

    /**
     * Advances to the next catalog page.
     */
    public void goToNextPage() {
        clickTestId("catalog-page-next");
    }

    /**
     * Returns to the previous catalog page.
     */
    public void goToPreviousPage() {
        clickTestId("catalog-page-prev");
    }

    /**
     * Clicks a category filter chip.
     *
     * @param category category chip suffix (e.g. {@code Todos}, {@code Abarrotes})
     */
    public void filterCategory(String category) {
        clickTestId("catalog-cat-" + category);
    }

    /**
     * Selects either {@code ACTIVO} only ({@code false}) or {@code TODOS} ({@code true}) via status tabs.
     *
     * @param show {@code true} to view all statuses, {@code false} to view active items only
     */
    public void setShowInactive(boolean show) {
        filterStatus(show ? "TODOS" : "ACTIVO");
    }

    /**
     * Fills and submits the catalog product creation or edit form.
     *
     * @param code unique product code
     * @param unit unit of measure label matching the select option
     * @param description product description
     * @param category category label matching the select option
     * @param brand commercial brand
     * @param provider supplier name
     * @param cashPrice cash price string
     * @param creditPrice credit price string
     * @param allowInstallments whether installment financing is permitted
     */
    public void createOrUpdateProduct(
            String code,
            String unit,
            String description,
            String category,
            String brand,
            String provider,
            String cashPrice,
            String creditPrice,
            boolean allowInstallments) {
        typeTestId("catalog-code-input", code);
        selectTestIdByValue("catalog-unit-select", unit);
        typeTestId("catalog-description-input", description);
        selectTestIdByValue("catalog-category-select", category);
        typeTestId("catalog-brand-input", brand);
        typeTestId("catalog-provider-input", provider);
        typeTestId("catalog-cash-input", cashPrice);
        typeTestId("catalog-credit-input", creditPrice);
        setCheckbox("catalog-installments-checkbox", allowInstallments);
        clickTestId("catalog-submit-btn");
    }

    /**
     * Returns the form confirmation success banner text.
     *
     * @return success message text
     */
    public String getFormSuccessText() {
        return getTextTestId("catalog-form-success");
    }

    /**
     * Returns the form validation or API error banner text.
     *
     * @return error message text
     */
    public String getFormErrorText() {
        return getTextTestId("catalog-form-error");
    }

    /**
     * Checks whether a product card for the given code is currently visible.
     *
     * @param code product code
     * @return {@code true} if visible in the catalog list
     */
    public boolean isProductCardVisible(String code) {
        return isTestIdVisible("catalog-card-" + code);
    }

    /**
     * Waits until a product card for the given code appears in the catalog list.
     *
     * @param code product code
     */
    public void waitForProductCardVisible(String code) {
        waitForVisible(byTestId("catalog-card-" + code));
    }

    /**
     * Waits explicitly until a product card appears in the catalog list and verifies its visibility.
     *
     * @param code product code
     * @return {@code true} once the product card is visible
     */
    public boolean awaitProductCardVisible(String code) {
        waitForProductCardVisible(code);
        return isProductCardVisible(code);
    }

    /**
     * Waits explicitly until a product card is removed from the visible catalog list.
     *
     * @param code product code
     * @return {@code true} once the product card is no longer visible
     */
    public boolean awaitProductCardInvisible(String code) {
        waitForInvisible(byTestId("catalog-card-" + code));
        return !isProductCardVisible(code);
    }

    /**
     * Returns the visible text inside a product card.
     *
     * @param code product code
     * @return product card text
     */
    public String getProductCardText(String code) {
        return getTextTestId("catalog-card-" + code);
    }

    /**
     * Loads a product into the right-hand form for editing.
     *
     * @param code product code
     */
    public void editProduct(String code) {
        clickTestId("catalog-edit-btn-" + code);
    }

    /**
     * Marks an active product as out of stock ({@code AGOTADO}).
     *
     * @param code product code
     */
    public void markProductAgotado(String code) {
        clickTestId("catalog-mark-agotado-btn-" + code);
    }

    /**
     * Restocks an out-of-stock ({@code AGOTADO}) product back to {@code ACTIVO}.
     *
     * @param code product code
     */
    public void restockProduct(String code) {
        clickTestId("catalog-restock-btn-" + code);
    }

    /**
     * Toggles a product status between active/out-of-stock and deactivated.
     *
     * @param code product code
     */
    public void toggleProductStatus(String code) {
        clickTestId("catalog-toggle-status-btn-" + code);
    }

    /**
     * Returns the status badge text rendered on a product card.
     *
     * @param code product code
     * @return status badge label
     */
    public String getProductStatusBadgeText(String code) {
        return getTextTestId("catalog-status-badge-" + code);
    }

    /**
     * Waits until a product card displays the expected status badge text, tolerating list DOM reloads.
     *
     * @param code product code
     * @param expectedStatusText expected status text (e.g. {@code De baja} or {@code Activo})
     */
    public void waitForProductStatusText(String code, String expectedStatusText) {
        By locator = byTestId("catalog-card-" + code);
        wait.until(d -> {
            WebElement card = d.findElement(locator);
            return card.isDisplayed() && card.getText().contains(expectedStatusText);
        });
    }

    /**
     * Returns the explanatory out-of-scope note stating no stock or IGV taxes are tracked.
     *
     * @return scope note text
     */
    public String getScopeNoteText() {
        return getTextTestId("catalog-scope-note");
    }

    /**
     * Inspects all form inputs, selects, textareas, and labels for stock/inventory or IGV/tax fields.
     *
     * @return {@code true} if any stock, inventory, IGV, or tax control or label is present
     */
    public boolean hasStockOrTaxInputs() {
        List<WebElement> controls = driver.findElements(FORM_CONTROLS_LOCATOR);
        for (WebElement control : controls) {
            String combined = String.join(" ",
                    safeLower(control.getAttribute("id")),
                    safeLower(control.getAttribute("name")),
                    safeLower(control.getAttribute("formcontrolname")),
                    safeLower(control.getAttribute("placeholder")),
                    safeLower(control.getAttribute("aria-label")),
                    safeLower(control.getText()));
            if (combined.contains("stock")
                    || combined.contains("inventario")
                    || combined.contains("igv")
                    || combined.contains("impuesto")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether any catalog product card is currently rendered.
     *
     * @return {@code true} if at least one product card exists
     */
    public boolean hasAnyProductCard() {
        return !driver.findElements(PRODUCT_CARD_LOCATOR).isEmpty();
    }

    /**
     * Returns the full text of the visible catalog list, or empty string if empty state is displayed.
     *
     * @return catalog list text
     */
    public String getCatalogListText() {
        if (isTestIdVisible("catalog-list")) {
            return getTextTestId("catalog-list");
        }
        return "";
    }

    /**
     * Checks whether the catalog empty state banner is displayed.
     *
     * @return {@code true} when {@code catalog-list-empty} is visible
     */
    public boolean isEmptyStateVisible() {
        return isTestIdVisible("catalog-list-empty");
    }

    private String safeLower(String raw) {
        return raw == null ? "" : raw.toLowerCase(Locale.ROOT);
    }
}
