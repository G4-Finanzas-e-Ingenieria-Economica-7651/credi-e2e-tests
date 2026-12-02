package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.CollectionsPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.PosPage;
import com.credi.e2e.pages.ShellPage;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end tests verifying Prof. Senmache's financial alignment: POS CUOTAS audit summary
 * (7-decimal TEM, TCEA, expandable schedule), CLI-004 Elena 9-day early settlement read-only check,
 * and same-day 0-day early settlement of CAN-001 (S/ 180.00) emitting an official PAG-XXXX receipt.
 */
@Order(13)
@DisplayName("13. Prof. Senmache Alignment E2E")
class SenmacheAlignmentE2ETest extends BaseE2ETest {

    private static final Pattern RECEIPT_TICKET_PATTERN = Pattern.compile("(REC-[0-9]+)");

    private String extractTicketCode(String bannerText) {
        Matcher matcher = RECEIPT_TICKET_PATTERN.matcher(bannerText);
        if (!matcher.find()) {
            throw new IllegalStateException("Missing REC-XXXX ticket code in: " + bannerText);
        }
        return matcher.group(1);
    }

    /**
     * Positive verification tests for POS CUOTAS auditability and early settlement flows.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies POS CUOTAS renders the audit summary card, 7-decimal TEM, TCEA,
         * and expandable French amortization schedule table.
         */
        @Test
        void shouldDisplayPosInstallmentAuditSummaryTemTceaAndExpandableSchedule() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");

            // Act
            posPage.filterSearch("ELE-001");
            posPage.addProduct("ELE-001");
            posPage.selectModalityInstallments("3");
            boolean auditVisible = posPage.isInstallmentAuditSummaryVisible();
            String auditSummaryText = posPage.getInstallmentAuditSummaryText();
            String temText = posPage.getAuditTemText();
            String tceaText = posPage.getAuditTceaText();
            posPage.expandAuditSchedule();
            boolean scheduleVisible = posPage.isAuditScheduleTableVisible();
            String scheduleText = posPage.getAuditScheduleTableText();

            // Assert
            assertThat(auditVisible).isTrue();
            assertThat(auditSummaryText).contains("360/30");
            assertThat(temText).matches(".*\\d+\\.\\d{7}\\s*%.*");
            assertThat(tceaText).matches(".*\\d+\\.\\d{7}\\s*%.*");
            assertThat(scheduleVisible).isTrue();
            assertThat(scheduleText).contains("Cuota 1").contains("Cuota 2").contains("Cuota 3");
        }

        /**
         * Verifies CLI-004 Elena read-only 9-day early settlement option (S/ 241.44, S/ 0.00 due)
         * and registers then settles a fresh same-day CAN-001 (S/ 180.00) purchase on CLI-002
         * with 0 days = S/ 0.00 interest emitting an official PAG-XXXX receipt.
         */
        @Test
        void shouldVerifyElenaEarlyOptionAndSettleSameDayCan001ZeroInterest() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();

            // Act: Part 1 - Read-only verification on CLI-004 Elena (REC-9105, 9 days -> 241.44)
            collectionsPage.selectClientContaining("Elena");
            boolean elenaEmptyOverdue = collectionsPage.isPendingEmptyVisible();
            String elenaEmptyText = collectionsPage.getPendingEmptyText();
            boolean elenaEarlyVisible = collectionsPage.isEarlySettlementSectionVisible();
            String elenaEarlyText = collectionsPage.getEarlySettlementSectionText();

            // Act: Part 2 - Register same-day PAGO_UNICO CAN-001 (180.00) on CLI-002 Carlos
            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");
            posPage.filterSearch("CAN-001");
            posPage.addProduct("CAN-001");
            posPage.selectModalitySingle();
            boolean singleAuditVisible = posPage.isSinglePaymentAuditVisible();
            String singleAuditText = posPage.getSinglePaymentAuditText();
            posPage.submitPurchase();
            posPage.waitForPurchaseSuccess();
            String createdTicket = extractTicketCode(posPage.getPurchaseSuccessText());

            // Act: Part 3 - Early settle CLI-002 CAN-001 at 0 days = S/ 0.00 interest
            shellPage.navigateSidebar("collections");
            collectionsPage.waitForLoaded();
            collectionsPage.selectClientContaining("Ramos");
            boolean carlosEmptyOverdue = collectionsPage.isPendingEmptyVisible();
            String carlosEmptyText = collectionsPage.getPendingEmptyText();
            boolean carlosEarlyVisible = collectionsPage.isEarlySettlementSectionVisible();
            boolean zeroDaysBadgeVisible = collectionsPage.isEarlyZeroDaysBadgeVisible();
            String zeroDaysBadgeText = collectionsPage.getEarlyZeroDaysBadgeText();
            String carlosEarlyText = collectionsPage.getEarlySettlementSectionText();
            collectionsPage.settleEarlyByTicket(createdTicket, "EFECTIVO", null);
            boolean receiptVisible = collectionsPage.isReceiptCardVisible();
            String receiptCode = collectionsPage.getReceiptCodeText();
            String receiptText = collectionsPage.getReceiptCardText();

            // Assert
            assertThat(elenaEmptyOverdue).isTrue();
            assertThat(elenaEmptyText).contains("S/ 0.00");
            assertThat(elenaEarlyVisible).isTrue();
            assertThat(elenaEarlyText)
                    .contains("REC-9105")
                    .contains("9 de 34")
                    .contains("241.44");

            assertThat(singleAuditVisible).isTrue();
            assertThat(singleAuditText).contains("0 días hoy");

            assertThat(carlosEmptyOverdue).isTrue();
            assertThat(carlosEmptyText).contains("S/ 0.00");
            assertThat(carlosEarlyVisible).isTrue();
            assertThat(zeroDaysBadgeVisible).isTrue();
            assertThat(zeroDaysBadgeText).contains("0 días").contains("0.00");
            assertThat(carlosEarlyText).contains(createdTicket).contains("180.00");
            assertThat(receiptVisible).isTrue();
            assertThat(receiptCode).contains("PAG-");
            assertThat(receiptText).contains("180.00").contains("0.00");
        }

        /**
         * Verifies the POS catalog shows ELE-003 with credit price S/ 540.00 and that the CUOTAS
         * audit TCEA for Elena (CLI-004) buying CAN-001 (S/ 180.00) in 3 installments is 26.7691901 %.
         */
        @Test
        void shouldShowFrigobarCreditPriceAndElenaCan001ThreeInstallmentTcea() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();

            // Act
            posPage.selectClientContaining("Elena");
            posPage.filterSearch("ELE-003");
            String frigobarCardText = posPage.getProductCardText("ELE-003");
            posPage.filterSearch("CAN-001");
            posPage.addProduct("CAN-001");
            posPage.selectModalityInstallments("3");
            String tceaText = posPage.getAuditTceaText();

            // Assert
            assertThat(frigobarCardText).contains("Frigobar 93 L puerta reversible").contains("540.00");
            assertThat(tceaText).contains("26.7691901 %");
        }
    }
}
