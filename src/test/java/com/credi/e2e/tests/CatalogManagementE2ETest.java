package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.CatalogPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.PosPage;
import com.credi.e2e.pages.ShellPage;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for Store Product and Service Catalog management, pricing rules, and out-of-scope checks.
 */
@Order(3)
@DisplayName("3. Catalog Management E2E")
class CatalogManagementE2ETest extends BaseE2ETest {

    /**
     * Positive catalog creation, logical deactivation, and scope verification tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies creating an installment-enabled product, deactivating it, and confirming no stock/IGV inputs exist.
         */
        @Test
        void shouldCreateDeactivateProductAndAssertNoStockOrTaxInputs() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();
            String code = "E2E-" + ThreadLocalRandom.current().nextInt(10000, 99999);

            // Act
            catalogPage.createOrUpdateProduct(
                    code, "Unidad", "Producto E2E Test", "Abarrotes",
                    "MarcaE2E", "ProvE2E", "10.00", "12.00", true);
            String successBanner = catalogPage.getFormSuccessText();
            catalogPage.search(code);
            catalogPage.waitForProductCardVisible(code);
            String createdCardText = catalogPage.getProductCardText(code);
            boolean hasStockOrTax = catalogPage.hasStockOrTaxInputs();
            String scopeNote = catalogPage.getScopeNoteText();
            catalogPage.toggleProductStatus(code);
            catalogPage.filterStatus("BAJA");
            catalogPage.waitForProductStatusText(code, "De baja");

