package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.ClientsListPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.PosPage;
import com.credi.e2e.pages.ShellPage;
import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for Counter Credit Sale (POS) across single-payment, installment, credit-limit,
 * blocked-client, and modality-restriction scenarios without mutating CLI-001.
 */
@Order(5)
@DisplayName("5. Counter Credit Sale (POS) E2E")
class CounterCreditSaleE2ETest extends BaseE2ETest {

    private static final Pattern LINE_PATTERN = Pattern.compile("L[íi]nea\\s+S/\\s*([0-9,]+\\.\\d{2})");
    private static final Pattern DEBT_PATTERN = Pattern.compile("Deuda\\s+S/\\s*([0-9,]+\\.\\d{2})");

    private BigDecimal parseMoney(String raw) {
        String cleaned = raw.replace("S/", "")
                .replace("US$", "")
                .replace(",", "")
                .trim();
        return new BigDecimal(cleaned);
    }

    private BigDecimal extractAmount(Pattern pattern, String text, String label) {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) {
            throw new IllegalStateException("Missing amount for '" + label + "' in: " + text);
        }
        return new BigDecimal(matcher.group(1).replace(",", ""));
    }

    /**
     * Positive POS credit purchase tests executed on CLI-002 to preserve CLI-001 balances.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies single-payment and installment credit sales on CLI-002 update Line/Debt/Available cards accurately.
         */
        @Test
        void shouldCompleteSingleAndInstallmentSalesOnCli002() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ClientsListPage clientsPage = new ClientsListPage(driver);
            clientsPage.waitForLoaded();
            String initialCardText = clientsPage.getClientCardText("CLI-002");
            BigDecimal initialLimit = extractAmount(LINE_PATTERN, initialCardText, "Linea");
            BigDecimal initialDebt = extractAmount(DEBT_PATTERN, initialCardText, "Deuda");

            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");
            String initialAvailableStr = posPage.getAvailableCreditText();
            BigDecimal initialAvailable = parseMoney(initialAvailableStr);

            // Act
            posPage.filterSearch("ABA-001");
            posPage.addProduct("ABA-001");
            posPage.selectModalitySingle();
            boolean singleApproved = posPage.isApprovedBannerVisible();
            String singleApprovedBanner = posPage.getApprovedBannerText();
            posPage.submitPurchase();
            String singleSuccessText = posPage.getPurchaseSuccessText();
            wait.until(d -> !posPage.getAvailableCreditText().equals(initialAvailableStr));
            String availableAfterSingleStr = posPage.getAvailableCreditText();
            BigDecimal availableAfterSingle = parseMoney(availableAfterSingleStr);

            posPage.filterSearch("ABA-001");
            posPage.addProduct("ABA-001");
            posPage.selectModalityInstallments("2");
            boolean cuotasApproved = posPage.isApprovedBannerVisible();
            posPage.submitPurchase();
            String cuotasSuccessText = posPage.getPurchaseSuccessText();
            wait.until(d -> !posPage.getAvailableCreditText().equals(availableAfterSingleStr));
            BigDecimal availableAfterCuotas = parseMoney(posPage.getAvailableCreditText());

            shellPage.navigateSidebar("clients");
            clientsPage.waitForLoaded();
            String finalCardText = clientsPage.getClientCardText("CLI-002");
            BigDecimal finalLimit = extractAmount(LINE_PATTERN, finalCardText, "Linea");
            BigDecimal finalDebt = extractAmount(DEBT_PATTERN, finalCardText, "Deuda");

            // Assert
            assertThat(singleApproved).isTrue();
            assertThat(singleApprovedBanner).contains(availableAfterSingleStr);
            assertThat(singleSuccessText).contains("Compra registrada");
            assertThat(availableAfterSingle).isLessThan(initialAvailable.subtract(new BigDecimal("24.50")));

            assertThat(cuotasApproved).isTrue();
            assertThat(cuotasSuccessText).contains("Compra registrada");
            assertThat(availableAfterCuotas).isLessThan(availableAfterSingle);
            assertThat(finalLimit).isEqualByComparingTo(initialLimit);
            assertThat(finalDebt).isGreaterThan(initialDebt.add(new BigDecimal("24.50")));
            assertThat(finalLimit).isEqualByComparingTo(finalDebt.add(availableAfterCuotas));
        }
    }

    /**
     * Negative POS validation tests for credit limit excess, blocked customer, and solo-fin-de-mes items.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies selecting CLI-001 and exceeding S/ 75.17 available rejects the cart showing exact excess.
         */
        @Test
        void shouldRejectCartExceedingCli001AvailableCredit() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Mendoza");
            String availableBefore = posPage.getAvailableCreditText();

            // Act
            posPage.addProduct("ABA-001");
            posPage.incrementProduct("ABA-001");
            posPage.incrementProduct("ABA-001");
            posPage.incrementProduct("ABA-001");

            // Assert
            assertThat(availableBefore).contains("75.17");
            assertThat(posPage.isRejectedBannerVisible()).isTrue();
            assertThat(posPage.getRejectedBannerText()).contains("Excedente");
            assertThat(posPage.getRejectedBannerText()).contains("23.99");
            assertThat(posPage.isSubmitEnabled()).isFalse();
        }

        /**
         * Verifies selecting blocked client CLI-003 displays the blocked alert and disables adding products.
         */
        @Test
        void shouldBlockNewSalesForBlockedClientCli003() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();

            // Act
            posPage.selectClientContaining("Jorge");

            // Assert
            assertThat(posPage.isBlockedAlertVisible()).isTrue();
            assertThat(posPage.isAddProductEnabled("ABA-001")).isFalse();
        }

        /**
         * Verifies adding ABA-022 (solo fin de mes) disables installment financing in POS.
         */
        @Test
        void shouldDisableInstallmentsWhenCartContainsSoloFinDeMesProduct() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");

            // Act
            posPage.filterSearch("ABA-022");
            posPage.addProduct("ABA-022");
            posPage.awaitModalityInstallmentsDisabled();

            // Assert
            assertThat(posPage.isModalityInstallmentsEnabled()).isFalse();
            assertThat(posPage.getModalityDisabledNoteText()).contains("solo permite pago a fin de mes");
        }
    }

    /**
     * Neutral cart reset behavior tests.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies cancelling a draft sale resets the POS cart back to empty state.
         */
        @Test
        void shouldResetCartOnCancel() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");
            posPage.addProduct("ABA-001");

            // Act
            posPage.cancelSale();

            // Assert
            assertThat(posPage.isCartEmptyVisible()).isTrue();
        }
    }
}
