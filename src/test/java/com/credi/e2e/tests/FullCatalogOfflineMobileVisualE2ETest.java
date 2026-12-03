package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.AccountStatementPage;
import com.credi.e2e.pages.AdminStoresPage;
import com.credi.e2e.pages.BasePage;
import com.credi.e2e.pages.BasePage.VisualGeometryReport;
import com.credi.e2e.pages.CatalogPage;
import com.credi.e2e.pages.ClientFormPage;
import com.credi.e2e.pages.ClientPortalPage;
import com.credi.e2e.pages.ClientsListPage;
import com.credi.e2e.pages.CollectionsPage;
import com.credi.e2e.pages.ForcePasswordChangePage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.PosPage;
import com.credi.e2e.pages.ShellPage;
import com.credi.e2e.pages.SimulatorPage;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exhaustive E2E suite verifying expanded V3 real stock photos, stock search by name,
 * fractional POS weights, modality exclusivity conflicts, self-service password change,
 * offline-first PWA operation via CDP, and multi-viewport visual geometry with zero overlaps.
 */
@Order(8)
@DisplayName("8. Full Catalog, Offline PWA, Mobile & Visual Geometry E2E")
class FullCatalogOfflineMobileVisualE2ETest extends BaseE2ETest {

    private static final List<String> STORE_A_ACTIVE_CODES = List.of(
            "ABA-001", "ABA-014", "LAC-003", "ABA-022",
            "ABA-002", "ABA-003", "ABA-004", "ABA-005", "ABA-006", "ABA-007",
            "ABA-030", "ABA-031", "ABA-050",
            "LAC-004", "LAC-005", "LAC-008", "LAC-009",
            "BEB-002",
            "LIM-001", "LIM-002", "LIM-003",
            "CUI-001", "PAN-010", "CUI-002", "CUI-003", "SRV-001",
            "CAN-001", "ELE-001", "ELE-002", "ELE-003");

    private static final List<String> STORE_A_OUT_OF_STOCK_CODES = List.of("BEB-003");

    private static final List<String> STORE_A_INACTIVE_CODES = List.of("BEB-010", "LIM-015");

    private static final List<String> STORE_B_BAKERY_CODES = List.of(
            "PAN-001", "PAN-002", "PAN-003", "PAN-004", "PAN-005", "PAN-006");

    private List<String> collectAllPaginatedCodesAndImages(CatalogPage catalogPage, List<String> imageFailures) {
        Set<String> collected = new LinkedHashSet<>();
        while (true) {
            collected.addAll(catalogPage.getVisibleProductCodes());
            imageFailures.addAll(catalogPage.findInvalidProductImages());
            String indicator = catalogPage.getPageIndicatorText();
            String[] parts = indicator.replace("Pagina ", "").split(" de ");
            int current = Integer.parseInt(parts[0].trim());
            int total = Integer.parseInt(parts[1].trim());
            if (current >= total) {
                break;
            }
            String nextPrefix = "Pagina " + (current + 1) + " de ";
            catalogPage.goToNextPage();
            wait.until(d -> catalogPage.getPageIndicatorText().startsWith(nextPrefix));
        }
        return new ArrayList<>(collected);
    }

    private void auditViewport(
            BasePage page,
            String routeLabel,
            int width,
            int height,
            boolean mobile,
            List<String> diagnostics) {
        setViewportSize(width, height, mobile);
        wait.until(d -> page.inspectVisualGeometry().innerWidth() == width);
        VisualGeometryReport report = page.inspectVisualGeometry();
        if (report.lucideCount() != 0) {
            diagnostics.add(routeLabel + " [" + width + "x" + height + "] lucideCount=" + report.lucideCount());
        }
        if (report.visibleOutlineSvgCount() < 1) {
            diagnostics.add(routeLabel + " [" + width + "x" + height + "] visibleOutlineSvgCount="
                    + report.visibleOutlineSvgCount());
        }
        if (report.emptyOutlineSvgCount() != 0) {
            diagnostics.add(routeLabel + " [" + width + "x" + height + "] emptyOutlineSvgCount="
                    + report.emptyOutlineSvgCount());
        }
        if (report.scrollWidth() > report.innerWidth()) {
            diagnostics.add(routeLabel + " [" + width + "x" + height + "] horizontalOverflow="
                    + report.scrollWidth() + ">" + report.innerWidth());
        }
        if (!report.overlaps().isEmpty()) {
            diagnostics.add(routeLabel + " [" + width + "x" + height + "] overlaps=" + report.overlaps());
        }
    }

