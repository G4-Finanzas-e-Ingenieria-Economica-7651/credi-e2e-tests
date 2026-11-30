package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.AdminAuditPage;
import com.credi.e2e.pages.AdminRateCapsPage;
import com.credi.e2e.pages.AdminStoresPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for System Admin Store onboarding/lifecycle, BCRP Rate Caps, and Audit Log.
 */
@Order(2)
@DisplayName("2. Admin Stores & BCRP E2E")
class AdminStoresAndBcrpE2ETest extends BaseE2ETest {

    /**
     * Positive workflows for store lifecycle, BCRP cap inspection, and audit log viewing.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies creating a store, deactivating it into Inactive tab, and reactivating it back to Active.
         */
        @Test
        void shouldCreateDeactivateAndReactivateStore() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            AdminStoresPage storesPage = new AdminStoresPage(driver);
            storesPage.waitForLoaded();
            int randomNine = ThreadLocalRandom.current().nextInt(100_000_000, 999_999_999);
            String uniqueRuc = "20" + randomNine;
            String adminEmail = "admin." + uniqueRuc + "@tienda.pe";

            // Act
            storesPage.createStore(
                    uniqueRuc, "Bodega E2E " + uniqueRuc, "Bodega",
                    "Av. E2E 123", "987654321", adminEmail);
            String createdBanner = storesPage.getCreatedBannerText();
            String tempPassword = storesPage.getTempPassword();
            storesPage.waitForStoreCardVisible(uniqueRuc);
            storesPage.deactivateStore(uniqueRuc);
            storesPage.switchToInactiveTab();
            boolean visibleInInactive = storesPage.isStoreCardVisible(uniqueRuc);
            storesPage.reactivateStore(uniqueRuc);
            storesPage.switchToActiveTab();
            storesPage.waitForStoreCardVisible(uniqueRuc);

            // Assert
            assertThat(createdBanner).contains(adminEmail);
            assertThat(tempPassword).isNotBlank();
            assertThat(visibleInInactive).isTrue();
            assertThat(storesPage.isStoreCardVisible(uniqueRuc)).isTrue();
        }

        /**
         * Verifies active PEN BCRP rate caps remain intact and historical rate cap creation succeeds.
         */
        @Test
        void shouldVerifyActiveBcrpCapsAndPublishHistoricalCap() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            new ShellPage(driver).navigateSidebar("rate-caps");
            AdminRateCapsPage rateCapsPage = new AdminRateCapsPage(driver);
            rateCapsPage.waitForLoaded();
            int offsetDays = ThreadLocalRandom.current().nextInt(0, 300);
            LocalDate histStart = LocalDate.of(2024, 1, 1).plusDays(offsetDays);
            LocalDate histEnd = histStart.plusDays(15);

            // Act
            rateCapsPage.createRateCap(
                    "USD", "MORATORIA", "12.50",
                    histStart.toString(), histEnd.toString(), "BCRP Circular Historica E2E");

            // Assert
            assertThat(rateCapsPage.isCreatedBannerVisible()).isTrue();
            assertThat(rateCapsPage.isRateCapCardVisible("PEN", "COMPENSATORIA")).isTrue();
            assertThat(rateCapsPage.isRateCapCardVisible("PEN", "MORATORIA")).isTrue();
            assertThat(rateCapsPage.getRateCapsListText()).contains("114.68 %");
            assertThat(rateCapsPage.getRateCapsListText()).contains("17.20 %");
        }

        /**
         * Verifies System Admin can open and filter the immutable Audit Log view.
         */
        @Test
        void shouldOpenAndFilterAuditLogEntries() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            new ShellPage(driver).navigateSidebar("audit");
            AdminAuditPage auditPage = new AdminAuditPage(driver);
            auditPage.waitForLoaded();

            // Act
            auditPage.filter("CREAR_TIENDA", "TIENDA", "");

            // Assert
            assertThat(auditPage.hasAnyAuditRow()).isTrue();
            assertThat(auditPage.getAuditListText()).contains("CREAR_TIENDA");
            assertThat(auditPage.getAuditListText()).contains("TIENDA");
        }
    }

    /**
     * Negative validation tests for duplicate and malformed RUCs.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies submitting a duplicate RUC is rejected with a visible error alert.
         */
        @Test
        void shouldRejectDuplicateRucOnStoreCreation() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            AdminStoresPage storesPage = new AdminStoresPage(driver);
            storesPage.waitForLoaded();
            String uniqueEmail = "dup." + System.currentTimeMillis() + "@tienda.pe";

            // Act
            storesPage.createStore(
                    "10459281731", "Bodega Duplicada", "Bodega",
                    "Av. Test 123", "987654321", uniqueEmail);

            // Assert
            assertThat(storesPage.getFormErrorText()).contains("10459281731");
        }

        /**
         * Verifies submitting an invalid RUC length triggers a visible validation message.
         */
        @Test
        void shouldRejectInvalidRucLengthOnStoreCreation() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            AdminStoresPage storesPage = new AdminStoresPage(driver);
            storesPage.waitForLoaded();

            // Act
            storesPage.createStore(
                    "123", "Bodega Invalida", "Bodega",
                    "Av. Test 1", "999888777", "bad@tienda.pe");

            // Assert
            assertThat(storesPage.getRucValidationErrorText()).contains("11");
            assertThat(driver.getCurrentUrl()).contains("/admin/stores");
        }
    }

    /**
     * Neutral filtering and tab-switching tests on the stores list.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies switching between Active and Inactive tabs and searching for Bodega Don Jose.
         */
        @Test
        void shouldSwitchStoreTabsAndSearch() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));
            AdminStoresPage storesPage = new AdminStoresPage(driver);
            storesPage.waitForLoaded();

            // Act
            storesPage.switchToInactiveTab();
            boolean inactiveSeedVisible = storesPage.isStoreCardVisible("10405566778");
            storesPage.switchToActiveTab();
            storesPage.search("Don");
            storesPage.waitForStoreCardVisible("10459281731");

            // Assert
            assertThat(inactiveSeedVisible).isTrue();
            assertThat(storesPage.isStoreCardVisible("10459281731")).isTrue();
        }
    }
}
