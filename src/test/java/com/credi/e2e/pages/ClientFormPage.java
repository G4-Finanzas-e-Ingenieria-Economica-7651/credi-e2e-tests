package com.credi.e2e.pages;

import org.openqa.selenium.WebDriver;

/**
 * Page Object for Credit Registration and Edit Form
 * ({@code /store/clients/new}, {@code /store/clients/:id/edit}).
 */
public class ClientFormPage extends BasePage {

    /**
     * Creates a ClientFormPage bound to the given WebDriver.
     *
     * @param driver active WebDriver instance
     */
    public ClientFormPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the credit form submit button is visible.
     */
    public void waitForLoaded() {
        waitForVisible(byTestId("client-save-btn"));
    }

    /**
     * Fills Block 1 customer identification and portal username fields.
     *
     * @param docType document type ({@code DNI}, {@code CE}, {@code OTRO})
     * @param docNumber document number
     * @param firstName customer first names
     * @param lastName customer last names
     * @param phone mobile or WhatsApp phone number
     * @param address residential address
     * @param username client portal login username
     */
    public void fillIdentity(
            String docType,
            String docNumber,
            String firstName,
            String lastName,
            String phone,
            String address,
            String username) {
        selectTestIdByValue("client-doc-type-select", docType);
        typeTestId("client-doc-number-input", docNumber);
        typeTestId("client-first-name-input", firstName);
        typeTestId("client-last-name-input", lastName);
        typeTestId("client-phone-input", phone);
        typeTestId("client-address-input", address);
        typeTestId("client-username-input", username);
    }

    /**
     * Fills Blocks 2, 3, and 4 credit limits, rates, and Ley 27291 consent.
     *
     * @param currency currency code ({@code PEN} or {@code USD})
     * @param limit approved credit limit
     * @param maxInstallments maximum installment count ({@code 1..12})
     * @param compValue compensatory rate percentage
     * @param moraValue moratory rate percentage
     * @param acceptLaw27291 whether electronic Law 27291 consent is checked
     */
    public void fillCreditTerms(
            String currency,
            String limit,
            String maxInstallments,
            String compValue,
            String moraValue,
            boolean acceptLaw27291) {
        selectTestIdByValue("client-currency-select", currency);
        typeTestId("client-limit-input", limit);
        selectTestIdByValue("client-max-installments-select", maxInstallments);
        typeTestId("client-comp-value-input", compValue);
        typeTestId("client-mora-value-input", moraValue);
        setCheckbox("client-law27291-checkbox", acceptLaw27291);
    }

    /**
     * Switches compensatory rate type tab ({@code efectiva} or {@code nominal}).
     *
     * @param type rate type suffix ({@code efectiva} or {@code nominal})
     */
    public void selectCompRateType(String type) {
        clickTestId("client-comp-type-" + type);
    }

    /**
     * Selects the compensatory rate reference period.
     *
     * @param period rate period enum ({@code ANUAL}, {@code MENSUAL}, etc.)
     */
    public void selectCompPeriod(String period) {
        selectTestIdByValue("client-comp-period-select", period);
    }

    /**
     * Selects the compensatory nominal capitalization frequency by visible text fragment.
     *
     * @param optionTextFragment matching option text fragment (e.g. {@code cada 30})
     */
    public void selectCompCapitalization(String optionTextFragment) {
        selectTestIdByVisibleTextContaining("client-comp-cap-select", optionTextFragment);
    }

    /**
     * Updates the compensatory rate percentage input.
     *
     * @param value rate percent string
     */
    public void setCompRatePercent(String value) {
        typeTestId("client-comp-value-input", value);
    }

    /**
     * Updates the moratory rate percentage input.
     *
     * @param value moratory rate percent string
     */
    public void setMoraRatePercent(String value) {
        typeTestId("client-mora-value-input", value);
    }

    /**
     * Clicks the save button to submit the client credit registration form.
     */
    public void submit() {
        clickTestId("client-save-btn");
    }

    /**
     * Navigates to the installment simulator preloaded with current form parameters.
     */
    public void openSimulator() {
        clickTestId("client-simulate-btn");
        waitForUrlContains("/store/simulator");
    }

    /**
     * Returns the client update confirmation banner text when editing an existing client.
     *
     * @return update banner text
     */
    public String getUpdatedBannerText() {
        return getTextTestId("client-updated-banner");
    }

    /**
     * Returns the live 7-decimal equivalent TEM preview text.
     *
     * @return formatted TEM percentage text
     */
    public String getCompTemValue() {
        return getTextTestId("client-comp-tem-value");
    }

    /**
     * Returns the compensatory BCRP rate cap compliance status text.
     *
     * @return compensatory BCRP status message
     */
    public String getCompBcrpStatus() {
        return getTextTestId("client-comp-bcrp-status");
    }

    /**
     * Returns the moratory BCRP rate cap compliance status text.
     *
     * @return moratory BCRP status message
     */
    public String getMoraBcrpStatus() {
        return getTextTestId("client-mora-bcrp-status");
    }

    /**
     * Checks whether the Ley 27291 missing-consent validation error is visible.
     *
     * @return {@code true} if the Ley 27291 error is displayed
     */
    public boolean isLaw27291ErrorVisible() {
        waitForVisible(byTestId("client-law27291-error"));
        return isTestIdVisible("client-law27291-error");
    }

    /**
     * Returns the activation banner text after creating a client.
     *
     * @return created banner text
     */
    public String getCreatedBannerText() {
        return getTextTestId("client-created-banner");
    }

    /**
     * Returns the generated client portal temporary password.
     *
     * @return temporary password string
     */
    public String getTempPassword() {
        return getTextTestId("client-temp-password");
    }

    /**
     * Clicks the "Ver clientes" link inside the created banner and waits for the list page.
     */
    public void clickGoToList() {
        clickTestId("client-go-list-btn");
        waitForUrlContains("/store/clients");
    }

    /**
     * Returns the form error banner text.
     *
     * @return error alert message
     */
    public String getFormErrorText() {
        return getTextTestId("client-form-error");
    }

    /**
     * Opens a contextual field help popover by key and waits for visibility.
     *
     * @param fieldKey contextual help key
     */
    public void openFieldHelp(String fieldKey) {
        clickTestId("help-btn-" + fieldKey);
        waitForVisible(byTestId("help-popover-" + fieldKey));
    }

    /**
     * Returns the visible text of an open contextual field help popover.
     *
     * @param fieldKey contextual help key
     * @return popover content text
     */
    public String getFieldHelpPopoverText(String fieldKey) {
        return getTextTestId("help-popover-" + fieldKey);
    }

    /**
     * Closes an open contextual field help popover by key and waits for dismissal.
     *
     * @param fieldKey contextual help key
     */
    public void closeFieldHelp(String fieldKey) {
        clickTestId("help-close-" + fieldKey);
        waitForInvisible(byTestId("help-popover-" + fieldKey));
    }

    /**
     * Checks whether a per-field validation error paragraph is currently visible.
     *
     * @param errorTestId {@code data-testid} of the error message element
     * @return {@code true} when visible
     */
    public boolean isFieldErrorVisible(String errorTestId) {
        return isTestIdVisible(errorTestId);
    }

    /**
     * Reads the {@code aria-invalid} attribute of an input control.
     *
     * @param inputTestId {@code data-testid} of the input element
     * @return {@code aria-invalid} string value
     */
    public String getFieldAriaInvalid(String inputTestId) {
        return getAttributeTestId(inputTestId, "aria-invalid");
    }
}