    private void auditRouteAcrossViewports(BasePage page, String routeLabel, List<String> diagnostics) {
        auditViewport(page, routeLabel, 1440, 900, false, diagnostics);
        auditViewport(page, routeLabel, 768, 1024, false, diagnostics);
        auditViewport(page, routeLabel, 390, 844, true, diagnostics);
        setViewportSize(1440, 900, false);
    }

    /**
     * Positive full-stack catalog photo, POS fractional/modality, offline PWA, and visual geometry tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies all 29 Store A photos, stock photo search by name, and all 6 Store B bakery photos load cleanly.
         */
        @Test
        void shouldVerifyAllSeededStockPhotosAndCreateProductByStockSearch() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();
            String customCode = "E2E-AZR-" + ThreadLocalRandom.current().nextInt(1000, 9999);

            // Act
            catalogPage.filterStatus("ACTIVO");
            catalogPage.awaitProductCardInvisible("BEB-010");
            catalogPage.awaitProductCardInvisible("BEB-003");
            List<String> storeAImageFailures = new ArrayList<>();
            List<String> activeOnlyCodes = collectAllPaginatedCodesAndImages(catalogPage, storeAImageFailures);

            catalogPage.filterStatus("AGOTADO");
            catalogPage.waitForProductCardVisible("BEB-003");
            List<String> agotadoCodes = collectAllPaginatedCodesAndImages(catalogPage, storeAImageFailures);

            catalogPage.filterStatus("BAJA");
            catalogPage.waitForProductCardVisible("BEB-010");
            catalogPage.waitForProductCardVisible("LIM-015");
            List<String> inactiveCodes = collectAllPaginatedCodesAndImages(catalogPage, storeAImageFailures);

            catalogPage.filterStatus("TODOS");
            catalogPage.waitForLoaded();
            List<String> allStoreACodes = collectAllPaginatedCodesAndImages(catalogPage, storeAImageFailures);

            catalogPage.filterStatus("ACTIVO");
            catalogPage.createProductWithStockPhoto(
                    customCode,
                    "Bolsa",
                    "azucar rubia",
                    "Abarrotes",
                    "Cartavio",
                    "Distribuidora Norte",
                    "4.20",
                    "4.50",
                    true,
                    true);
            String createSuccess = catalogPage.getFormSuccessText();
            catalogPage.search(customCode);
            catalogPage.waitForProductCardVisible(customCode);
            String createdCardImageSrc = catalogPage.getProductCardImageSrc(customCode);

            shellPage.logout();
            new LoginPage(driver).loginAs("store", "rosa@santarosa.pe", "RosaSanta2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            shellPage.navigateSidebar("catalog");
            catalogPage.waitForLoaded();
            List<String> storeBCodes = catalogPage.getVisibleProductCodes();
            List<String> storeBImageFailures = catalogPage.findInvalidProductImages();
            String pan001Src = catalogPage.getProductCardImageSrc("PAN-001");

            // Assert
            assertThat(activeOnlyCodes).containsAll(STORE_A_ACTIVE_CODES);
            assertThat(activeOnlyCodes).doesNotContainAnyElementsOf(STORE_A_INACTIVE_CODES);
            assertThat(activeOnlyCodes).doesNotContainAnyElementsOf(STORE_A_OUT_OF_STOCK_CODES);
            assertThat(agotadoCodes).containsAll(STORE_A_OUT_OF_STOCK_CODES);
            assertThat(inactiveCodes).containsAll(STORE_A_INACTIVE_CODES);
            assertThat(allStoreACodes).containsAll(STORE_A_ACTIVE_CODES);
            assertThat(allStoreACodes).containsAll(STORE_A_OUT_OF_STOCK_CODES);
            assertThat(allStoreACodes).containsAll(STORE_A_INACTIVE_CODES);
            assertThat(storeAImageFailures).isEmpty();

            assertThat(createSuccess).contains(customCode);
            assertThat(createdCardImageSrc.toLowerCase(Locale.ROOT)).endsWith(".jpg");
            assertThat(createdCardImageSrc.toLowerCase(Locale.ROOT)).doesNotEndWith(".svg");

            assertThat(storeBCodes).containsAll(STORE_B_BAKERY_CODES);
            assertThat(storeBImageFailures).isEmpty();
            assertThat(pan001Src.toLowerCase(Locale.ROOT)).endsWith(".jpg");
        }

