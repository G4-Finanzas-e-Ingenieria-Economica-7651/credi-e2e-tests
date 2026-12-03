package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.config.E2EConfig;
import com.credi.e2e.pages.AccountStatementPage;
import com.credi.e2e.pages.CollectionsPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for Cashier Collection, Art. 1221 partial-payment rejection, Art. 1257 legal waterfall
 * allocation, and final settlement of CLI-001.
 */
@Order(10)
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@DisplayName("10. Cashier Collection & Allocation E2E")
class CashierCollectionAndAllocationE2ETest extends BaseE2ETest {

    private static final String CLI_001_ID = "33333333-3333-4333-8333-000000000001";
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CUTOFF_PATTERN = Pattern.compile("\"cutOffId\"\\s*:\\s*\"([^\"]+)\"");

    private String extractGroup(Pattern pattern, String json, String fieldName) {
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Missing JSON field '" + fieldName + "' in: " + json);
        }
        return matcher.group(1);
    }

    /**
     * Negative validation and HTTP 422 Art. 1221 C.C. partial-payment rejection tests executed first.
     */
    @Nested
    @Order(1)
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies UI locks amount input readonly and rejects Yape/Plin submission without operation number.
         */
        @Test
        void shouldRequireOperationNumberForYapePlinAndLockAmountReadonly() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();
            collectionsPage.selectClientContaining("Mendoza");

            // Act
            boolean amountReadonly = collectionsPage.isAmountInputReadonly();
            collectionsPage.selectMethod("YAPE_PLIN");
            collectionsPage.submitCollection();

            // Assert
            assertThat(amountReadonly).isTrue();
            assertThat(collectionsPage.getSubmitErrorText()).contains("número de operación");
        }

        /**
         * Verifies direct API POST to /api/store/payments with partial amounts 10.00 and 100.00 returns HTTP 422.
         *
         * @throws IOException if HTTP transport fails
         * @throws InterruptedException if HTTP request execution is interrupted
         */
        @Test
        void shouldRejectPartialPayments10And100ViaApiWithHttp422() throws IOException, InterruptedException {
            // Arrange
            HttpClient client = HttpClient.newHttpClient();
            String apiBase = E2EConfig.getApiUrl();
            String loginBody = "{\"profile\":\"TIENDA\",\"identifier\":\"admin@donjose.pe\","
                    + "\"password\":\"TiendaDonJose2026!\",\"rememberMe\":false}";
            HttpRequest loginReq = HttpRequest.newBuilder()
                    .uri(URI.create(apiBase + "/api/auth/login"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(loginBody))
                    .build();
            HttpResponse<String> loginRes = client.send(loginReq, HttpResponse.BodyHandlers.ofString());
            assertThat(loginRes.statusCode()).isEqualTo(200);
            String jwt = extractGroup(TOKEN_PATTERN, loginRes.body(), "token");

            HttpRequest pendingReq = HttpRequest.newBuilder()
                    .uri(URI.create(apiBase + "/api/store/collections/client/" + CLI_001_ID))
                    .header("Authorization", "Bearer " + jwt)
                    .GET()
                    .build();
            HttpResponse<String> pendingRes = client.send(pendingReq, HttpResponse.BodyHandlers.ofString());
            assertThat(pendingRes.statusCode()).isEqualTo(200);
            String cutOffId = extractGroup(CUTOFF_PATTERN, pendingRes.body(), "cutOffId");

            String payload10 = "{\"cutOffId\":\"" + cutOffId + "\",\"amountReceived\":10.00,"
                    + "\"paymentMethod\":\"EFECTIVO\",\"operationNumber\":null}";
            String payload100 = "{\"cutOffId\":\"" + cutOffId + "\",\"amountReceived\":100.00,"
                    + "\"paymentMethod\":\"YAPE_PLIN\",\"operationNumber\":\"OP-PARTIAL\"}";

            // Act
            HttpResponse<String> res10 = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/payments"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString(payload10))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            HttpResponse<String> res100 = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/payments"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString(payload100))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            // Assert
            assertThat(res10.statusCode()).isEqualTo(422);
            assertThat(res10.body()).contains("PARTIAL_PAYMENT_REJECTED");
            assertThat(res100.statusCode()).isEqualTo(422);
            assertThat(res100.body()).contains("PARTIAL_PAYMENT_REJECTED");
        }
    }

    /**
     * Neutral tender toggling and zero-pending check tests executed before CLI-001 settlement.
     */
    @Nested
    @Order(2)
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies switching payment tender methods hides operation input when returning to cash.
         */
        @Test
        void shouldSwitchPaymentTenderMethods() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();
            collectionsPage.selectClientContaining("Mendoza");

            // Act
            collectionsPage.selectMethod("POS");
            collectionsPage.enterOperationNumber("OP-998877");
            boolean opVisibleOnPos = collectionsPage.isOperationInputVisible();
            collectionsPage.selectMethod("EFECTIVO");

            // Assert
            assertThat(opVisibleOnPos).isTrue();
            assertThat(collectionsPage.isOperationInputVisible()).isFalse();
            assertThat(driver.getCurrentUrl()).contains("/store/collections");
        }

        /**
         * Verifies up-to-date CLI-002 displays the zero-pending collections empty state.
         */
        @Test
        void shouldDisplayZeroPendingCollectionForUpToDateCli002() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();

            // Act
            collectionsPage.selectClientContaining("Ramos");

            // Assert
            assertThat(collectionsPage.isPendingEmptyVisible()).isTrue();
            assertThat(collectionsPage.getPendingEmptyText()).contains("Sin listas vencidas");
        }

        /**
         * Verifies CLI-001 rate badge, compensatory breakdown (0.34), itemized table with purchase dates,
         * paymentDate recalculation (2026-11-05 -> 142.78 and back to 2026-11-10 -> 143.19), and CLI-003 313.74.
         */
        @Test
        void shouldVerifyRateBadgeCompBreakdownItemsDateRecalculationAndCli003Totals() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();
            collectionsPage.selectClientContaining("Mendoza");

            // Act
            LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
            long deltaDays = ChronoUnit.DAYS.between(LocalDate.of(2026, 12, 3), today);
            DateTimeFormatter ddMmYyyy = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            String rec8102Date = LocalDate.of(2026, 10, 8).plusDays(deltaDays).format(ddMmYyyy);
            String rec8840Date = LocalDate.of(2026, 11, 4).plusDays(deltaDays).format(ddMmYyyy);
            String dueIsoDate = today.minusDays(5).toString();
            String todayIsoDate = today.toString();

            String rateBadge = collectionsPage.getRateBadgeText();
            String compBreakdown = collectionsPage.getCompBreakdownText();
            boolean itemsVisible = collectionsPage.isItemsTableVisible();
            String itemsTableText = collectionsPage.getItemsTableText();

            collectionsPage.setPaymentDateAndRecalculate(dueIsoDate);
            wait.until(d -> collectionsPage.getTotalDueText().contains("142.78"));
            String dueOnCutoffPaymentDate = collectionsPage.getTotalDueText();

            collectionsPage.setPaymentDateAndRecalculate(todayIsoDate);
            wait.until(d -> collectionsPage.getTotalDueText().contains("143.19"));
            String dueOnToday = collectionsPage.getTotalDueText();

            collectionsPage.selectClientContaining("Benitez");
            String jorgeDue = collectionsPage.getTotalDueText();
            String jorgeBreakdown = collectionsPage.getCompBreakdownText();
            String jorgeImputation = collectionsPage.getImputationCardText();

            // Assert
            assertThat(rateBadge).contains("18.50");
            assertThat(compBreakdown).contains("4.75").contains("0.34");
            assertThat(itemsVisible).isTrue();
            assertThat(itemsTableText)
                    .contains("REC-8102")
                    .contains("REC-8840")
                    .contains(rec8102Date)
                    .contains(rec8840Date);
            assertThat(dueOnCutoffPaymentDate).contains("142.78");
            assertThat(dueOnToday).contains("143.19");

            assertThat(jorgeDue).contains("313.74");
            assertThat(jorgeBreakdown).contains("2.27").contains("9.56");
            assertThat(jorgeImputation).contains("1.91").contains("11.83").contains("300.00");
        }
    }

    /**
     * Final settlement test executed last: settles CLI-001 via Yape/Plin and verifies Art. 1257 receipt.
     */
    @Nested
    @Order(3)
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Settles CLI-001 S/ 143.19 via Yape/Plin OP-778219 and verifies Art. 1257 bars, receipt, and S/ 218.02 credit.
         */
        @Test
        void shouldConfirmFullPaymentOnCli001AndVerifyAllocationAndUpdatedStatement() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();
            collectionsPage.selectClientContaining("Mendoza");
            boolean barsVisible = collectionsPage.isAllocationCardVisible();
            String preImputation = collectionsPage.getImputationCardText();
            String preProjectedAvailable = collectionsPage.getProjectedAvailableText();

            // Act
            collectionsPage.selectMethod("YAPE_PLIN");
            collectionsPage.enterOperationNumber("OP-778219");
            collectionsPage.submitCollection();
            boolean receiptVisible = collectionsPage.isReceiptCardVisible();
            String receiptCodeLabel = collectionsPage.getReceiptCodeText();
            String receiptText = collectionsPage.getReceiptCardText();

            new ShellPage(driver).navigateSidebar("accounts");
            AccountStatementPage stmtPage = new AccountStatementPage(driver);
            stmtPage.waitForLoaded();
            stmtPage.selectClientContaining("Mendoza");
            String postTotalDue = stmtPage.getTotalDueText();
            String postAvailable = stmtPage.getAvailableCreditText();

            // Assert
            assertThat(barsVisible).isTrue();
            assertThat(preImputation)
                    .contains("0.07")
                    .contains("5.09")
                    .contains("138.03")
                    .contains("143.19");
            assertThat(preProjectedAvailable).contains("218.02");

            assertThat(receiptVisible).isTrue();
            assertThat(receiptCodeLabel).contains("PAG-");
            assertThat(receiptText)
                    .contains("0.07")
                    .contains("5.09")
                    .contains("138.03")
                    .contains("143.19")
                    .contains("OP-778219")
                    .contains("S/ 0.00")
                    .contains("218.02");

            assertThat(postTotalDue).contains("0.00");
            assertThat(postAvailable).contains("218.02");
        }
    }
}
