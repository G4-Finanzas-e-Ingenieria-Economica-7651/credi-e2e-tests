package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.pages.ClientFormPage;
import com.credi.e2e.pages.ClientsListPage;
import com.credi.e2e.pages.LoginPage;
import com.credi.e2e.pages.ShellPage;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E tests for Client Credit Registration, live TEM calculation, BCRP caps, Ley 27291 consent,
 * and contextual field help popovers.
 */
@Order(4)
@DisplayName("4. Client Registration & Help E2E")
class ClientRegistrationAndHelpE2ETest extends BaseE2ETest {

    /**
     * Positive client registration, live rate preview, and contextual help tests.
     */
    @Nested
    @DisplayName("GoodPathTests")
    class GoodPathTests {

        /**
         * Verifies TEM updates across effective/nominal inputs, contextual help opens/closes, and new client appears.
         */
        @Test
        void shouldExerciseTemPreviewHelpPopoversAndRegisterClient() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            new ShellPage(driver).navigateSidebar("clients");
            ClientsListPage listPage = new ClientsListPage(driver);
            listPage.waitForLoaded();
            listPage.clickNewClient();

            ClientFormPage formPage = new ClientFormPage(driver);
            formPage.waitForLoaded();
            String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));
            String username = "cli.e2e." + dni;

            // Act
            formPage.fillIdentity("DNI", dni, "Lucia", "Torres", "987123456", "Jr. Lima 456", username);
            formPage.fillCreditTerms("PEN", "1200", "6", "18.50", "3.50", true);
            String effectiveTem = formPage.getCompTemValue();
            formPage.selectCompRateType("nominal");
            formPage.selectCompPeriod("MENSUAL");
            formPage.selectCompCapitalization("cada 30");
            formPage.setCompRatePercent("2.00");
            String nominalTem = formPage.getCompTemValue();
            formPage.selectCompRateType("efectiva");
            formPage.selectCompPeriod("ANUAL");
            formPage.setCompRatePercent("18.50");

            formPage.openFieldHelp("client-dni");
            String dniHelpText = formPage.getFieldHelpPopoverText("client-dni");
            formPage.closeFieldHelp("client-dni");

            formPage.openFieldHelp("client-comp-value");
            String rateHelpText = formPage.getFieldHelpPopoverText("client-comp-value");
            formPage.closeFieldHelp("client-comp-value");

            formPage.submit();
            String createdBanner = formPage.getCreatedBannerText();
            String tempPassword = formPage.getTempPassword();
            formPage.clickGoToList();
            listPage.waitForLoaded();
            listPage.search(dni);

            // Assert
            assertThat(effectiveTem).contains("1.4245748");
            assertThat(nominalTem).isNotEqualTo(effectiveTem);
            assertThat(dniHelpText).contains("8 dígitos");
            assertThat(rateHelpText).contains("BCRP");
            assertThat(createdBanner).contains("Lucia Torres");
            assertThat(tempPassword).isNotBlank();
            assertThat(listPage.hasAnyClientCard()).isTrue();
            assertThat(driver.getPageSource()).contains(dni);
            assertThat(driver.getPageSource()).contains("S/ 1,200.00");
        }
    }

    /**
     * Negative validation tests for BCRP cap breaches and missing Ley 27291 electronic consent.
     */
    @Nested
    @DisplayName("BadPathTests")
    class BadPathTests {

        /**
         * Verifies rates exceeding the active BCRP cap are rejected with a visible error banner.
         */
        @Test
        void shouldRejectRateExceedingBcrpCap() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            open("/store/clients/new");
            ClientFormPage formPage = new ClientFormPage(driver);
            formPage.waitForLoaded();
            String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));

            // Act
            formPage.fillIdentity("DNI", dni, "Pedro", "Vega", "999222333", "Av. Grau 200", "pedro." + dni);
            formPage.fillCreditTerms("PEN", "500", "3", "120.00", "3.50", true);
            String bcrpStatus = formPage.getCompBcrpStatus();
            formPage.submit();

            // Assert
            assertThat(bcrpStatus).contains("Supera el tope BCRP");
            assertThat(formPage.getFormErrorText()).containsIgnoringCase("tope");
        }

        /**
         * Verifies submitting without Ley 27291 electronic consent displays required consent errors.
         */
        @Test
        void shouldRequireLaw27291Consent() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            open("/store/clients/new");
            ClientFormPage formPage = new ClientFormPage(driver);
            formPage.waitForLoaded();
            String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));

            // Act
            formPage.fillIdentity("DNI", dni, "Ana", "Lopez", "999111222", "Av. Sol 100", "ana." + dni);
            formPage.fillCreditTerms("PEN", "500", "3", "35", "10", false);
            formPage.submit();

            // Assert
            assertThat(formPage.isLaw27291ErrorVisible()).isTrue();
            assertThat(formPage.getFormErrorText()).contains("Ley 27291");
            assertThat(driver.getCurrentUrl()).contains("/store/clients/new");
        }
    }

    /**
     * Boundary rate acceptance tests matching the exact BCRP statutory cap.
     */
    @Nested
    @DisplayName("NeutralPathTests")
    class NeutralPathTests {

        /**
         * Verifies rates equal to the exact BCRP ceiling (114.68% comp and 17.20% mora) are accepted cleanly.
         */
        @Test
        void shouldAcceptRatesEqualToExactBcrpCap() {
            // Arrange
            open("/login");
            new LoginPage(driver).loginAs("store", "admin@donjose.pe", "TiendaDonJose2026!");
            wait.until(d -> d.getCurrentUrl().contains("/store/"));
            open("/store/clients/new");
            ClientFormPage formPage = new ClientFormPage(driver);
            formPage.waitForLoaded();
            String dni = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));

            // Act
            formPage.fillIdentity("DNI", dni, "Sofia", "Quispe", "987650001", "Jr. Union 55", "sofia." + dni);
            formPage.fillCreditTerms("PEN", "600", "3", "114.68", "17.20", true);
            String compStatus = formPage.getCompBcrpStatus();
            String moraStatus = formPage.getMoraBcrpStatus();
            formPage.submit();

            // Assert
            assertThat(compStatus).contains("Dentro del tope BCRP");
            assertThat(moraStatus).contains("Mora dentro del tope BCRP");
            assertThat(formPage.getCreatedBannerText()).contains("Sofia Quispe");
        }
    }
}