        /**
         * Verifies fractional POS weight 0.500 kg, zero-surcharge LAC-009, modality conflicts,
         * and self-service password change dialog for a freshly created neighbor client.
         */
        @Test
        void shouldVerifyFractionalPosSaleModalityConflictZeroSurchargeAndChangePassword() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");

            // Act
            posPage.filterSearch("LAC-009");
            String lac009CardText = posPage.getProductCardText("LAC-009");

            posPage.filterSearch("ABA-030");
            posPage.addProduct("ABA-030");
            posPage.setCartQuantity("ABA-030", "0.500");
            wait.until(d -> posPage.getCartTotalText().contains("4.75"));
            String fractionalCartItemText = posPage.getCartItemText("ABA-030");
            String fractionalTotalText = posPage.getCartTotalText();
            posPage.submitPurchase();
            posPage.waitForPurchaseSuccess();
            String fractionalSuccessText = posPage.getPurchaseSuccessText();

            posPage.filterSearch("ABA-050");
            posPage.addProduct("ABA-050");
            posPage.awaitModalitySingleDisabled();
            boolean singleEnabledWithAba050 = posPage.isModalitySingleEnabled();
            String singleDisabledNote = posPage.getSinglePayDisabledNoteText();

            posPage.filterSearch("ABA-022");
            posPage.addProduct("ABA-022");
            boolean conflictVisible = posPage.isModalityConflictVisible();
            String conflictText = posPage.getModalityConflictText();
            wait.until(d -> !posPage.isSubmitEnabled());
            boolean submitEnabledOnConflict = posPage.isSubmitEnabled();
            posPage.cancelSale();

