package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.config.E2EConfig;
import com.credi.e2e.pages.ClientPortalPage;
import com.credi.e2e.pages.CollectionsPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import com.credi.e2e.pages.SimulatorPage;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end verification suite covering Credi v4 QA Round 2 fixes across financial exposure
 * invariants, upcoming vs due-today cutoffs, credit-limit &amp; concurrency guards, security
 * hardening (rate limits, headers, strict DTOs, 404 handling), and zero-grace month-end math.
 */
@Order(12)
@DisplayName("12. Credi v4 Round 2 Fixes E2E")
class CrediV4Round2E2ETest extends BaseE2ETest {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F-]{36})\"");
    private static final Pattern DECIMAL_FIELD_PATTERN =
            Pattern.compile("\"currentDebt\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern AVAILABLE_FIELD_PATTERN =
            Pattern.compile("\"availableCredit\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern NEW_AVAILABLE_PATTERN =
            Pattern.compile("\"newAvailableCredit\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern TOTAL_DUE_TODAY_PATTERN =
            Pattern.compile("\"totalDueToday\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");

    private final HttpClient http = HttpClient.newHttpClient();

    private String extractGroup(Pattern pattern, String text, String label) {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) {
            throw new IllegalStateException("Missing '" + label + "' in payload: " + text);
        }
        return matcher.group(1);
    }

    private String loginClientJwt() throws IOException, InterruptedException {
        String apiBase = E2EConfig.getApiUrl();
        String body = "{\"profile\":\"CLIENTE\",\"identifier\":\"maria.mendoza\","
                + "\"password\":\"ClienteMaria2026!\",\"rememberMe\":false}";
        HttpResponse<String> res = http.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(apiBase + "/api/auth/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(200);
        return extractGroup(TOKEN_PATTERN, res.body(), "token");
    }

    private String loginStoreJwt() throws IOException, InterruptedException {
        String apiBase = E2EConfig.getApiUrl();
        String body = "{\"profile\":\"TIENDA\",\"identifier\":\"admin@donjose.pe\","
                + "\"password\":\"TiendaDonJose2026!\",\"rememberMe\":false}";
        HttpResponse<String> res = http.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(apiBase + "/api/auth/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(200);
        return extractGroup(TOKEN_PATTERN, res.body(), "token");
    }

    private String findAba001ProductId(String jwt) throws IOException, InterruptedException {
        String apiBase = E2EConfig.getApiUrl();
        HttpResponse<String> res = http.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(apiBase + "/api/store/products?search=ABA-001"))
                        .header("Authorization", "Bearer " + jwt)
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(200);
        return extractGroup(ID_PATTERN, res.body(), "productId");
    }

    private String createClientViaApi(String jwt, BigDecimal creditLimit, int maxInstallments, int paymentDay)
            throws IOException, InterruptedException {
        String apiBase = E2EConfig.getApiUrl();
        String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));
        String alphaTag = digitsToLetters(dni);
        String payload = "{"
                + "\"documentType\":\"DNI\","
                + "\"documentNumber\":\"" + dni + "\","
                + "\"firstName\":\"QA\","
                + "\"lastName\":\"Round " + alphaTag + "\","
                + "\"phone\":\"987654321\","
                + "\"address\":\"Av. Prueba 100\","
                + "\"username\":\"qa.r2." + dni + "\","
                + "\"creditCondition\":{"
                + "\"currency\":\"PEN\","
                + "\"creditLimit\":" + creditLimit.toPlainString() + ","
                + "\"maxInstallments\":" + maxInstallments + ","
                + "\"cutoffDay\":25,"
                + "\"cutoffTime\":\"20:00:00\","
                + "\"paymentDay\":" + paymentDay + ","
                + "\"compRateType\":\"EFECTIVA\","
                + "\"compRatePeriod\":\"ANUAL\","
                + "\"compRateDecimal\":0.185,"
                + "\"compCapDays\":null,"
                + "\"moraRateType\":\"EFECTIVA\","
                + "\"moraRatePeriod\":\"ANUAL\","
                + "\"moraRateDecimal\":0.035,"
                + "\"moraCapDays\":null,"
                + "\"acceptsLaw27291\":true"
                + "}}";
        HttpResponse<String> res = http.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(apiBase + "/api/store/clients"))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + jwt)
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(201);
        return extractGroup(ID_PATTERN, res.body(), "clientId");
    }

    private static String digitsToLetters(String digits) {
        StringBuilder sb = new StringBuilder(digits.length());
        for (int i = 0; i < digits.length(); i++) {
            char ch = digits.charAt(i);
            if (ch >= '0' && ch <= '9') {
                sb.append((char) ('A' + (ch - '0')));
            }
        }
        return sb.toString();
    }

    /**
     * Positive Credi v4 Round 2 verification tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies C-01 single-payment exposure invariant (LC = CD + Deuda), B-07 paymentDay=30,
         * C-02/C-03 non-due separation on CLI-002, M-09 zero-grace month-end preservation, and B-02 PAG-XXXX folio.
         *
         * @throws IOException if HTTP communication fails
         * @throws InterruptedException if HTTP communication is interrupted
         */
        @Test
        void shouldVerifyExposureInvariantPaymentDay30ZeroGraceMonthEndAndPagoFolio()
                throws IOException, InterruptedException {
            // Arrange
            String jwt = loginStoreJwt();
            String aba001Id = findAba001ProductId(jwt);
            String clientId = createClientViaApi(jwt, new BigDecimal("100.00"), 12, 30);
            String apiBase = E2EConfig.getApiUrl();
            String singlePurchaseBody = "{\"clientId\":\"" + clientId + "\",\"modality\":\"PAGO_UNICO\","
                    + "\"installments\":1,\"purchaseDateTime\":null,\"items\":[{\"productId\":\""
                    + aba001Id + "\",\"quantity\":1}],\"applyGracePeriod\":true,\"offlineSync\":false}";

            // Act
            HttpResponse<String> purchaseRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/purchases"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString(singlePurchaseBody))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            BigDecimal newAvailable = new BigDecimal(
                    extractGroup(NEW_AVAILABLE_PATTERN, purchaseRes.body(), "newAvailableCredit"));

            HttpResponse<String> stmtRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/clients/" + clientId + "/statement"))
                            .header("Authorization", "Bearer " + jwt)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            BigDecimal currentDebt = new BigDecimal(
                    extractGroup(DECIMAL_FIELD_PATTERN, stmtRes.body(), "currentDebt"));
            BigDecimal stmtAvailable = new BigDecimal(
                    extractGroup(AVAILABLE_FIELD_PATTERN, stmtRes.body(), "availableCredit"));
            BigDecimal totalDueToday = new BigDecimal(
                    extractGroup(TOTAL_DUE_TODAY_PATTERN, stmtRes.body(), "totalDueToday"));

            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();
            collectionsPage.selectClientContaining("QA");
            boolean emptyCollectionsForNewClient = collectionsPage.isPendingEmptyVisible();
            String emptyCollectionsText = collectionsPage.getPendingEmptyText();

            shellPage.navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();
            simPage.selectCustomMode();
            simPage.setCustomRate("EFECTIVA", "ANUAL", "18.50");
            simPage.setAmount("120.00");
            simPage.setInstallments("3");
            simPage.setApplyGracePeriod(false);
            simPage.setPurchaseDateTime("2027-01-31T10:00");
            simPage.calculate();
            wait.until(d -> simPage.getInstallmentRowText(1).contains("28/02/2027"));
            String row1Text = simPage.getInstallmentRowText(1);
            String row2Text = simPage.getInstallmentRowText(2);
            String row3Text = simPage.getInstallmentRowText(3);

            shellPage.logout();
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            shellPage.navigateSidebar("payments");
            ClientPortalPage portalPage = new ClientPortalPage(driver);
            boolean paymentsVisible = portalPage.isPaymentsListVisible();
            String paymentsListText = driver.findElement(
                    com.credi.e2e.pages.BasePage.byTestId("client-payments-list")).getText();

            // Assert
            assertThat(purchaseRes.statusCode()).isEqualTo(201);
            assertThat(currentDebt).isGreaterThan(new BigDecimal("24.50"));
            assertThat(newAvailable).isEqualByComparingTo(stmtAvailable);
            assertThat(currentDebt.add(stmtAvailable)).isEqualByComparingTo(new BigDecimal("100.00"));
            assertThat(totalDueToday).isEqualByComparingTo("0.00");

            assertThat(emptyCollectionsForNewClient).isTrue();
            assertThat(emptyCollectionsText).contains("Sin listas vencidas").contains("S/ 0.00");

            assertThat(row1Text).contains("28/02/2027");
            assertThat(row2Text).contains("31/03/2027");
            assertThat(row3Text).contains("30/04/2027");

            assertThat(paymentsVisible).isTrue();
            assertThat(paymentsListText).contains("PAG-");
        }
    }

    /**
     * Negative security, credit-limit, concurrency, and input-validation tests for Credi v4 Round 2.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies C-05 over-limit installments rejection, C-08 parallel race lock (1x201, 4x422),
         * A-01 future purchase rejection, C-06 scale > 3 rejection, M-10 unknown field 400, and M-11 404.
         *
         * @throws IOException if HTTP communication fails
         * @throws InterruptedException if HTTP or executor waits are interrupted
         * @throws ExecutionException if parallel purchase task throws an unexpected error
         */
        @Test
        void shouldEnforceCreditGuardsConcurrencyLockStrictDtosAnd404Handling()
                throws IOException, InterruptedException, ExecutionException {
            // Arrange
            String jwt = loginStoreJwt();
            String aba001Id = findAba001ProductId(jwt);
            String c05ClientId = createClientViaApi(jwt, new BigDecimal("100.00"), 12, 5);
            String c08ClientId = createClientViaApi(jwt, new BigDecimal("25.00"), 3, 5);
            String apiBase = E2EConfig.getApiUrl();

            String overLimitBody = "{\"clientId\":\"" + c05ClientId + "\",\"modality\":\"CUOTAS\","
                    + "\"installments\":12,\"purchaseDateTime\":null,\"items\":[{\"productId\":\""
                    + aba001Id + "\",\"quantity\":4}],\"applyGracePeriod\":true,\"offlineSync\":false}";
            String single2450Body = "{\"clientId\":\"" + c08ClientId + "\",\"modality\":\"PAGO_UNICO\","
                    + "\"installments\":1,\"purchaseDateTime\":null,\"items\":[{\"productId\":\""
                    + aba001Id + "\",\"quantity\":1}],\"applyGracePeriod\":true,\"offlineSync\":false}";
            String futureDateBody = "{\"clientId\":\"" + c05ClientId + "\",\"modality\":\"PAGO_UNICO\","
                    + "\"installments\":1,\"purchaseDateTime\":\"2027-06-01T10:00:00\",\"items\":[{\"productId\":\""
                    + aba001Id + "\",\"quantity\":1}],\"applyGracePeriod\":true,\"offlineSync\":false}";
            String badScaleBody = "{\"clientId\":\"" + c05ClientId + "\",\"modality\":\"PAGO_UNICO\","
                    + "\"installments\":1,\"purchaseDateTime\":null,\"items\":[{\"productId\":\""
                    + aba001Id + "\",\"quantity\":1.0005}],\"applyGracePeriod\":true,\"offlineSync\":false}";

            // Act
            HttpResponse<String> c05Res = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/purchases"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString(overLimitBody))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            ExecutorService pool = Executors.newFixedThreadPool(5);
            List<Integer> parallelStatuses = new ArrayList<>();
            try {
                List<Callable<Integer>> tasks = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    tasks.add(() -> http.send(
                            HttpRequest.newBuilder()
                                    .uri(URI.create(apiBase + "/api/store/purchases"))
                                    .header("Content-Type", "application/json")
                                    .header("Authorization", "Bearer " + jwt)
                                    .POST(HttpRequest.BodyPublishers.ofString(single2450Body))
                                    .build(),
                            HttpResponse.BodyHandlers.ofString()).statusCode());
                }
                for (Future<Integer> future : pool.invokeAll(tasks)) {
                    parallelStatuses.add(future.get());
                }
            } finally {
                pool.shutdown();
            }

            HttpResponse<String> futureRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/purchases"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString(futureDateBody))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            HttpResponse<String> badScaleRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/purchases"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString(badScaleBody))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            HttpResponse<String> unknownFieldRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/cutoffs/generate"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString("{\"cutoffDate\":\"2026-10-25\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            String clientJwt = loginClientJwt();
            HttpResponse<String> notFoundClientRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/client/xyz-no-existe"))
                            .header("Authorization", "Bearer " + clientJwt)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> notFoundStoreRes = http.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/xyz-no-existe"))
                            .header("Authorization", "Bearer " + jwt)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            // Assert
            assertThat(c05Res.statusCode()).isEqualTo(422);
            assertThat(c05Res.body()).contains("INSUFFICIENT_CREDIT_LINE");

            long createdCount = parallelStatuses.stream().filter(s -> s == 201).count();
            long rejectedCount = parallelStatuses.stream().filter(s -> s == 422).count();
            assertThat(createdCount).isEqualTo(1L);
            assertThat(rejectedCount).isEqualTo(4L);

            assertThat(futureRes.statusCode()).isEqualTo(422);
            assertThat(badScaleRes.statusCode()).isIn(400, 422);
            assertThat(unknownFieldRes.statusCode()).isEqualTo(400);
            assertThat(notFoundClientRes.statusCode()).isEqualTo(404);
            assertThat(notFoundClientRes.body()).contains("RESOURCE_NOT_FOUND");
            assertThat(notFoundStoreRes.statusCode()).isEqualTo(404);
            assertThat(notFoundStoreRes.body()).contains("RESOURCE_NOT_FOUND");
        }

        /**
         * Verifies M-02 accessible login validation attributes/focus and M-14 rate-limit 429 lockout
         * using a dedicated non-demo identifier.
         *
         * @throws IOException if HTTP communication fails
         * @throws InterruptedException if HTTP communication is interrupted
         */
        @Test
        void shouldExposeAccessibleLoginValidationAndEnforce429RateLimit()
                throws IOException, InterruptedException {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.waitForLoaded();
            String dedicatedUser = "qa.ratelimit." + ThreadLocalRandom.current().nextInt(100000, 999999);
            String apiBase = E2EConfig.getApiUrl();
            String badLoginBody = "{\"profile\":\"CLIENTE\",\"identifier\":\"" + dedicatedUser
                    + "\",\"password\":\"WrongPass99!\",\"rememberMe\":false}";

            // Act
            loginPage.submit();
            boolean idErrVisible = loginPage.isIdentifierErrorVisible();
            boolean pwdErrVisible = loginPage.isPasswordErrorVisible();
            String idAriaInvalid = loginPage.getIdentifierAriaInvalid();
            String pwdAriaInvalid = loginPage.getPasswordAriaInvalid();
            String activeTestId = loginPage.getActiveElementTestId();

            List<Integer> loginStatuses = new ArrayList<>();
            HttpResponse<String> sixthResponse = null;
            for (int i = 0; i < 6; i++) {
                HttpResponse<String> res = http.send(
                        HttpRequest.newBuilder()
                                .uri(URI.create(apiBase + "/api/auth/login"))
                                .header("Content-Type", "application/json")
                                .header("X-Forwarded-For", "198.51.100.77")
                                .POST(HttpRequest.BodyPublishers.ofString(badLoginBody))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                loginStatuses.add(res.statusCode());
                if (i == 5) {
                    sixthResponse = res;
                }
            }

            // Assert
            assertThat(idErrVisible).isTrue();
            assertThat(pwdErrVisible).isTrue();
            assertThat(idAriaInvalid).isEqualTo("true");
            assertThat(pwdAriaInvalid).isEqualTo("true");
            assertThat(activeTestId).isEqualTo("login-identifier-input");

            assertThat(loginStatuses.subList(0, 5)).containsOnly(401);
            assertThat(sixthResponse).isNotNull();
            assertThat(sixthResponse.statusCode()).isEqualTo(429);
            assertThat(sixthResponse.headers().firstValue("Retry-After")).isPresent();
        }
    }

    /**
     * Neutral security headers (M-15) and session-expired redirect banner (B-15) verification.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies M-15 single-source security headers through nginx proxy and B-15 session-expired UX.
         *
         * @throws IOException if HTTP communication fails
         * @throws InterruptedException if HTTP communication is interrupted
         */
        @Test
        void shouldVerifySecurityHeadersAndSessionExpiredBanner() throws IOException, InterruptedException {
            // Arrange
            String baseUrl = E2EConfig.getBaseUrl();

            // Act
            HttpResponse<String> loginRes = http.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/login")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> healthRes = http.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/api/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.waitForLoaded();
            ((JavascriptExecutor) driver).executeScript(
                    "window.sessionStorage.setItem('credi_access_token', 'invalid.jwt.token');"
                            + "window.sessionStorage.setItem('credi_auth_user', JSON.stringify({"
                            + "userId:'u1',email:'admin@donjose.pe',fullName:'Demo',role:'ADMIN_NEGOCIO'}));");
            open("/store/pos");
            wait.until(d -> d.getCurrentUrl().contains("reason=session_expired"));
            boolean expiredBannerVisible = loginPage.isSessionExpiredBannerVisible();
            String expiredBannerText = loginPage.getSessionExpiredBannerText();

            // Assert
            Map<String, List<String>> loginHeaders = loginRes.headers().map();
            assertThat(loginRes.statusCode()).isEqualTo(200);
            assertThat(loginHeaders.get("content-security-policy")).hasSize(1);
            assertThat(loginHeaders.get("permissions-policy")).hasSize(1);
            assertThat(loginHeaders.get("x-content-type-options")).containsExactly("nosniff");
            assertThat(loginHeaders.get("x-frame-options")).containsExactly("DENY");

            Map<String, List<String>> healthHeaders = healthRes.headers().map();
            assertThat(healthRes.statusCode()).isEqualTo(200);
            assertThat(healthHeaders.get("content-security-policy")).hasSize(1);
            assertThat(healthHeaders.get("permissions-policy")).hasSize(1);
            assertThat(healthHeaders.get("x-content-type-options")).containsExactly("nosniff");
            assertThat(healthHeaders.get("x-frame-options")).containsExactly("DENY");

            assertThat(expiredBannerVisible).isTrue();
            assertThat(expiredBannerText).isNotBlank();
        }
    }
}
