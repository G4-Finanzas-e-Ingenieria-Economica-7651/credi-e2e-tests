package com.credi.e2e.tests;

import com.credi.e2e.base.BaseE2ETest;
import com.credi.e2e.config.E2EConfig;
import com.credi.e2e.pages.DemoConsolePage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end tests for the hidden presenter console ({@code /demo}): demo key validation, step
 * navigation, automatic restore points and the confirmed "Reiniciar demo" action. Runs last because
 * restoring resets the database to seed data; the class also resets it afterwards via the API.
 */
@Order(14)
@DisplayName("14. Demo Presenter Console E2E")
class DemoConsoleE2ETest extends BaseE2ETest {

    private static final String DEMO_KEY = System.getProperty(
            "credi.demoKey", System.getenv("CREDI_DEMO_KEY"));
    private static final String STEP_2_TITLE = "Cartera y Exigible hoy";

    /**
     * Safety net: leaves the database at seed data after the whole suite, even if a test aborted
     * before its own UI reset. Best effort; the UI scenario already performs a reset.
     *
     * @throws InterruptedException if the HTTP request is interrupted
     */
    @AfterAll
    static void resetDatabaseToSeed() throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2EConfig.getApiUrl() + "/api/demo/reset"))
                .timeout(Duration.ofSeconds(90))
                .header("X-Demo-Key", DEMO_KEY)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        try {
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as("demo reset status").isIn(200, 404);
        } catch (IOException ex) {
            throw new IllegalStateException("Demo reset request failed", ex);
        }
    }

    /**
     * Positive verification of the console presenter flow.
     */
    @Nested
    @Order(1)
    @DisplayName("GoodPathTests")
    class GoodPathTests {
        /**
         * Verifies key setup, server readiness, collapsed step drawer by default, clickable term chips,
         * Glosario tab search, forward navigation saving restore point paso-2, jumping back from the
         * step list and a confirmed reset that leaves the console on step 1.
         */
        @Test
        void shouldNavigateSaveRestorePointJumpBackAndResetDemoWithConfirmation() {
            // Arrange
            String expectedToday = LocalDate.now(ZoneId.of("America/Lima"))
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            open("/demo");
            DemoConsolePage console = new DemoConsolePage(driver);
            console.waitForLoaded();
            // Act
            boolean listOpenInitially = console.isStepListOpen();
            String duration = driver.findElement(By.cssSelector("[data-testid=demo-timer]")).getText();
            String pace = driver.findElement(By.cssSelector("[data-testid=demo-timer-pace]")).getText();
            console.openStepList();
            driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
            By listTrigger = By.cssSelector("[data-testid=demo-list-btn]");
            wait.until(d -> d.switchTo().activeElement().equals(d.findElement(listTrigger)));
            console.setDemoKey(DEMO_KEY);
            console.waitForServerReady();
            console.waitForKeyValidated();
            String systemDate = console.getSystemDateText();
            console.advanceToStep(2);
            console.waitForStepCounterStartingWith("Paso 2 de 16");
            String counterAtStep2 = console.getStepCounterText();
            String titleAtStep2 = console.getStepTitle();
            console.clickTermChip(0);
            String termPanelText = console.getTermPanelText();
            console.openStepList();
            console.waitForCheckpointMarker(2);
            boolean checkpointSaved = console.hasCheckpointMarker(2);
            console.jumpToStep(1);
            console.waitForStepCounterStartingWith("Paso 1 de 16");
            console.closeStepList();
            console.openGlossaryTab();
            console.searchGlossary("TCEA");
            String glossaryText = console.getGlossaryResultsText();
            console.openMainTab();
            console.clickReset();
            String confirmMessage = console.getConfirmMessage();
            console.acceptConfirmation();
            String toast = console.waitForToastContaining("Base restaurada");
            // Assert
            assertThat(listOpenInitially).isFalse();
            assertThat(duration).isEqualTo("00:00 / 20:00");
            assertThat(pace).isEqualTo("En ritmo");
            assertThat(systemDate).isEqualTo(expectedToday);
            assertThat(counterAtStep2).isEqualTo("Paso 2 de 16");
            assertThat(titleAtStep2).isEqualTo(STEP_2_TITLE);
            assertThat(termPanelText).isNotBlank();
            assertThat(checkpointSaved).isTrue();
            assertThat(glossaryText).contains("TCEA");
            assertThat(confirmMessage).contains("datos originales");
            assertThat(toast).contains("recárgala (F5)");
            assertThat(console.getStepCounterText()).startsWith("Paso 1 de 16");
        }
    }

    /**
     * Negative verification of the demo key handling.
     */
    @Nested
    @Order(2)
    @DisplayName("BadPathTests")
    class BadPathTests {
        /**
         * Verifies a wrong demo key is rejected with the "Clave inválida" message.
         */
        @Test
        void shouldShowInvalidKeyMessageWhenDemoKeyIsWrong() {
            // Arrange
            open("/demo");
            DemoConsolePage console = new DemoConsolePage(driver);
            console.waitForLoaded();
            // Act
            console.setDemoKey("clave-incorrecta-e2e");
            String message = console.waitForKeyMessage();
            // Assert
            assertThat(message).isEqualTo("Clave inválida");
        }
    }
}