            shellPage.navigateSidebar("clients");
            ClientsListPage clientsListPage = new ClientsListPage(driver);
            clientsListPage.waitForLoaded();
            clientsListPage.clickNewClient();
            ClientFormPage clientForm = new ClientFormPage(driver);
            clientForm.waitForLoaded();
            String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));
            String clientUsername = "cli.pwd." + dni;
            clientForm.fillIdentity(
                    "DNI", dni, "Valeria", "Paredes", "987654111", "Jr. Miraflores 202", clientUsername);
            clientForm.fillCreditTerms("PEN", "500", "3", "18.50", "3.50", true);
            clientForm.submit();
            String tempPassword = clientForm.getTempPassword();

            shellPage.logout();
            LoginPage loginPage = new LoginPage(driver);
            loginPage.loginAs("client", clientUsername, tempPassword);
            wait.until(d -> d.getCurrentUrl().contains("/cambiar-clave"));
            ForcePasswordChangePage forcePwdPage = new ForcePasswordChangePage(driver);
            forcePwdPage.waitForLoaded();
            String firstNewPassword = "CrediPrimerCambio2026!";
            forcePwdPage.changePassword(tempPassword, firstNewPassword, firstNewPassword);
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            ClientPortalPage portalPage = new ClientPortalPage(driver);
            portalPage.waitForAccountLoaded();

            shellPage.openChangePasswordDialog();
            boolean changeDialogOpened = shellPage.isChangePasswordDialogOpen();
            String updatedPassword = "CrediNuevo2026!";
            shellPage.submitChangePassword(firstNewPassword, updatedPassword, updatedPassword);
            String pwdSuccessText = shellPage.getChangePasswordSuccessText();
            shellPage.closeChangePasswordDialog();
            shellPage.logout();

            loginPage.loginAs("client", clientUsername, firstNewPassword);
            String oldPasswordError = loginPage.getErrorBannerText();

            loginPage.loginAs("client", clientUsername, updatedPassword);
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            String landedUrlWithNewPassword = driver.getCurrentUrl();

            // Assert
            assertThat(lac009CardText).contains("S/ 18.00").contains("contado S/ 18.00");
            assertThat(fractionalCartItemText).contains("S/ 4.75");
            assertThat(fractionalTotalText).contains("4.75");
            assertThat(fractionalSuccessText).contains("Compra registrada");

            assertThat(singleEnabledWithAba050).isFalse();
            assertThat(BasePage.normalizeAccentsLower(singleDisabledNote)).contains("solo en cuotas");
            assertThat(conflictVisible).isTrue();
            assertThat(BasePage.normalizeAccentsLower(conflictText)).contains("conflicto de modalidad");
            assertThat(submitEnabledOnConflict).isFalse();

            assertThat(changeDialogOpened).isTrue();
            assertThat(BasePage.normalizeAccentsLower(pwdSuccessText)).contains("actualiz");
            assertThat(oldPasswordError).isNotBlank();
            assertThat(landedUrlWithNewPassword).contains("/client/");
        }

        /**
         * Verifies true offline-first PWA execution via Chrome DevTools CDP for cached catalog photos,
         * offline stock search, local 360/30 French simulator, offline POS queueing, and online sync.
         */
        @Test
        void shouldOperateCatalogStockSearchSimulatorAndPosQueueOfflineViaCdpAndSyncOnline() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            waitForServiceWorkerReady();

            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();
            catalogPage.findInvalidProductImages();

            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.selectClientContaining("Ramos");

            shellPage.navigateSidebar("simulator");
            SimulatorPage simPage = new SimulatorPage(driver);
            simPage.waitForLoaded();
            simPage.selectClientContaining("Mendoza");

            boolean offlineBannerVisibleInSim;
            String offlineSimBadge;
            String simGraceDays;
            String simCapitalized;
            String simTem;
            String simConstantInstallment;
            String simRow1;
            String simRow2;
            String simRow3;
            String simTotal;

            List<String> offlineCatalogImageFailures;
            int offlineStockCount;
            String offlineStockOption0Text;

            String offlineBannerInPos;
            String offlinePosBadge;
            boolean offlineQueuedVisible;
            String offlineQueuedText;
            boolean offlineQueueBadgeVisible;
            String offlineQueueBadgeText;

            String restoredPosBadge;
            boolean queueClearedAfterOnline;

            // Act
            LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
            int cutoffDay = Math.min(today.minusDays(16).getDayOfMonth(), 28);
            int payDay = Math.min(today.plusDays(25).getDayOfMonth(), 28);
            LocalDate targetCutoff = today.minusDays(16);
            LocalDate targetPay = payDay > cutoffDay
                    ? targetCutoff.withDayOfMonth(payDay)
                    : targetCutoff.plusMonths(1).withDayOfMonth(payDay);
            String simPurchaseDateTime = targetPay.minusDays(16) + "T10:00";
            try {
                setNetworkOffline(true);
                offlineBannerVisibleInSim = shellPage.isOfflineBannerVisible();
                simPage.selectClientContaining("Mendoza");
                simPage.setAmount("120.00");
                simPage.setInstallments("3");
                simPage.setPurchaseDateTime(simPurchaseDateTime);
                simPage.calculate();
                wait.until(d -> simPage.getCapitalizedPrincipalText().contains("120.91"));
                simPage.isOfflineBadgeVisible();
                offlineSimBadge = simPage.getOfflineBadgeText();
                simGraceDays = simPage.getGraceDaysText();
                simCapitalized = simPage.getCapitalizedPrincipalText();
                simTem = simPage.getTemText();
                simConstantInstallment = simPage.getConstantInstallmentText();
                simRow1 = simPage.getInstallmentRowText(1);
                simRow2 = simPage.getInstallmentRowText(2);
                simRow3 = simPage.getInstallmentRowText(3);
                simTotal = simPage.getTotalSummaryText();

                shellPage.navigateSidebar("catalog");
                catalogPage.waitForLoaded();
                offlineCatalogImageFailures = catalogPage.findInvalidProductImages();
                catalogPage.enterDescription("arroz");
                catalogPage.waitForStockResults();
                offlineStockCount = catalogPage.getStockOptionCount();
                offlineStockOption0Text = driver
                        .findElement(By.cssSelector("[data-testid='catalog-stock-option-0']"))
                        .getText();
                catalogPage.enterDescription("");

                shellPage.navigateSidebar("pos");
                posPage.waitForLoaded();
                offlineBannerInPos = shellPage.getOfflineBannerText();
                offlinePosBadge = posPage.getOnlineBadgeText();
                posPage.selectClientContaining("Ramos");
                posPage.filterSearch("ABA-001");
                posPage.addProduct("ABA-001");
                posPage.submitPurchase();
                offlineQueuedVisible = posPage.isOfflineQueuedBannerVisible();
                offlineQueuedText = posPage.getOfflineQueuedBannerText();
                offlineQueueBadgeVisible = shellPage.isOfflineQueueBadgeVisible();
                offlineQueueBadgeText = shellPage.getOfflineQueueBadgeText();

                setNetworkOffline(false);
                wait.until(d -> BasePage.normalizeAccentsLower(posPage.getOnlineBadgeText()).contains("en linea"));
                shellPage.waitForOfflineQueueCleared();
                restoredPosBadge = posPage.getOnlineBadgeText();
                queueClearedAfterOnline = !shellPage.isOfflineQueueBadgeVisible();
            } finally {
                setNetworkOffline(false);
            }

            // Assert
            assertThat(offlineBannerVisibleInSim).isTrue();
            assertThat(BasePage.normalizeAccentsLower(offlineSimBadge)).contains("sin conexion");
            assertThat(simGraceDays).contains("16");
            assertThat(simCapitalized).contains("120.91");
            assertThat(simTem).contains("1.4245748");
            assertThat(simConstantInstallment).contains("41.46");
            assertThat(simRow1).contains("41.46");
            assertThat(simRow2).contains("41.46");
            assertThat(simRow3).contains("41.45").contains("Saldo 0.00");
            assertThat(simTotal).contains("124.37");

            assertThat(offlineCatalogImageFailures).isEmpty();
            assertThat(offlineStockCount).isGreaterThan(0);
            assertThat(BasePage.normalizeAccentsLower(offlineStockOption0Text)).contains("arroz");

            assertThat(BasePage.normalizeAccentsLower(offlineBannerInPos)).contains("sin conexion");
            assertThat(BasePage.normalizeAccentsLower(offlinePosBadge)).isEqualTo("sin conexion");
            assertThat(offlineQueuedVisible).isTrue();
            assertThat(offlineQueuedText).contains("Ramos").contains("24.50");
            assertThat(offlineQueueBadgeVisible).isTrue();
            assertThat(offlineQueueBadgeText).contains("1 pendiente");

            assertThat(BasePage.normalizeAccentsLower(restoredPosBadge)).isEqualTo("en linea");
            assertThat(queueClearedAfterOnline).isTrue();
        }

        /**
         * Audits Desktop 1440x900, Tablet 768x1024, and Mobile 390x844 across key screens for zero Lucide
         * remnants, rendered outline SVGs, zero horizontal overflow, zero overlaps, and zero console errors.
         */
        @Test
        void shouldPassMobileFirstAndVisualGeometryAuditAcrossViewports() {
            // Arrange
            List<String> diagnostics = new ArrayList<>();
            boolean mobileSheetOpened;
            boolean sheetCatalogVisible;

            // Act
            try {
                open("/login");
                LoginPage loginPage = new LoginPage(driver);
                loginPage.waitForLoaded();
                clearBrowserLogs();
                auditRouteAcrossViewports(loginPage, "/login", diagnostics);

                loginPage.loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
                wait.until(d -> d.getCurrentUrl().contains("/store/"));
                ShellPage shellPage = new ShellPage(driver);
                ClientsListPage clientsPage = new ClientsListPage(driver);
                clientsPage.waitForLoaded();
                auditRouteAcrossViewports(clientsPage, "/store/clients", diagnostics);

                shellPage.navigateSidebar("catalog");
                CatalogPage catalogPage = new CatalogPage(driver);
                catalogPage.waitForLoaded();
                auditRouteAcrossViewports(catalogPage, "/store/catalog", diagnostics);

                shellPage.navigateSidebar("pos");
                PosPage posPage = new PosPage(driver);
                posPage.waitForLoaded();
                auditRouteAcrossViewports(posPage, "/store/pos", diagnostics);

                shellPage.navigateSidebar("simulator");
                SimulatorPage simPage = new SimulatorPage(driver);
                simPage.waitForLoaded();
                auditRouteAcrossViewports(simPage, "/store/simulator", diagnostics);

                shellPage.navigateSidebar("collections");
                CollectionsPage collectionsPage = new CollectionsPage(driver);
                collectionsPage.waitForLoaded();
                auditRouteAcrossViewports(collectionsPage, "/store/collections", diagnostics);

                shellPage.navigateSidebar("accounts");
                AccountStatementPage accountStatementPage = new AccountStatementPage(driver);
                accountStatementPage.waitForLoaded();
                auditRouteAcrossViewports(accountStatementPage, "/store/accounts", diagnostics);

                setViewportSize(390, 844, true);
                shellPage.openMobileMoreSheet();
                mobileSheetOpened = shellPage.isMobileMoreSheetOpen();
                sheetCatalogVisible = !driver.findElements(BasePage.byTestId("nav-sheet-catalog")).isEmpty()
                        && driver.findElement(BasePage.byTestId("nav-sheet-catalog")).isDisplayed();
                shellPage.closeMobileMoreSheet();
                resetViewportToDesktop();

                shellPage.logout();
                loginPage.loginAs("client", "maria.mendoza", "ClienteMaria2026!");
                wait.until(d -> d.getCurrentUrl().contains("/client/"));
                ClientPortalPage portalPage = new ClientPortalPage(driver);
                portalPage.waitForAccountLoaded();
                auditRouteAcrossViewports(portalPage, "/client/account", diagnostics);

                shellPage.logout();
                loginPage.loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
                wait.until(d -> d.getCurrentUrl().contains("/admin/"));
                AdminStoresPage storesPage = new AdminStoresPage(driver);
                storesPage.waitForLoaded();
                auditRouteAcrossViewports(storesPage, "/admin/stores", diagnostics);
            } finally {
                resetViewportToDesktop();
            }

            // Assert
            assertThat(diagnostics).isEmpty();
            assertThat(mobileSheetOpened).isTrue();
            assertThat(sheetCatalogVisible).isTrue();
            assertNoSevereBrowserErrors();
        }

        /**
         * Verifies the store clients list due-today pills: CLI-001 S/ 143.19 and CLI-002 S/ 0.00.
         */
        @Test
        void shouldShowClientsListDueTodayPills() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("clients");
            ClientsListPage clientsPage = new ClientsListPage(driver);
            clientsPage.waitForLoaded();

            // Act
            String cli001Due = clientsPage.getClientDueTodayText("CLI-001");
            String cli002Due = clientsPage.getClientDueTodayText("CLI-002");

            // Assert
            assertThat(cli001Due).contains("S/ 143.19");
            assertThat(cli002Due).contains("S/ 0.00");
        }

        /**
         * Verifies the client portal for Maria shows the "Por vencer" card with S/ 128.61 due on next cycle date.
         */
        @Test
        void shouldShowMariaUpcomingCardWithTotalAndDueDate() {
            // Arrange
            String expectedUpcomingDate = LocalDate.now(ZoneId.of("America/Lima"))
                    .plusDays(25)
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            open("/login");
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            ClientPortalPage portalPage = new ClientPortalPage(driver);
            portalPage.waitForAccountLoaded();

            // Act
            boolean upcomingVisible = portalPage.isUpcomingCardVisible();
            String upcomingTotal = portalPage.getUpcomingTotalText();
            String upcomingCardText = portalPage.getUpcomingCardText();

            // Assert
            assertThat(upcomingVisible).isTrue();
            assertThat(upcomingTotal).contains("S/ 128.61");
            assertThat(upcomingCardText).contains(expectedUpcomingDate);
        }

        /**
         * Verifies Collections for Maria renders the print-only pending debt ticket (143.19) in the DOM
         * and that the shell sidebar is hidden when printing. No payment is registered.
         */
        @Test
        void shouldRenderPendingPrintTicketAndHideSidebarOnPrint() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("collections");
            CollectionsPage collectionsPage = new CollectionsPage(driver);
            collectionsPage.waitForLoaded();

            // Act
            collectionsPage.selectClientContaining("Mendoza");
            String ticketText = collectionsPage.getPendingPrintTicketTextContent();
            String sidebarClasses = shellPage.getSidebarClassAttribute();

            // Assert
            assertThat(ticketText).contains("143.19");
            assertThat(sidebarClasses.split("\\s+")).contains("print:hidden");
        }
    }

    /**
     * Negative E2E validation tests for change-password security and unknown stock search handling.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies submitting a wrong current password in the native change-password dialog shows an error.
         */
        @Test
        void shouldRejectWrongCurrentPasswordInChangePasswordDialog() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.openChangePasswordDialog();

            // Act
            shellPage.submitChangePassword("ClaveIncorrecta99!", "NuevaClave2026!", "NuevaClave2026!");
            String errorText = shellPage.getChangePasswordErrorText();
            boolean dialogRemainsOpen = shellPage.isChangePasswordDialogOpen();
            shellPage.closeChangePasswordDialog();

            // Assert
            assertThat(BasePage.normalizeAccentsLower(errorText)).contains("contrasena actual es incorrecta");
            assertThat(dialogRemainsOpen).isTrue();
        }

        /**
         * Verifies an unknown stock photo query handles empty suggestions safely without crashing the catalog form.
         */
        @Test
        void shouldHandleUnknownStockPhotoQuerySafelyWithoutCrash() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();
            clearBrowserLogs();

            // Act
            catalogPage.enterDescription("zzzzqxj9999inexistente");
            catalogPage.clickStockPhotoSearch();
            wait.until(d -> {
                var btn = d.findElement(BasePage.byTestId("catalog-stock-search-btn"));
                return btn.isEnabled() && !btn.getText().contains("Buscando");
            });
            boolean stockResultsVisible = catalogPage.hasStockResults();
            int optionCount = catalogPage.getStockOptionCount();
            boolean submitButtonReady = !driver.findElements(BasePage.byTestId("catalog-submit-btn")).isEmpty()
                    && driver.findElement(BasePage.byTestId("catalog-submit-btn")).isDisplayed();

            // Assert
            assertThat(stockResultsVisible).isFalse();
            assertThat(optionCount).isZero();
            assertThat(submitButtonReady).isTrue();
            assertNoSevereBrowserErrors();
        }
    }

    /**
     * Neutral mobile offline-first resilience test for the Client Portal view.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies client role offline in mobile 390x844 views cached Debes pagar hoy (143.19)
         * and Disponible (74.83) cleanly with zero horizontal overflow.
         */
        @Test
        void shouldDisplayCachedClientAccountOfflineInMobileViewport() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            ClientPortalPage portalPage = new ClientPortalPage(driver);
            ShellPage shellPage = new ShellPage(driver);
            portalPage.waitForAccountLoaded();
            waitForServiceWorkerReady();
            driver.navigate().refresh();
            portalPage.waitForAccountLoaded();

            boolean offlineBannerVisible;
            String dueTodayCardText;
            String availableCardText;
            VisualGeometryReport mobileReport;

            // Act
            try {
                setViewportSize(390, 844, true);
                setNetworkOffline(true);
                driver.navigate().refresh();
                portalPage.waitForAccountLoaded();
                offlineBannerVisible = shellPage.isOfflineBannerVisible();
                dueTodayCardText = portalPage.getDueTodayCardText();
                availableCardText = portalPage.getAvailableCardText();
                mobileReport = portalPage.inspectVisualGeometry();
            } finally {
                setNetworkOffline(false);
                resetViewportToDesktop();
            }

            // Assert
            assertThat(offlineBannerVisible).isTrue();
            assertThat(dueTodayCardText).contains("Debes pagar hoy").contains("143.19");
            assertThat(availableCardText).containsIgnoringCase("disponible").contains("74.83");
            assertThat(mobileReport.scrollWidth()).isLessThanOrEqualTo(mobileReport.innerWidth());
            assertThat(mobileReport.overlaps()).isEmpty();
        }
    }
}
