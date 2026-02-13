package org.example.hooks;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.restassured.response.Response;
import org.apache.log4j.Logger;
import org.apache.log4j.MDC;
import org.example.api.context.ApiContext;
import org.example.base.BaseTest;
import org.example.driver.DriverManager;
import org.example.utils.ScreenshotUtil;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.UUID;

public class Hooks {

    private static final Logger logger = Logger.getLogger(Hooks.class);

    // ObjectMapper is used to attach request payloads as JSON instead of Map.toString()
    // RestAssured brings Jackson on classpath already (as you saw in your run logs).
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private static final String LOG_FILE_PATH = "logs/test.log";

    private final ScreenshotUtil screenshotUtil = new ScreenshotUtil();
    private final BaseTest baseTest = new BaseTest();

    @Before("@ui")
    public void beforeUiScenario(Scenario scenario) {
        // Each scenario gets a unique run id so logs can be filtered per scenario.
        String runId = UUID.randomUUID().toString();
        MDC.put("RUN_ID", runId);

        logger.info("========== Starting UI Scenario: " + scenario.getName() + " ================");
        logger.info("RUN_ID=" + runId);

        new File("logs").mkdirs();
        new File("logs/screenshot").mkdirs();

        // Browser should only be initialized for UI tagged tests.
        // API-only scenarios should never start a WebDriver.
        if (DriverManager.getDriver() == null) {
            baseTest.initializeBrowser();
            logger.info("Browser initialized from Hooks (@ui).");
        }
    }

    @After("@ui")
    public void afterUiScenario(Scenario scenario) {
        WebDriver driver = DriverManager.getDriver();

        try {
            if (scenario.isFailed()) {
                scenario.log("UI Scenario failed. Capturing screenshot and attaching logs.");

                // Attach screenshot to report (this is what interviewers usually check)
                if (driver != null) {
                    byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                    scenario.attach(screenshot, "image/png", "Failure Screenshot");

                    // Also keep a local file copy for debugging/troubleshooting.
                    String safeName = safeFileName(scenario.getName());
                    screenshotUtil.takeScreenshot(driver, safeName);
                }

                // Attach only scenario-specific logs (filtered by RUN_ID)
                attachScenarioLogsIfExists(scenario);
            }
        } finally {
            DriverManager.quitDriver();
            logger.info("=== Finished UI Scenario: " + scenario.getName() + " ===");

            // Clean up MDC so next scenario doesn't reuse the same RUN_ID
            MDC.remove("RUN_ID");
        }
    }

    @Before("@api")
    public void beforeApiScenario(Scenario scenario) {
        String runId = UUID.randomUUID().toString();
        MDC.put("RUN_ID", runId);

        logger.info("========== Starting API Scenario: " + scenario.getName() + " ================");
        logger.info("RUN_ID=" + runId);

        new File("logs").mkdirs(); // ensure exists for api-only runs
        ApiContext.clear();
    }

    @After("@api")
    public void afterApiScenario(Scenario scenario) {
        try {
            if (scenario.isFailed()) {
                scenario.log("API Scenario failed. Attaching request/response + logs.");

                // Endpoint / payload / response are saved in ApiContext by step definitions
                String endpoint = ApiContext.get().getLastEndpoint();
                Object payload = ApiContext.get().getLastRequestPayload();
                Response response = ApiContext.get().getResponse();

                if (endpoint != null) {
                    scenario.attach(endpoint.getBytes(StandardCharsets.UTF_8), "text/plain", "Endpoint");
                }

                // Attach payload as pretty JSON (more readable than Map.toString())
                if (payload != null) {
                    attachPayloadAsJsonOrFallback(scenario, payload);
                }

                if (response != null) {
                    scenario.attach(String.valueOf(response.statusCode()).getBytes(StandardCharsets.UTF_8),
                            "text/plain", "Status Code");
                    scenario.attach(response.asPrettyString().getBytes(StandardCharsets.UTF_8),
                            "application/json", "Response Body");
                }

                // Attach only scenario-specific logs (filtered by RUN_ID)
                attachScenarioLogsIfExists(scenario);
            }
        } finally {
            logger.info("=== Finished API Scenario: " + scenario.getName() + " ===");
            ApiContext.clear();
            MDC.remove("RUN_ID");
        }
    }

    /**
     * Attaches request payload as JSON to the Cucumber report.
     * If payload isn't JSON-serializable, falls back to raw toString().
     */
    private void attachPayloadAsJsonOrFallback(Scenario scenario, Object payload) {
        try {
            String json = MAPPER.writeValueAsString(payload);
            scenario.attach(json.getBytes(StandardCharsets.UTF_8), "application/json", "Request Payload");
        } catch (Exception e) {
            scenario.attach(payload.toString().getBytes(StandardCharsets.UTF_8), "text/plain", "Request Payload (raw)");
            logger.warn("Payload could not be serialized to JSON. Attached raw toString().", e);
        }
    }

    /**
     * Attaches only the portion of logs that belong to the current scenario.
     *
     * How it works:
     * - We write RUN_ID into MDC in @Before.
     * - log4j pattern prints [%X{RUN_ID}] in every line.
     * - Here we filter log file lines containing that RUN_ID.
     */
    private void attachScenarioLogsIfExists(Scenario scenario) {
        File logFile = new File(LOG_FILE_PATH);
        if (!logFile.exists()) return;

        String runId = String.valueOf(MDC.get("RUN_ID"));
        if (runId == null || runId.trim().isEmpty()) {
            // fallback to attaching full log if RUN_ID is missing (should not happen)
            attachFullLogFile(scenario, logFile);
            return;
        }

        try (BufferedReader br = Files.newBufferedReader(logFile.toPath(), StandardCharsets.UTF_8)) {
            StringBuilder sb = new StringBuilder();
            String line;
            String token = "[" + runId + "]"; // matches pattern [%X{RUN_ID}]
            while ((line = br.readLine()) != null) {
                if (line.contains(token)) {
                    sb.append(line).append(System.lineSeparator());
                }
            }

            if (sb.length() > 0) {
                scenario.attach(sb.toString().getBytes(StandardCharsets.UTF_8), "text/plain", "Execution Logs (scenario)");
            } else {
                // If filtering returns nothing, attach full logs (better than attaching nothing)
                attachFullLogFile(scenario, logFile);
            }
        } catch (IOException e) {
            logger.error("Failed to attach scenario logs", e);
        }
    }

    private void attachFullLogFile(Scenario scenario, File logFile) {
        try {
            byte[] logBytes = Files.readAllBytes(logFile.toPath());
            scenario.attach(logBytes, "text/plain", "Execution Logs (full)");
        } catch (IOException e) {
            logger.error("Failed to attach full log file", e);
        }
    }

    /**
     * Converts scenario names into safe file names for screenshots.
     * Removes characters that can break Windows paths.
     */
    private String safeFileName(String name) {
        if (name == null) return "scenario";
        return name
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "_")
                .replaceAll("[^a-z0-9_\\-]", "");
    }
}
