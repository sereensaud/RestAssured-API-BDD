// src/test/java/org/example/utils/ScreenshotUtil.java (CHANGED)
package org.example.utils;

import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.openqa.selenium.*;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ScreenshotUtil {

    private static final Logger logger = Logger.getLogger(ScreenshotUtil.class);

    /**
     * Captures a screenshot and stores it under logs/screenshot/.
     *
     * Why this exists when we already attach screenshots to Cucumber:
     * - Cucumber attachments are great for reports (Allure / Cucumber Report).
     * - Local screenshots are great for debugging and sharing raw evidence if needed.
     *
     * To avoid overwriting between retries/reruns, we always include a timestamp.
     */
    public void takeScreenshot(WebDriver driver, String scenarioName) {
        try {
            File srcFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);

            // Timestamp ensures uniqueness even if the same scenario fails multiple times.
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());

            // scenarioName is sanitized in Hooks before calling this method
            File destFile = new File("logs/screenshot/" + scenarioName + "_" + timestamp + ".png");

            FileUtils.copyFile(srcFile, destFile);
            logger.info("Screenshot saved to: " + destFile.getAbsolutePath());
        } catch (IOException e) {
            logger.error("Failed to capture screenshot", e);
        } catch (WebDriverException e) {
            // WebDriverException can happen if browser crashes / session is invalid
            logger.error("WebDriver failed while taking screenshot", e);
        }
    }
}
