package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import com.credi.e2e.pages.SimulatorPage;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for the French-Method Installment Simulator with total grace capitalization,
 * 0% rates, and boundary installment horizons.
 */
@Order(6)
@DisplayName("6. French Simulator E2E")
class FrenchSimulatorE2ETest extends BaseE2ETest {

    /**
     * Positive French schedule calculation tests matching Figure 6 / Section 3.4 exact outputs.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies CLI-001 simulation for S/ 120.00 in 3 installments on 2026-10-20 yields exact textbook values.
         */
        @Test
        void shouldCalculateExactFrenchScheduleForCli001Case1() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();
            simPage.selectClientContaining("Mendoza");

            // Act
            LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
            int cutoffDay = Math.min(today.minusDays(16).getDayOfMonth(), 28);
            int payDay = Math.min(today.plusDays(25).getDayOfMonth(), 28);
            LocalDate targetCutoff = today.minusDays(16);
            LocalDate targetPay = payDay > cutoffDay
                    ? targetCutoff.withDayOfMonth(payDay)
                    : targetCutoff.plusMonths(1).withDayOfMonth(payDay);
            String purchaseDateTime = targetPay.minusDays(16) + "T10:00";

            simPage.setAmount("120.00");
            simPage.setInstallments("3");
            simPage.setPurchaseDateTime(purchaseDateTime);
            simPage.calculate();
            wait.until(d -> simPage.getCapitalizedPrincipalText().contains("120.91"));

            // Assert
            assertThat(simPage.getGraceDaysText()).contains("16");
            assertThat(simPage.getCapitalizedPrincipalText()).contains("S/ 120.91");
            assertThat(simPage.getTemText()).contains("1.4245748");
            assertThat(simPage.getConstantInstallmentText()).contains("S/ 41.46");
            assertThat(simPage.isGraceRowVisible()).isTrue();
            assertThat(simPage.getInstallmentRowText(1)).contains("S/ 41.46");
            assertThat(simPage.getInstallmentRowText(2)).contains("S/ 41.46");
            assertThat(simPage.getInstallmentRowText(3)).contains("S/ 41.45");
            assertThat(simPage.getInstallmentRowText(3)).contains("Saldo 0.00");
            assertThat(simPage.getTotalSummaryText()).contains("S/ 124.37");
        }
    }

    /**
     * Negative credit warning tests when simulated amount surpasses client available credit.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies credit warning banner appears when simulated amount exceeds CLI-001 available credit.
         */
        @Test
        void shouldShowCreditWarningWhenAmountExceedsAvailable() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();
            simPage.selectClientContaining("Mendoza");

            // Act
            simPage.setAmount("999.00");
            simPage.calculate();

            // Assert
            assertThat(simPage.isCreditWarningVisible()).isTrue();
        }
    }

    /**
     * Boundary rate (0% TEA) and client maximum installment horizon tests.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies 0% custom TEA calculates S/ 0.00 interest and closes S/ 100.00 over 3 installments at S/ 0.00.
         */
        @Test
        void shouldCalculateZeroPercentRateClosingAtZeroBalance() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();

            // Act
            simPage.selectCustomMode();
            simPage.setCustomRate("EFECTIVA", "ANUAL", "0");
            simPage.setAmount("100.00");
            simPage.setInstallments("3");
            simPage.calculate();
            wait.until(d -> simPage.getTemText().contains("0.0000000"));

            // Assert
            assertThat(simPage.getTemText()).contains("0.0000000");
            assertThat(simPage.getTotalSummaryText()).contains("S/ 100.00");
            assertThat(simPage.getTotalSummaryText()).contains("S/ 0.00");
            assertThat(simPage.getInstallmentRowText(3)).contains("Saldo 0.00");
        }

        /**
         * Verifies the installment selector enforces each client's contracted max installment horizon.
         */
        @Test
        void shouldEnforceBoundaryInstallmentHorizonPerClient() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();

            // Act
            simPage.selectClientContaining("Mendoza");
            List<String> cli001Options = simPage.getInstallmentOptionTexts();
            simPage.selectClientContaining("Ramos");
            List<String> cli002Options = simPage.getInstallmentOptionTexts();
            simPage.setAmount("120.00");
            simPage.setInstallments("6");
            simPage.calculate();
            wait.until(d -> simPage.isInstallmentRowVisible(6));

            // Assert
            assertThat(cli001Options).containsExactly("2", "3");
            assertThat(cli002Options).containsExactly("2", "3", "4", "5", "6");
            assertThat(simPage.getInstallmentRowText(6)).contains("Saldo 0.00");
        }
    }
}
