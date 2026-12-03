package com.credi.e2e.pages;

import java.util.List;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object for Monthly Cutoff Lists ({@code /store/cutoffs}).
 */
public class CutoffsPage extends BasePage {

    /**
     * Creates a CutoffsPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public CutoffsPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the cycle selector and cutoff client list or empty state are loaded.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("cutoffs-cycle-select"));
        wait.until(d -> isTestIdVisible("cutoffs-client-list") || isTestIdVisible("cutoffs-list-empty"));
    }

    /**
     * Selects a billing cycle option whose label matches the given text fragment.
     *
     * @param cycleFragment cycle label fragment (e.g. {@code 25/10/2026})
     */
    public void selectCycleContaining(String cycleFragment) {
        selectTestIdByVisibleTextContaining("cutoffs-cycle-select", cycleFragment);
        waitForLoaded();
    }

    /**
     * Triggers manual cutoff generation and waits until generation completes with feedback or error.
     */
    public void generateCutoffs() {
        clickTestId("cutoffs-generate-btn");
        wait.until(d -> isTestIdEnabled("cutoffs-generate-btn")
                && (isTestIdVisible("cutoffs-generate-banner") || isTestIdVisible("cutoffs-generate-error")));
    }

    /**
     * Waits for and checks visibility of the cutoff generation feedback banner.
     *
     * @return {@code true} if the generation banner is displayed
     */
    public boolean isGenerateBannerVisible() {
        waitForVisible(byTestId("cutoffs-generate-banner"));
        return isTestIdVisible("cutoffs-generate-banner");
    }

    /**
     * Returns the generated cutoff lists count KPI text.
     *
     * @return lists count string
     */
    public String getCountText() {
        return getTextTestId("cutoffs-count");
    }

    /**
     * Returns the total receivable KPI monetary text.
     *
     * @return formatted total receivable string
     */
    public String getTotalReceivableText() {
        return getTextTestId("cutoffs-total-receivable");
    }

    /**
     * Selects a client row from the cutoff overview and waits for the detail card.
     *
     * @param clientCode client code (e.g. {@code CLI-001})
     */
    public void selectCutoffRow(String clientCode) {
        clickTestId("cutoff-row-" + clientCode);
        waitForVisible(byTestId("cutoff-detail-card"));
    }

    /**
     * Checks whether a client row is visible in the current cutoff cycle list.
     *
     * @param clientCode client code
     * @return {@code true} if visible
     */
    public boolean isCutoffRowVisible(String clientCode) {
        return isTestIdVisible("cutoff-row-" + clientCode);
    }

    /**
     * Returns the selected cutoff detail client header text.
     *
     * @return client full name text
     */
    public String getDetailClientText() {
        return getTextTestId("cutoff-detail-client");
    }

    /**
     * Returns the selected cutoff detail status badge text.
     *
     * @return status badge text
     */
    public String getDetailStatusText() {
        return getTextTestId("cutoff-detail-status");
    }

    /**
     * Returns the selected cutoff detail total payable text.
     *
     * @return formatted total payable
     */
    public String getDetailTotalText() {
        return getTextTestId("cutoff-detail-total");
    }

    /**
     * Checks whether the dashed separate moratory interest block is visible.
     *
     * @return {@code true} if {@code cutoff-detail-mora} is displayed
     */
    public boolean isDetailMoraVisible() {
        return isTestIdVisible("cutoff-detail-mora");
    }

    /**
     * Returns the text inside the separate moratory interest block.
     *
     * @return moratory interest section text
     */
    public String getDetailMoraText() {
        return getTextTestId("cutoff-detail-mora");
    }

    /**
     * Returns the itemized purchase/installment lines text in the cutoff detail.
     *
     * @return cutoff items container text
     */
    public String getDetailItemsText() {
        return getTextTestId("cutoff-detail-items");
    }

    /**
     * Checks whether the WhatsApp export button is visible.
     *
     * @return {@code true} if visible
     */
    public boolean isWhatsappLinkVisible() {
        return isTestIdVisible("cutoffs-whatsapp-btn");
    }

    /**
     * Returns the {@code href} attribute of the WhatsApp click-to-chat link.
     *
     * @return WhatsApp URL string
     */
    public String getWhatsappHref() {
        return getAttributeTestId("cutoffs-whatsapp-btn", "href");
    }

    /**
     * Clicks the cutoff PDF export button.
     */
    public void clickPdfExport() {
        clickTestId("cutoffs-pdf-btn");
    }

    /**
     * Returns the currently selected cycle option {@code value} attribute.
     *
     * @return selected cycle ISO string
     */
    public String getSelectedCycleValue() {
        return getAttributeTestId("cutoffs-cycle-select", "value");
    }

    /**
     * Returns all cycle option {@code value} strings present in the cycle selector.
     *
     * @return list of cycle option values
     */
    public List<String> getCycleOptionValues() {
        WebElement el = waitForVisible(byTestId("cutoffs-cycle-select"));
        return new Select(el).getOptions().stream()
                .map(opt -> opt.getAttribute("value"))
                .toList();
    }

    /**
     * Selects a cycle option whose {@code value} starts with the specified {@code YYYY-MM-DD} date.
     *
     * @param isoDate {@code YYYY-MM-DD} cycle date prefix
     * @throws IllegalArgumentException if no cycle option matches {@code isoDate}
     */
    public void selectCycleStartingWith(String isoDate) {
        wait.until(d -> {
            WebElement el = d.findElement(byTestId("cutoffs-cycle-select"));
            return new Select(el).getOptions().stream()
                    .anyMatch(opt -> {
                        String val = opt.getAttribute("value");
                        return val != null && val.startsWith(isoDate);
                    });
        });
        WebElement selectEl = waitForVisible(byTestId("cutoffs-cycle-select"));
        Select select = new Select(selectEl);
        for (WebElement opt : select.getOptions()) {
            String val = opt.getAttribute("value");
            if (val != null && val.startsWith(isoDate)) {
                select.selectByValue(val);
                waitForLoaded();
                return;
            }
        }
        throw new IllegalArgumentException("Cycle option not found starting with: " + isoDate);
    }

    /**
     * Returns the dynamic label text of the cutoff generate/update button.
     *
     * @return generate button label
     */
    public String getGenerateButtonText() {
        return getTextTestId("cutoffs-generate-btn");
    }

    /**
     * Returns the feedback banner text after generating or updating cutoffs.
     *
     * @return generate feedback banner text
     */
    public String getGenerateBannerText() {
        return getTextTestId("cutoffs-generate-banner");
    }

    /**
     * Checks whether the cutoff generation error alert is visible.
     *
     * @return {@code true} when {@code cutoffs-generate-error} is displayed
     */
    public boolean isGenerateErrorVisible() {
        waitForVisible(byTestId("cutoffs-generate-error"));
        return isTestIdVisible("cutoffs-generate-error");
    }

    /**
     * Returns the cutoff generation error alert text.
     *
     * @return generate error text
     */
    public String getGenerateErrorText() {
        return getTextTestId("cutoffs-generate-error");
    }

    /**
     * Checks whether the overdue compensatory interest block is visible in the cutoff detail.
     *
     * @return {@code true} when {@code cutoff-detail-overdue-comp} is displayed
     */
    public boolean isDetailOverdueCompVisible() {
        return isTestIdVisible("cutoff-detail-overdue-comp");
    }

    /**
     * Returns the text inside the overdue compensatory interest block of the cutoff detail.
     *
     * @return overdue compensatory interest text
     */
    public String getDetailOverdueCompText() {
        return getTextTestId("cutoff-detail-overdue-comp");
    }
}
