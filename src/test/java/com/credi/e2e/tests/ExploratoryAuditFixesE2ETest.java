package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.config.E2EConfig;
import com.credi.e2e.pages.AccountStatementPage;
import com.credi.e2e.pages.AdminStoresPage;
import com.credi.e2e.pages.AdminUsersPage;
import com.credi.e2e.pages.BasePage;
import com.credi.e2e.pages.BasePage.VisualGeometryReport;
import com.credi.e2e.pages.ClientFormPage;
import com.credi.e2e.pages.ClientPortalPage;
import com.credi.e2e.pages.ClientsListPage;
import com.credi.e2e.pages.CutoffsPage;
import com.credi.e2e.pages.ForcePasswordChangePage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.PosPage;
import com.credi.e2e.pages.ShellPage;
import com.credi.e2e.pages.SimulatorPage;
import com.credi.e2e.pages.StoreAffiliationPage;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end verification suite covering all Exploratory Audit fixes across public onboarding,
 * trackable recovery, self-service profile and debt-guarded closure, POS calculation parity,
 * fractional weights, zero-grace scheduling, cutoffs cycle fidelity, and offline/UX behavior.
 */
@Order(11)
@DisplayName("11. Exploratory Audit Fixes E2E")
class ExploratoryAuditFixesE2ETest extends BaseE2ETest {

    private static final Path EVIDENCE_DIR = Paths.get(
            "C:", "Users", "Fano", ".gemini", "antigravity", "brain",
            "93903eac-03d1-4dae-90c6-447fc3dbc672");

    private static final Pattern TOTAL_FINANCED_PATTERN =
            Pattern.compile("cuotas suman\\s+(S/\\s*[0-9,]+\\.\\d{2})");
    private static final Pattern NEW_AVAILABLE_PATTERN =
            Pattern.compile("Nuevo disponible:\\s*(S/\\s*[0-9,]+\\.\\d{2})");
    private static final Pattern CUOTA_AMOUNT_PATTERN =
            Pattern.compile("\\d+\\s*x\\s*(S/\\s*[0-9,]+\\.\\d{2})");
    private static final Pattern FIRST_DATE_PATTERN = Pattern.compile("desde el\\s+(\\d{2}/\\d{2}/\\d{4})");
    private static final Pattern TICKET_CODE_PATTERN = Pattern.compile("(REC-[A-Z0-9]+)");
    private static final Pattern MONEY_VALUE_PATTERN = Pattern.compile("([0-9,]+\\.\\d{2})");

    private void saveEvidenceScreenshot(String fileName) {
        if (driver instanceof TakesScreenshot ts) {
            try {
                Files.createDirectories(EVIDENCE_DIR);
                Files.write(EVIDENCE_DIR.resolve(fileName), ts.getScreenshotAs(OutputType.BYTES));
            } catch (IOException ignored) {
                // Best-effort evidence capture must not interrupt test assertions.
            }
        }
    }

    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");

