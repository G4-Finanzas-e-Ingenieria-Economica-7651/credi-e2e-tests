package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.AccountStatementPage;
import com.credi.e2e.pages.CatalogPage;
import com.credi.e2e.pages.ClientPortalPage;
import com.credi.e2e.pages.ClientsListPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for Client Portal self-service views and multi-tenant / role-based isolation.
 */
@Order(9)
@DisplayName("9. Client Portal & Tenant Isolation E2E")
class ClientPortalAndTenantIsolationE2ETest extends BaseE2ETest {

    /**
     * Positive Client Portal account summary, conditions, purchases, payments, and PDF export tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies CLI-001 portal shows 142.85 due, 75.17 available, terms, purchases, payments, and exports PDF.
         */
        @Test
        void shouldDisplayCli001PortalSummaryPurchasesPaymentsAndPdfExport() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            ClientPortalPage portalPage = new ClientPortalPage(driver);
            ShellPage shellPage = new ShellPage(driver);
            portalPage.waitForAccountLoaded();
            clearBrowserLogs();

            // Act
            String greeting = portalPage.getGreetingText();
            String totalDue = portalPage.getTotalDueText();
            String availableCredit = portalPage.getAvailableCreditText();
            boolean conditionsVisible = portalPage.isConditionsCardVisible();
            String conditionsText = portalPage.getConditionsCardText();
            portalPage.clickDownloadPdf();

            portalPage.goToPurchases();
            boolean purchasesVisible = portalPage.isPurchasesListVisible();
            portalPage.expandPurchaseSchedule("REC-8102");
            boolean scheduleVisible = portalPage.isPurchaseScheduleVisible("REC-8102");

            shellPage.navigateSidebar("payments");
            wait.until(d -> d.getCurrentUrl().contains("/client/payments"));
            boolean paymentsVisible = portalPage.isPaymentsListVisible();

            // Assert
            assertThat(greeting).contains("Hola");
            assertThat(totalDue).contains("142.85");
            assertThat(availableCredit).contains("75.17");
            assertThat(conditionsVisible).isTrue();
            assertThat(conditionsText).contains("18.50 %").contains("3.50 %").contains("500.00");
            assertThat(purchasesVisible).isTrue();
            assertThat(scheduleVisible).isTrue();
            assertThat(paymentsVisible).isTrue();
            assertNoSevereBrowserErrors();
        }
    }

    /**
     * Negative security tests verifying Store B tenant isolation and Client role URL blocking.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies Store B admin cannot view any Bodega Don Jose clients, products, or account statements.
         */
        @Test
        void shouldEnforceCrossTenantIsolationForStoreBAdmin() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "rosa@santarosa.pe", "RosaSanta2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ClientsListPage clientsPage = new ClientsListPage(driver);
            CatalogPage catalogPage = new CatalogPage(driver);
            AccountStatementPage accountsPage = new AccountStatementPage(driver);

            // Act
            open("/store/clients");
            clientsPage.waitForLoaded();
            boolean clientsEmpty = clientsPage.isEmptyStateVisible();
            boolean hasCli001Card = clientsPage.isClientCardVisible("CLI-001");
            String clientsPageSource = driver.getPageSource();

            open("/store/catalog");
            catalogPage.waitForLoaded();
            boolean catalogEmpty = catalogPage.isEmptyStateVisible();
            List<String> storeBCodes = catalogPage.getVisibleProductCodes();
            boolean hasAba001Card = catalogPage.isProductCardVisible("ABA-001");
            String catalogPageSource = driver.getPageSource();

            open("/store/accounts");
            accountsPage.waitForLoaded();
            boolean accountsEmpty = accountsPage.isEmptyStateVisible();
            String accountsPageSource = driver.getPageSource();

            // Assert
            assertThat(clientsEmpty).isTrue();
            assertThat(hasCli001Card).isFalse();
            assertThat(clientsPageSource).doesNotContain("Maria Isabel").doesNotContain("CLI-001");

            assertThat(catalogEmpty).isFalse();
            assertThat(storeBCodes).containsExactlyInAnyOrder(
                    "PAN-001", "PAN-002", "PAN-003", "PAN-004", "PAN-005", "PAN-006");
            assertThat(hasAba001Card).isFalse();
            assertThat(catalogPageSource).doesNotContain("ABA-001").doesNotContain("Arroz superior");

            assertThat(accountsEmpty).isTrue();
            assertThat(accountsPageSource).doesNotContain("Maria Isabel").doesNotContain("CLI-001");
        }

        /**
         * Verifies Client role cannot access Store POS, Store Clients, or System Admin routes.
         */
        @Test
        void shouldBlockClientFromStoreAndAdminRoutes() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            String[] forbiddenRoutes = {"/store/pos", "/store/clients", "/admin/stores", "/admin/users"};
            List<String> resolvedUrls = new ArrayList<>();

            // Act
            for (String route : forbiddenRoutes) {
                open(route);
                wait.until(d -> d.getCurrentUrl().contains("/client/"));
                resolvedUrls.add(driver.getCurrentUrl());
            }

            // Assert
            assertThat(resolvedUrls).hasSize(4);
            assertThat(resolvedUrls).allMatch(url -> url.contains("/client/"));
        }
    }

    /**
     * Neutral purchase history filtering tests by modality chip.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies filtering client purchases by CUOTAS, PAGO_UNICO, and TODAS displays matching records.
         */
        @Test
        void shouldFilterClientPurchasesByModality() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            new ShellPage(driver).navigateSidebar("purchases");
            wait.until(d -> d.getCurrentUrl().contains("/client/purchases"));
            ClientPortalPage portalPage = new ClientPortalPage(driver);
            portalPage.isPurchasesListVisible();

            // Act
            portalPage.filterPurchases("CUOTAS");
            boolean cuotasShows8102 = portalPage.awaitPurchaseCardVisible("REC-8102");
            boolean cuotasHides8840 = portalPage.awaitPurchaseCardInvisible("REC-8840");

            portalPage.filterPurchases("PAGO_UNICO");
            boolean singleShows8840 = portalPage.awaitPurchaseCardVisible("REC-8840");
            boolean singleHides8102 = portalPage.awaitPurchaseCardInvisible("REC-8102");

            portalPage.filterPurchases("TODAS");
            boolean allShows8102 = portalPage.awaitPurchaseCardVisible("REC-8102");
            boolean allShows8840 = portalPage.awaitPurchaseCardVisible("REC-8840");

            // Assert
            assertThat(cuotasShows8102).isTrue();
            assertThat(cuotasHides8840).isTrue();
            assertThat(singleShows8840).isTrue();
            assertThat(singleHides8102).isTrue();
            assertThat(allShows8102).isTrue();
            assertThat(allShows8840).isTrue();
        }
    }
}
