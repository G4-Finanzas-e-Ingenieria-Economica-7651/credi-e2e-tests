package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.CatalogPage;
import com.credi.e2e.pages.LoginPage;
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
            catalogPage.waitForProductCardVisible(code);
            String createdCardText = catalogPage.getProductCardText(code);
            boolean hasStockOrTax = catalogPage.hasStockOrTaxInputs();
            String scopeNote = catalogPage.getScopeNoteText();
            catalogPage.toggleProductStatus(code);
            catalogPage.waitForProductStatusText(code, "De baja");

            // Assert
            assertThat(successBanner).contains(code);
            assertThat(createdCardText).contains("Admite cuotas");
            assertThat(catalogPage.getProductCardText(code)).contains("De baja");
            assertThat(scopeNote).contains("No se controla stock ni impuestos");
            assertThat(hasStockOrTax).isFalse();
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
         * Verifies category filter chips and show-inactive checkbox hide and reveal deactivated products.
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
            catalogPage.filterCategory("Abarrotes");
            boolean abaVisibleInAbarrotes = catalogPage.awaitProductCardVisible("ABA-001");
            boolean lacHiddenInAbarrotes = catalogPage.awaitProductCardInvisible("LAC-003");
            catalogPage.filterCategory("Todos");
            boolean lacVisibleInTodos = catalogPage.awaitProductCardVisible("LAC-003");
            catalogPage.setShowInactive(false);
            boolean bebHiddenWhenUnchecked = catalogPage.awaitProductCardInvisible("BEB-010");
            catalogPage.setShowInactive(true);
            boolean bebVisibleWhenChecked = catalogPage.awaitProductCardVisible("BEB-010");

            // Assert
            assertThat(abaVisibleInAbarrotes).isTrue();
            assertThat(lacHiddenInAbarrotes).isTrue();
            assertThat(lacVisibleInTodos).isTrue();
            assertThat(bebHiddenWhenUnchecked).isTrue();
            assertThat(bebVisibleWhenChecked).isTrue();
        }
    }
}
