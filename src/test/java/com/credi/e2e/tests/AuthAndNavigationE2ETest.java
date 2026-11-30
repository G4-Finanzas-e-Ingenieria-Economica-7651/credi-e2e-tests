package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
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
 * E2E tests for Unified Multi-Profile Login, role-isolated navigation, route guards, and logout.
 */
@Order(1)
@DisplayName("1. Auth & Navigation E2E")
class AuthAndNavigationE2ETest extends BaseE2ETest {

    /**
     * Positive authentication and role-scoped dashboard navigation tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies System Admin login lands exclusively on the admin dashboard with admin navigation.
         */
        @Test
        void shouldLoginAsSystemAdminAndLandOnAdminDashboard() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            ShellPage shellPage = new ShellPage(driver);

            // Act
            loginPage.loginAs("admin", "admin@credi.pe", "AdminCredi2026!");
            wait.until(d -> d.getCurrentUrl().contains("/admin/"));

            // Assert
            assertThat(driver.getCurrentUrl()).contains("/admin/");
            assertThat(shellPage.isSidebarItemVisible("stores")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("users")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("rate-caps")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("audit")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("pos")).isFalse();
            assertThat(shellPage.isSidebarItemVisible("account")).isFalse();
        }

        /**
         * Verifies Store Admin login lands exclusively on the store dashboard with store navigation.
         */
        @Test
        void shouldLoginAsStoreAdminAndLandOnStoreDashboard() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            ShellPage shellPage = new ShellPage(driver);

            // Act
            loginPage.loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));

            // Assert
            assertThat(driver.getCurrentUrl()).contains("/store/");
            assertThat(shellPage.isSidebarItemVisible("clients")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("pos")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("accounts")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("collections")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("catalog")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("simulator")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("cutoffs")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("stores")).isFalse();
            assertThat(shellPage.isSidebarItemVisible("account")).isFalse();
        }

        /**
         * Verifies Client login lands exclusively on the client portal with client-only navigation.
         */
        @Test
        void shouldLoginAsClientAndLandOnClientDashboard() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            ShellPage shellPage = new ShellPage(driver);

            // Act
            loginPage.loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));

            // Assert
            assertThat(driver.getCurrentUrl()).contains("/client/");
            assertThat(shellPage.isSidebarItemVisible("account")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("purchases")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("payments")).isTrue();
            assertThat(shellPage.isSidebarItemVisible("pos")).isFalse();
            assertThat(shellPage.isSidebarItemVisible("stores")).isFalse();
        }
    }

    /**
     * Negative authentication, profile mismatch, and route protection tests.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies error banner is shown when submitting a wrong password.
         */
        @Test
        void shouldShowErrorOnWrongPassword() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);

            // Act
            loginPage.loginAs("store", "admin@donjose.pe", "WrongPass123!");

            // Assert
            assertThat(loginPage.getErrorBannerText()).isNotBlank();
            assertThat(driver.getCurrentUrl()).contains("/login");
        }

        /**
         * Verifies login rejects valid credentials submitted under the wrong profile selector.
         */
        @Test
        void shouldRejectMismatchedProfileSelector() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);

            // Act
            loginPage.loginAs("client", "admin@donjose.pe", "TiendaDonJose2026!");

            // Assert
            assertThat(loginPage.getErrorBannerText()).containsIgnoringCase("perfil");
            assertThat(driver.getCurrentUrl()).contains("/login");
        }

        /**
         * Verifies direct URL navigation by a client to store or admin routes redirects cleanly to client home.
         */
        @Test
        void shouldBlockClientDirectAccessToStoreAndAdminUrls() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("client", "maria.mendoza", "ClienteMaria2026!");
            wait.until(d -> d.getCurrentUrl().contains("/client/"));
            String[] forbiddenRoutes = {"/store/pos", "/admin/stores", "/tienda/ventas", "/admin/tiendas"};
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

        /**
         * Verifies inline validation errors when submitting an empty login form.
         */
        @Test
        void shouldShowValidationErrorsWhenFieldsEmpty() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            loginPage.waitForLoaded();

            // Act
            loginPage.submit();

            // Assert
            assertThat(loginPage.isIdentifierErrorVisible()).isTrue();
            assertThat(loginPage.isPasswordErrorVisible()).isTrue();
            assertThat(driver.getCurrentUrl()).contains("/login");
        }
    }

    /**
     * Logout token clearing and Help Center modal tests.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies logout clears the stored JWT token and redirects back to login.
         */
        @Test
        void shouldClearAuthTokenAndRedirectOnLogout() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            ShellPage shellPage = new ShellPage(driver);

            // Act
            shellPage.logout();

            // Assert
            assertThat(driver.getCurrentUrl()).contains("/login");
            assertThat(getStoredAuthToken()).isNull();
        }

        /**
         * Verifies opening and closing the Help Center modal from the login screen.
         */
        @Test
        void shouldOpenAndCloseHelpCenterFromLogin() {
            // Arrange
            open("/login");
            LoginPage loginPage = new LoginPage(driver);
            ShellPage shellPage = new ShellPage(driver);
            loginPage.waitForLoaded();

            // Act
            loginPage.openHelpCenter();
            shellPage.selectHelpTab("client");
            shellPage.closeHelpCenter();

            // Assert
            assertThat(driver.getCurrentUrl()).contains("/login");
        }
    }
}