            // Assert
            assertThat(successBanner).contains(code);
            assertThat(createdCardText).contains("Admite cuotas");
            assertThat(catalogPage.getProductCardText(code)).contains("De baja");
            assertThat(scopeNote).contains("No se controla stock ni impuestos");
            assertThat(hasStockOrTax).isFalse();
        }

        /**
         * Verifies catalog status transitions (ACTIVO -> AGOTADO -> ACTIVO -> BAJA -> ACTIVO)
         * and confirms AGOTADO products are blocked from credit sale in POS.
         */
        @Test
        void shouldTransitionProductStatusesAndBlockAgotadoInPos() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);
            shellPage.navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();
            String code = "AGO-" + ThreadLocalRandom.current().nextInt(10000, 99999);

            // Act: Verify seeded BEB-003 in Agotados and blocked on POS
            catalogPage.filterStatus("AGOTADO");
            catalogPage.search("BEB-003");
            boolean beb003InAgotados = catalogPage.awaitProductCardVisible("BEB-003");
            String beb003Badge = catalogPage.getProductStatusBadgeText("BEB-003");
            catalogPage.clearSearch();
            catalogPage.filterStatus("ACTIVO");

            catalogPage.createOrUpdateProduct(
                    code, "Botella", "Bebida Transicion E2E", "Bebidas",
                    "MarcaAgo", "ProvAgo", "5.00", "5.50", true);
            catalogPage.search(code);
            catalogPage.waitForProductCardVisible(code);
            catalogPage.markProductAgotado(code);
            catalogPage.filterStatus("AGOTADO");
            catalogPage.waitForProductStatusText(code, "Agotado");
            String agotadoBadge = catalogPage.getProductStatusBadgeText(code);

            shellPage.navigateSidebar("pos");
            PosPage posPage = new PosPage(driver);
            posPage.waitForLoaded();
            posPage.filterSearch("BEB-003");
            boolean beb003PosBadge = posPage.isProductAgotadoBadgeVisible("BEB-003");
            boolean beb003AddEnabled = posPage.isAddProductEnabled("BEB-003");
            String beb003ButtonTitle = posPage.getAddProductButtonTitle("BEB-003");

            posPage.filterSearch(code);
            boolean customPosBadge = posPage.isProductAgotadoBadgeVisible(code);
            boolean customAddEnabled = posPage.isAddProductEnabled(code);

            shellPage.navigateSidebar("catalog");
            catalogPage.waitForLoaded();
            catalogPage.filterStatus("AGOTADO");
            catalogPage.search(code);
            catalogPage.waitForProductCardVisible(code);
            catalogPage.restockProduct(code);
            catalogPage.filterStatus("ACTIVO");
            catalogPage.waitForProductStatusText(code, "Activo");
            catalogPage.toggleProductStatus(code);
            catalogPage.filterStatus("BAJA");
            catalogPage.waitForProductStatusText(code, "De baja");
            catalogPage.toggleProductStatus(code);
            catalogPage.filterStatus("ACTIVO");
            catalogPage.waitForProductStatusText(code, "Activo");
            String reactivatedBadge = catalogPage.getProductStatusBadgeText(code);

            // Assert
            assertThat(beb003InAgotados).isTrue();
            assertThat(beb003Badge).isEqualTo("Agotado");
            assertThat(agotadoBadge).isEqualTo("Agotado");
            assertThat(beb003PosBadge).isTrue();
            assertThat(beb003AddEnabled).isFalse();
            assertThat(beb003ButtonTitle).contains("agotado");
            assertThat(customPosBadge).isTrue();
            assertThat(customAddEnabled).isFalse();
            assertThat(reactivatedBadge).isEqualTo("Activo");
        }
    }

    /**
     * Negative catalog validation tests for credit price and duplicate product code rules.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies credit price lower than cash price is rejected with a visible error banner.
         */
        @Test
        void shouldRejectCreditPriceLowerThanCashPrice() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();
            String code = "BAD-" + ThreadLocalRandom.current().nextInt(1000, 9999);

            // Act
            catalogPage.createOrUpdateProduct(
                    code, "Bolsa", "Precio Invalido E2E", "Abarrotes",
                    "MarcaTest", "ProvTest", "15.00", "10.00", true);

            // Assert
            assertThat(catalogPage.getFormErrorText()).containsIgnoringCase("mayor o igual");
        }

        /**
         * Verifies submitting a duplicate product code is rejected with a visible error alert.
         */
        @Test
        void shouldRejectDuplicateProductCode() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();

            // Act
            catalogPage.createOrUpdateProduct(
                    "ABA-001", "Bolsa", "Arroz Duplicado E2E", "Abarrotes",
                    "Costeno", "Norte", "20.00", "22.00", true);

            // Assert
            assertThat(catalogPage.getFormErrorText()).contains("ABA-001");
        }
    }

    /**
     * Neutral catalog filtering and inactive toggle tests.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies category filter chips and status filter tabs (ACTIVO, AGOTADO, BAJA, TODOS)
         * show matching products cleanly alongside 8-item pagination.
         */
        @Test
        void shouldFilterCatalogByCategoryAndShowInactiveToggle() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("catalog");
            CatalogPage catalogPage = new CatalogPage(driver);
            catalogPage.waitForLoaded();

            // Act
            boolean paginationVisible = catalogPage.isPaginationVisible();
            String pageIndicator = catalogPage.getPageIndicatorText();
            catalogPage.filterCategory("Abarrotes");
            boolean abaVisibleInAbarrotes = catalogPage.awaitProductCardVisible("ABA-001");
            boolean lacHiddenInAbarrotes = catalogPage.awaitProductCardInvisible("LAC-003");
            catalogPage.filterCategory("Todos");
            catalogPage.search("LAC-003");
            boolean lacVisibleInTodos = catalogPage.awaitProductCardVisible("LAC-003");
            catalogPage.clearSearch();

            catalogPage.filterStatus("ACTIVO");
            boolean bebHiddenInActivos = catalogPage.awaitProductCardInvisible("BEB-010");
            catalogPage.filterStatus("BAJA");
            boolean bebVisibleInBaja = catalogPage.awaitProductCardVisible("BEB-010");
            catalogPage.filterStatus("AGOTADO");
            boolean beb003VisibleInAgotados = catalogPage.awaitProductCardVisible("BEB-003");
            catalogPage.filterStatus("TODOS");
            catalogPage.search("BEB-010");
            boolean bebVisibleInAll = catalogPage.awaitProductCardVisible("BEB-010");

            // Assert
            assertThat(paginationVisible).isTrue();
            assertThat(pageIndicator).startsWith("Pagina 1 de");
            assertThat(abaVisibleInAbarrotes).isTrue();
            assertThat(lacHiddenInAbarrotes).isTrue();
            assertThat(lacVisibleInTodos).isTrue();
            assertThat(bebHiddenInActivos).isTrue();
            assertThat(bebVisibleInBaja).isTrue();
            assertThat(beb003VisibleInAgotados).isTrue();
            assertThat(bebVisibleInAll).isTrue();
        }
    }
}
