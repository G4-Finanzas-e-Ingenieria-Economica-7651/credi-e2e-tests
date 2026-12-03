package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.AccountStatementPage;
import com.credi.e2e.pages.CutoffsPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for Monthly Cutoff Lists, Account Statement views, WhatsApp summaries, and PDF exports.
 */
@Order(7)
@DisplayName("7. Cutoff Lists & Statement E2E")
class CutoffListsAndStatementE2ETest extends BaseE2ETest {

    /**
     * Positive cutoff inspection, account statement view switching, WhatsApp URL, and PDF export tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies cut-off 2026-10-25 lists CLI-001 and CLI-002 with separate moratory interest and exports PDF.
         */
        @Test
        void shouldInspectCutoff20261025ForCli001AndCli002WithMoraLineAndPdf() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("cutoffs");
            CutoffsPage cutoffsPage = new CutoffsPage(driver);
            cutoffsPage.waitForLoaded();
            String mariaCutoffLabel = LocalDate.now(ZoneId.of("America/Lima"))
                    .minusDays(16)
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            cutoffsPage.selectCycleContaining(mariaCutoffLabel);
            clearBrowserLogs();

            // Act
            cutoffsPage.selectCutoffRow("CLI-001");
            String cli001Items = cutoffsPage.getDetailItemsText();
            boolean cli001OverdueCompVisible = cutoffsPage.isDetailOverdueCompVisible();
            String cli001OverdueComp = cutoffsPage.getDetailOverdueCompText();
            String cli001Mora = cutoffsPage.getDetailMoraText();
            String cli001Total = cutoffsPage.getDetailTotalText();
            String cli001Whatsapp = cutoffsPage.getWhatsappHref();
            cutoffsPage.clickPdfExport();

            cutoffsPage.selectCutoffRow("CLI-002");
            String cli002Status = cutoffsPage.getDetailStatusText();
            String cli002Mora = cutoffsPage.getDetailMoraText();
            String cli002Total = cutoffsPage.getDetailTotalText();

            // Assert
            assertThat(cli001Items).contains("REC-8102").contains("REC-8840");
            assertThat(cli001OverdueCompVisible).isTrue();
            assertThat(cli001OverdueComp).contains("0.34");
            assertThat(cutoffsPage.isDetailMoraVisible()).isTrue();
            assertThat(cli001Mora).contains("Intereses por mora").contains("S/ 0.07");
            assertThat(cli001Total).contains("S/ 143.19");
            assertThat(cli001Whatsapp).startsWith("https://wa.me/");
            assertThat(URLDecoder.decode(cli001Whatsapp, StandardCharsets.UTF_8)).contains("143.19");
            assertThat(cli002Status).contains("Pagado");
            assertThat(cli002Mora).contains("S/ 0.00");
            assertThat(cli002Total).contains("S/ 251.66");
            assertNoSevereBrowserErrors();
        }

        /**
         * Verifies CLI-001 account statement view toggle, WhatsApp summary URL, and clean PDF export.
         */
        @Test
        void shouldInspectCli001StatementToggleViewsWhatsappAndPdf() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("accounts");
            AccountStatementPage stmtPage = new AccountStatementPage(driver);
            stmtPage.waitForLoaded();
            stmtPage.selectClientContaining("Mendoza");
            clearBrowserLogs();

            // Act
            String totalDue = stmtPage.getTotalDueText();
            String availableCredit = stmtPage.getAvailableCreditText();
            String moraAmount = stmtPage.getImputationMoraText();
            String compAmount = stmtPage.getImputationCompText();
            String capAmount = stmtPage.getImputationCapitalText();
            String whatsappHref = stmtPage.getWhatsappHref();
            stmtPage.clickPdfExport();
            stmtPage.switchToClientView();
            String clientPreviewText = stmtPage.getClientPreviewText();
            stmtPage.switchToStoreView();

            // Assert
            assertThat(totalDue).contains("143.19");
            assertThat(availableCredit).contains("74.83");
            assertThat(moraAmount).contains("0.07");
            assertThat(compAmount).contains("5.09");
            assertThat(capAmount).contains("138.03");
            assertThat(whatsappHref).startsWith("https://wa.me/");
            assertThat(URLDecoder.decode(whatsappHref, StandardCharsets.UTF_8))
                    .contains("Mendoza")
                    .contains("143.19");
            assertThat(clientPreviewText).contains("Debes pagar hoy").contains("143.19");
            assertThat(stmtPage.isImputationCardVisible()).isTrue();
            assertNoSevereBrowserErrors();
        }
    }

    /**
     * Verification of up-to-date customer statement with zero mora and no overdue block.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies CLI-002 (up-to-date) shows 0.00 mora, Al dia status, and zero overdue amount.
         */
        @Test
        void shouldConfirmCli002HasZeroMoraAndNoOverdueBlock() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("accounts");
            AccountStatementPage stmtPage = new AccountStatementPage(driver);
            stmtPage.waitForLoaded();

            // Act
            stmtPage.selectClientContaining("Ramos");

            // Assert
            assertThat(stmtPage.getHealthBadgeText()).isEqualTo("Al día");
            assertThat(stmtPage.getImputationMoraText()).contains("0.00");
            assertThat(stmtPage.getTotalDueText()).contains("0.00");
        }
    }

    /**
     * Neutral idempotent cut-off generation checks.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies clicking cutoff generation again is idempotent and preserves existing cutoff count.
         */
        @Test
        void shouldExecuteIdempotentCutoffGenerationCleanly() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("cutoffs");
            CutoffsPage cutoffsPage = new CutoffsPage(driver);
            cutoffsPage.waitForLoaded();
            cutoffsPage.generateCutoffs();
            assertThat(cutoffsPage.isGenerateBannerVisible()).isTrue();
            String countAfterFirst = cutoffsPage.getCountText();

            // Act
            cutoffsPage.generateCutoffs();

            // Assert
            assertThat(cutoffsPage.isGenerateBannerVisible()).isTrue();
            assertThat(cutoffsPage.getCountText()).isEqualTo(countAfterFirst);
        }
    }
}