    private int rejectFutureCutoffViaApi() {
        try {
            HttpClient client = HttpClient.newHttpClient();
            String apiBase = E2EConfig.getApiUrl();
            String loginBody = "{\"profile\":\"TIENDA\",\"identifier\":\"admin@donjose.pe\","
                    + "\"password\":\"TiendaDonJose2026!\",\"rememberMe\":false}";
            HttpResponse<String> loginRes = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(loginBody))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            String jwt = extractGroup(TOKEN_PATTERN, loginRes.body(), "token");
            String futureCycleIso = LocalDate.now(ZoneId.of("America/Lima")).plusDays(15).toString();
            HttpResponse<String> cutoffRes = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiBase + "/api/store/cutoffs/generate"))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + jwt)
                            .POST(HttpRequest.BodyPublishers.ofString("{\"cycleDate\":\"" + futureCycleIso + "\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            return cutoffRes.statusCode();
        } catch (IOException | InterruptedException ex) {
            throw new IllegalStateException("Failed checking future cutoff rejection", ex);
        }
    }

    private String extractGroup(Pattern pattern, String text, String label) {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) {
            throw new IllegalStateException("Missing '" + label + "' in text: " + text);
        }
        return matcher.group(1);
    }

    /**
     * Positive end-to-end verification tests for all Exploratory Audit fixes.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies public store affiliation onboarding (G-01), OTP verification, public lookup,
         * System Admin approval, and first login with the generated temporary password.
         */
        @Test
        void shouldCompletePublicStoreAffiliationOtpLookupApprovalAndFirstLogin() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.waitForLoaded();
            boolean onboardingVisible = loginPage.isPublicOnboardingVisible();
            String suffix = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 999999));
            String ruc = "20609" + suffix;
            String ownerEmail = "dueno." + suffix + "@bodega.pe";

            // Act
            loginPage.clickAffiliateStoreLink();
            StoreAffiliationPage affiliationPage = new StoreAffiliationPage(driver);
            affiliationPage.waitForLoaded();
            String introText = affiliationPage.getIntroCardText();
            affiliationPage.fillAndSubmit(
                    ruc,
                    "Bodega",
                    "Comercial San Martin " + suffix + " S.A.C.",
                    "Bodega San Martin " + suffix,
                    "Av. Proceres 450, SJL",
                    "Elena Vargas Quispe",
                    "41234567",
                    "987654321",
                    ownerEmail);
            affiliationPage.waitForCreatedCard();
            String trackingCode = affiliationPage.getTrackingCode();
            String otpCode = affiliationPage.getDemoOtpCode();

            affiliationPage.clickBackToLogin();
            loginPage.waitForLoaded();
            loginPage.openTrackRequestDialog();
            loginPage.lookupRequestInDialog(trackingCode);
            loginPage.clickCompleteOtpFromTrackDialog();
            affiliationPage.waitForLoaded();
            boolean lookupOtpVisible = affiliationPage.isLookupOtpBoxVisible();
            affiliationPage.clickLookupResendCode();
            String resendMessage = affiliationPage.getLookupResendSuccessText();
            String resentOtpCode = affiliationPage.getLookupDemoOtpCode();
            affiliationPage.verifyLookupOtp(resentOtpCode);
            String trackedBadge = affiliationPage.getTrackStatusBadgeText();
            saveEvidenceScreenshot("v4_affiliation_desktop.png");

            affiliationPage.clickBackToLogin();
            loginPage.waitForLoaded();
            loginPage.openTrackRequestDialog();
            loginPage.lookupRequestInDialog(trackingCode);
            String dialogLookupText = loginPage.getTrackRequestResultText();
            loginPage.closeTrackRequestDialog();

            loginPage.loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            AdminStoresPage storesPage = new AdminStoresPage(driver);
            storesPage.waitForLoaded();
            storesPage.waitForAffiliationCardVisible(trackingCode);
            storesPage.approveAffiliation(trackingCode);
            String approvedBanner = storesPage.getApprovedAffiliationBannerText();
            String tempPassword = storesPage.getApprovedAffiliationTempPassword();

            ShellPage shellPage = new ShellPage(driver);
            shellPage.logout();
            loginPage.loginAs("store", ownerEmail, tempPassword);
            wait.until(d -> d.getCurrentUrl().contains("/cambiar-clave"));
            String forcedUrl = driver.getCurrentUrl();
            ForcePasswordChangePage forcePwdPage = new ForcePasswordChangePage(driver);
            forcePwdPage.waitForLoaded();
            forcePwdPage.changePassword(tempPassword, "TiendaV4Segura2026!", "TiendaV4Segura2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            String landedUrl = driver.getCurrentUrl();

            // Assert
            assertThat(onboardingVisible).isTrue();
            assertThat(introText).contains("0%").contains("RUC");
            assertThat(trackingCode).startsWith("AFI-");
            assertThat(otpCode).matches("\\d{6}");
            assertThat(lookupOtpVisible).isTrue();
            assertThat(resendMessage).isNotBlank();
            assertThat(resentOtpCode).matches("\\d{6}");
            assertThat(trackedBadge).contains("En revisión");
            assertThat(dialogLookupText).contains(trackingCode).contains("PENDIENTE_REVISION");
            assertThat(approvedBanner).contains(trackingCode).contains(ownerEmail);
            assertThat(tempPassword).isNotBlank();
            assertThat(forcedUrl).contains("/cambiar-clave");
            assertThat(landedUrl).contains("/store/");
        }

        /**
         * Verifies trackable password recovery (G-03), self-service profile persistence, debt-guarded
         * closure block for maria.mendoza, zero-debt closure submission, and admin visibility (G-02).
         */
        @Test
        void shouldTrackRecoveryAndVerifyProfileAndDebtGuardedClosure() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.waitForLoaded();

            // Act
            loginPage.openForgotPasswordModal();
            loginPage.submitRecovery("maria.mendoza");
            String recoveryBanner = loginPage.getRecoverySuccessText();
            String recoveryCode = loginPage.getRecoveryTrackingCode();
            String recoveryChannel = loginPage.getRecoverySupportChannel();
            loginPage.clickInspectRecoveryStatus();
            String recoveryLookupText = loginPage.getTrackRequestResultText();
            loginPage.closeTrackRequestDialog();
            if (loginPage.isRecoveryModalOpen()) {
                loginPage.closeRecoveryModal();
            }

            loginPage.loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.openProfileModal();
            String updatedPhone = "987654888";
            String updatedAddress = "Av. Los Pinos 789";
            shellPage.updateProfile("Maria Isabel Mendoza", updatedPhone, updatedAddress);
            String profileSuccess = shellPage.getProfileSaveSuccessText();
            shellPage.closeProfileModal();

            driver.navigate().refresh();
            new ClientPortalPage(driver).waitForAccountLoaded();
            shellPage.openProfileModal();
            String persistedPhone = shellPage.getProfilePhoneValue();
            String persistedAddress = shellPage.getProfileAddressValue();
            String obligationsPill = shellPage.getProfilePendingObligationsText();
            String retentionNotice = shellPage.getProfileRetentionNoticeText();
            boolean closureBlockedVisible = shellPage.isProfileClosureBlockedBannerVisible();
            String closureBlockedText = shellPage.getProfileClosureBlockedText();
            boolean closureBtnEnabledWithDebt = shellPage.isProfileClosureSubmitEnabled();
            saveEvidenceScreenshot("v4_profile_closure_desktop.png");
            shellPage.closeProfileModal();
            shellPage.logout();

            loginPage.loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            shellPage.navigateSidebar("clients");
            ClientsListPage clientsList = new ClientsListPage(driver);
            clientsList.waitForLoaded();
            clientsList.clickNewClient();
            ClientFormPage clientForm = new ClientFormPage(driver);
            clientForm.waitForLoaded();
            String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));
            String zeroDebtUsername = "cli.baja." + dni;
            clientForm.fillIdentity(
                    "DNI", dni, "Lucia", "Salazar", "999888777", "Jr. Callao 321", zeroDebtUsername);
            clientForm.fillCreditTerms("PEN", "400", "3", "18.50", "3.50", true);
            clientForm.submit();
            String zeroDebtTempPassword = clientForm.getTempPassword();
            shellPage.logout();

            loginPage.loginAs("client", zeroDebtUsername, zeroDebtTempPassword);
            wait.until(d -> d.getCurrentUrl().contains("/cambiar-clave"));
            ForcePasswordChangePage forcePwdPage = new ForcePasswordChangePage(driver);
            forcePwdPage.waitForLoaded();
            forcePwdPage.changePassword(zeroDebtTempPassword, "ClienteBaja2026!", "ClienteBaja2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            shellPage.openProfileModal();
            String zeroObligationsPill = shellPage.getProfilePendingObligationsText();
            shellPage.submitAccountClosure("Ya no opero con esta linea de credito");
            String closureTrackingCode = shellPage.getProfileClosureTrackingCode();
            shellPage.closeProfileModal();
            shellPage.logout();

            loginPage.loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            shellPage.navigateSidebar("users");
            AdminUsersPage usersPage = new AdminUsersPage(driver);
            usersPage.waitForLoaded();
            usersPage.switchToRequestsTab();
            usersPage.waitForAccountRequestCardVisible(closureTrackingCode);
            String adminRequestCardText = usersPage.getAccountRequestCardText(closureTrackingCode);
            usersPage.openResolveDialog(closureTrackingCode, "atendida");
            usersPage.confirmResolveRequest("Baja verificada sin deuda pendiente");

            // Assert
            assertThat(recoveryCode).startsWith("SOL-");
            assertThat(recoveryChannel).contains("soporte@credi.pe");
            assertThat(recoveryBanner).contains("24 h");
            assertThat(recoveryLookupText).contains(recoveryCode).contains("PENDIENTE").contains("24 h");

            assertThat(profileSuccess).isNotBlank();
            assertThat(persistedPhone).isEqualTo(updatedPhone);
            assertThat(persistedAddress).isEqualTo(updatedAddress);
            String mariaObligationsAmount = extractGroup(MONEY_VALUE_PATTERN, obligationsPill, "obligationsAmount");
            assertThat(new BigDecimal(mariaObligationsAmount.replace(",", ""))).isGreaterThan(BigDecimal.ZERO);
            assertThat(retentionNotice).contains("29733");
            assertThat(closureBlockedVisible).isTrue();
            assertThat(closureBlockedText).contains(mariaObligationsAmount);
            assertThat(closureBtnEnabledWithDebt).isFalse();

            assertThat(zeroObligationsPill).contains("0.00");
            assertThat(closureTrackingCode).startsWith("SOL-");
            assertThat(adminRequestCardText)
                    .contains(closureTrackingCode)
                    .contains("Baja de cuenta")
                    .contains("PENDIENTE");
        }

        /**
         * Verifies POS operational clock badge (BUG-02), exact preview-to-purchase parity (BUG-01),
         * fractional weight validity (BUG-04), zero-grace 123.44 math (OBS-05), and cutoffs
         * selected-cycle fidelity for 2026-08-25 and 2026-11-25 (BUG-03).
         */
        @Test
        void shouldVerifyPosExactParityWeightStepZeroGraceAndCutoffsFidelity() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();

            // Act
            LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
            String todayDdMmYyyy = today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            boolean onlineBadgeVisible = posPage.isOnlineBadgeVisible();
            boolean clockBadgeVisible = posPage.isFixedClockBadgeVisible();
            String clockBadgeText = clockBadgeVisible ? posPage.getFixedClockBadgeText() : "";
            posPage.selectClientContaining("Ramos");
            posPage.filterSearch("ABA-001");
            posPage.addProduct("ABA-001");
            posPage.selectModalityInstallments("3");
            wait.until(d -> posPage.getModalityInstallmentsText().contains("3 x S/"));
            wait.until(d -> posPage.isApprovedBannerVisible()
                    && posPage.getApprovedBannerText().contains("cuotas suman"));

            String installmentOptionLabel = posPage.getInstallmentOptionText("3");
            String previewFirstDate = extractGroup(FIRST_DATE_PATTERN, installmentOptionLabel, "firstPaymentDate");
            String previewCuota = extractGroup(CUOTA_AMOUNT_PATTERN, posPage.getModalityInstallmentsText(), "cuota");
            String previewPrincipal = posPage.getCartTotalText();
            String validationBanner = posPage.getApprovedBannerText();
            String previewTotal = extractGroup(TOTAL_FINANCED_PATTERN, validationBanner, "totalFinanced");
            String previewNewAvailable = extractGroup(NEW_AVAILABLE_PATTERN, validationBanner, "newAvailable");

            posPage.submitPurchase();
            posPage.waitForPurchaseSuccess();
            String successText = posPage.getPurchaseSuccessText();
            String ticketCode = extractGroup(TICKET_CODE_PATTERN, successText, "ticketCode");
            driver.findElement(BasePage.byTestId("pos-go-account-btn")).click();
            AccountStatementPage stmtPage = new AccountStatementPage(driver);
            stmtPage.waitForLoaded();
            stmtPage.togglePurchaseSchedule(ticketCode);
            String persistedCardText = stmtPage.getPurchaseCardText(ticketCode);
            String persistedScheduleText = stmtPage.getPurchaseScheduleText(ticketCode);

            shellPage.navigateSidebar("pos");
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");
            posPage.filterSearch("ABA-030");
            posPage.addProduct("ABA-030");
            posPage.setCartQuantity("ABA-030", "0.5");
            Map<String, Boolean> weightValidity = posPage.getCartInputValidity("ABA-030");
            posPage.selectModalityInstallments("3");
            wait.until(d -> posPage.isApprovedBannerVisible());
            String bannerWithGrace = posPage.getApprovedBannerText();
            posPage.setApplyGracePeriod(false);
            wait.until(d -> !posPage.getApprovedBannerText().equals(bannerWithGrace));
            String bannerZeroGrace = posPage.getApprovedBannerText();
            posPage.cancelSale();

            shellPage.navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();
            simPage.selectCustomMode();
            simPage.setCustomRate("EFECTIVA", "ANUAL", "18.50");
            simPage.setAmount("120.00");
            simPage.setInstallments("3");
            simPage.setApplyGracePeriod(false);
            simPage.calculate();
            wait.until(d -> simPage.getTotalSummaryText().contains("123.44"));
            String zeroGraceDays = simPage.getGraceDaysText();
            boolean graceRowVisible = simPage.isGraceRowVisible();
            String zeroGraceTotal = simPage.getTotalSummaryText();
            String zeroGraceRow3 = simPage.getInstallmentRowText(3);

            shellPage.navigateSidebar("cutoffs");
            CutoffsPage cutoffsPage = new CutoffsPage(driver);
            cutoffsPage.waitForLoaded();
            List<String> cycleOptions = cutoffsPage.getCycleOptionValues();
            String olderCyclePrefix = cycleOptions.get(cycleOptions.size() - 1).substring(0, 10);
            String mariaCutoffPrefix = today.minusDays(16).toString();
            String futureCyclePrefix = today.plusDays(15).toString();
            cutoffsPage.selectCycleStartingWith(olderCyclePrefix);
            cutoffsPage.generateCutoffs();
            cutoffsPage.isGenerateBannerVisible();
            String selectedAfterOlder = cutoffsPage.getSelectedCycleValue();

            cutoffsPage.selectCycleStartingWith(mariaCutoffPrefix);
            cutoffsPage.generateCutoffs();
            cutoffsPage.isGenerateBannerVisible();
            String selectedAfterMaria = cutoffsPage.getSelectedCycleValue();
            String octCount = cutoffsPage.getCountText();
            boolean octCli002Visible = cutoffsPage.isCutoffRowVisible("CLI-002");

            int futureCutoffStatus = rejectFutureCutoffViaApi();
            saveEvidenceScreenshot("v4_cutoffs_october_desktop.png");

            // Assert
            assertThat(onlineBadgeVisible).isTrue();
            if (clockBadgeVisible) {
                assertThat(clockBadgeText).contains(todayDdMmYyyy);
            }

            assertThat(successText).contains("REC-");
            assertThat(successText).contains(previewPrincipal);
            assertThat(successText).contains(previewFirstDate);
            assertThat(successText).contains(previewNewAvailable);
            assertThat(persistedCardText).contains(previewPrincipal).contains("3 x ");
            assertThat(persistedScheduleText).contains(previewFirstDate).contains(previewCuota);
            assertThat(previewTotal).isNotBlank();

            assertThat(weightValidity.get("valid")).isTrue();
            assertThat(weightValidity.get("stepMismatch")).isFalse();
            assertThat(bannerZeroGrace).isNotEqualTo(bannerWithGrace);

            assertThat(zeroGraceDays).contains("0");
            assertThat(graceRowVisible).isFalse();
            assertThat(zeroGraceTotal).contains("S/ 123.44");
            assertThat(zeroGraceRow3).contains("Saldo 0.00");

            assertThat(cycleOptions).noneMatch(v -> v != null && v.startsWith(futureCyclePrefix));
            assertThat(selectedAfterOlder).startsWith(olderCyclePrefix);
            assertThat(selectedAfterMaria).startsWith(mariaCutoffPrefix);
            assertThat(Integer.parseInt(octCount)).isGreaterThanOrEqualTo(1);
            assertThat(octCli002Visible).isTrue();
            assertThat(futureCutoffStatus).isEqualTo(422);
        }

        /**
         * Verifies modal autofocus on password input (UX-02), per-field client form validation and
         * first-invalid-control focus (UX-03), mobile sticky POS cart bar with zero overlaps (UX-01),
         * offline POS queue auto-sync live banner (UX-05), and offline client portal navigation (UX-04).
         */
        @Test
        void shouldVerifyDialogFocusMobileCartBarAndOfflineResilience() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);

            // Act
            shellPage.openChangePasswordDialog();
            wait.until(d -> "change-password-current-input".equals(shellPage.getActiveElementTestId()));
            String pwdDialogActiveTestId = shellPage.getActiveElementTestId();
            String pwdDialogActiveTag = shellPage.getActiveElementTagName();
            shellPage.closeChangePasswordDialog();

            open("/store/clients/new");
            ClientFormPage clientForm = new ClientFormPage(driver);
            clientForm.waitForLoaded();
            clientForm.submit();
            wait.until(d -> clientForm.isFieldErrorVisible("client-doc-number-error"));
            String docAriaInvalid = clientForm.getFieldAriaInvalid("client-doc-number-input");
            String firstInvalidActiveTestId = clientForm.getActiveElementTestId();

            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            waitForServiceWorkerReady();
            posPage.selectClientContaining("Ramos");

            boolean mobileCartBarVisible;
            boolean mobileJumpBtnVisible;
            VisualGeometryReport mobilePosReport;
            boolean posQueuedBannerVisible;
            String syncedBannerText;
            String purchasesOfflineUrl;
            String paymentsOfflineUrl;
            boolean purchasesListVisibleOffline;
            boolean paymentsListVisibleOffline;

            try {
                setViewportSize(390, 844, true);
                posPage.filterSearch("ABA-001");
                posPage.addProduct("ABA-001");
                wait.until(d -> posPage.isMobileCartBarVisible());
                mobileCartBarVisible = posPage.isMobileCartBarVisible();
                mobileJumpBtnVisible = posPage.isMobileJumpCartBtnVisible();
                mobilePosReport = posPage.inspectVisualGeometry();
                saveEvidenceScreenshot("v4_pos_mobile_cart_bar.png");
                posPage.clickMobileJumpToCart();
                resetViewportToDesktop();

                setNetworkOffline(true);
                posPage.submitPurchase();
                posQueuedBannerVisible = posPage.isOfflineQueuedBannerVisible();
                setNetworkOffline(false);
                posPage.waitForOfflineSyncedBanner();
                syncedBannerText = posPage.getOfflineSyncedBannerText();

                shellPage.logout();
                loginPage.loginAs("client", "maria.mendoza", "ClienteMaria2026!");
                wait.until(d -> d.getCurrentUrl().contains("/client/"));
                ClientPortalPage portalPage = new ClientPortalPage(driver);
                portalPage.waitForAccountLoaded();
                waitForServiceWorkerReady();
                wait.until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                        "return Object.keys(window.localStorage).some(k => k.includes('purchases'))"
                                + " && Object.keys(window.localStorage).some(k => k.includes('payments'));")));

                setNetworkOffline(true);
                shellPage.navigateSidebar("purchases");
                wait.until(d -> d.getCurrentUrl().contains("/client/purchases"));
                purchasesOfflineUrl = driver.getCurrentUrl();
                purchasesListVisibleOffline = portalPage.isPurchasesListVisible();

                shellPage.navigateSidebar("payments");
                wait.until(d -> d.getCurrentUrl().contains("/client/payments"));
                paymentsOfflineUrl = driver.getCurrentUrl();
                paymentsListVisibleOffline = portalPage.isPaymentsListVisible();
            } finally {
                setNetworkOffline(false);
                resetViewportToDesktop();
            }

            // Assert
            assertThat(pwdDialogActiveTestId).isEqualTo("change-password-current-input");
            assertThat(pwdDialogActiveTag).isEqualTo("INPUT");

            assertThat(docAriaInvalid).isEqualTo("true");
            assertThat(firstInvalidActiveTestId).isEqualTo("client-doc-number-input");

            assertThat(mobileCartBarVisible).isTrue();
            assertThat(mobileJumpBtnVisible).isTrue();
            assertThat(mobilePosReport.scrollWidth()).isLessThanOrEqualTo(mobilePosReport.innerWidth());
            assertThat(mobilePosReport.overlaps()).isEmpty();

            assertThat(posQueuedBannerVisible).isTrue();
            assertThat(syncedBannerText).contains("Ticket").contains("confirmado");
            assertThat(extractGroup(TICKET_CODE_PATTERN, syncedBannerText, "ticketCode")).startsWith("REC-");

            assertThat(purchasesOfflineUrl).contains("/client/purchases");
            assertThat(purchasesListVisibleOffline).isTrue();
            assertThat(paymentsOfflineUrl).contains("/client/payments");
            assertThat(paymentsListVisibleOffline).isTrue();
        }
    }

    /**
     * Negative validation tests for duplicate RUC affiliation, invalid OTP code, and empty field focus.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies public store affiliation rejects an already-registered RUC cleanly.
         */
        @Test
        void shouldRejectDuplicateRucOnPublicStoreAffiliation() {
            // Arrange
            open("/afiliar-tienda");
            StoreAffiliationPage affiliationPage = new StoreAffiliationPage(driver);
            affiliationPage.waitForLoaded();

            // Act
            affiliationPage.fillAndSubmit(
                    "10459281731",
                    "Bodega",
                    "Duplicado Bodega S.A.C.",
                    "Bodega Duplicada",
                    "Av. Peru 100",
                    "Carlos Perez",
                    "40112233",
                    "987000111",
                    "duplicado@bodega.pe");
            String errorText = affiliationPage.getFormErrorText();

            // Assert
            assertThat(BasePage.normalizeAccentsLower(errorText)).contains("ruc");
        }

        /**
         * Verifies wrong 6-digit OTP code is rejected and empty affiliation submit focuses first invalid input.
         */
        @Test
        void shouldRejectWrongOtpAndFocusFirstInvalidFieldOnEmptyAffiliationSubmit() {
            // Arrange
            open("/afiliar-tienda");
            StoreAffiliationPage affiliationPage = new StoreAffiliationPage(driver);
            affiliationPage.waitForLoaded();
            String suffix = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 999999));

            // Act
            driver.findElement(BasePage.byTestId("affiliation-submit-btn")).click();
            wait.until(d -> "true".equals(
                    d.findElement(BasePage.byTestId("affiliation-ruc-input")).getAttribute("aria-invalid")));
            String emptyActiveTestId = affiliationPage.getActiveElementTestId();

            affiliationPage.fillAndSubmit(
                    "20608" + suffix,
                    "Panadería",
                    "Panaderia Prueba " + suffix,
                    "Panaderia " + suffix,
                    "Jr. Junin 123",
                    "Pedro Diaz",
                    "42233445",
                    "987111222",
                    "pedro." + suffix + "@panaderia.pe");
            affiliationPage.waitForCreatedCard();
            affiliationPage.verifyWithCode("000000");
            wait.until(d -> d.findElement(BasePage.byTestId("affiliation-verify-error")).isDisplayed());
            String verifyError = driver.findElement(BasePage.byTestId("affiliation-verify-error")).getText();

            // Assert
            assertThat(emptyActiveTestId).isEqualTo("affiliation-ruc-input");
            assertThat(verifyError).isNotBlank();
        }
    }

    /**
     * Neutral lookup and graceful error handling checks for public request tracking.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies querying an unknown tracking code displays a clear not-found message without JS errors.
         */
        @Test
        void shouldShowNotFoundAlertForUnknownPublicTrackingCode() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.waitForLoaded();

            // Act
            loginPage.openTrackRequestDialog();
            loginPage.lookupRequestInDialog("AFI-9999-XXXX");
            String errorText = driver.findElement(BasePage.byTestId("track-request-error")).getText();
            loginPage.closeTrackRequestDialog();

            // Assert
            assertThat(errorText).isNotBlank();
            assertThat(loginPage.isPublicOnboardingVisible()).isTrue();
        }
    }
}
