// src/test/java/org/example/api/assertions/ApiAssertions.java
package org.example.api.assertions;

import io.restassured.response.Response;
import org.apache.log4j.Logger;
import org.example.api.utils.JsonUtils;
import org.junit.Assert;

import java.util.Map;

/**
 * Centralized assertion utility class for API validations.
 *
 * Why this class exists:
 * - Keeps step definitions clean (no assertion clutter in steps)
 * - Centralizes validation logic
 * - Ensures consistent failure handling
 * - Adds structured debug logging when failures occur
 *
 * Design Principle:
 * Steps = WHAT we do
 * Assertions = HOW we validate
 * Logging = WHY it failed (debug support)
 */
public class ApiAssertions {

    // Utility class pattern — prevent instantiation
    private ApiAssertions() {}

    // Dedicated logger for assertion failures
    // We only log when something fails (avoid log noise)
    private static final Logger logger = Logger.getLogger(ApiAssertions.class);

    /**
     * Validates response "message" field.
     *
     * Used for:
     * - Invalid credentials
     * - Auth failure
     * - Validation errors
     */
    public static void assertMessage(Response response, String expectedMessage) {

        Assert.assertNotNull("Response is null", response);

        String actual = JsonUtils.getString(response, "message");

        // Log detailed info ONLY if mismatch occurs
        if (!expectedMessage.equals(actual)) {
            logger.error("Message assertion failed.\n"
                    + "Expected: " + expectedMessage + "\n"
                    + "Actual: " + actual + "\n"
                    + "Status: " + response.statusCode() + "\n"
                    + "Body:\n" + JsonUtils.pretty(response));
        }

        Assert.assertEquals("Message mismatch!", expectedMessage, actual);
    }

    /**
     * Validates HTTP status code.
     *
     * Explicit validation gives:
     * - Better failure trace
     * - More control in debugging
     */
    public static void assertStatusCode(Response response, int expectedStatus) {

        Assert.assertNotNull("Response is null", response);

        int actualStatus = response.statusCode();

        // Only log when mismatch happens
        if (actualStatus != expectedStatus) {
            logger.error("Status code assertion failed.\n"
                    + "Expected: " + expectedStatus + "\n"
                    + "Actual: " + actualStatus + "\n"
                    + "Body:\n" + JsonUtils.pretty(response));
        }

        Assert.assertEquals("Status code mismatch!", expectedStatus, actualStatus);
    }

    /**
     * Validates login success by ensuring access token exists.
     *
     * We don't rely only on 200 status because:
     * - Token could be missing
     * - Structure could be malformed
     */
    public static void assertTokenPresent(Response response) {

        Assert.assertNotNull("Response is null", response);

        String token = JsonUtils.getString(response, "tokens.access.token");

        if (token == null || token.trim().isEmpty()) {
            logger.error("Token validation failed.\n"
                    + "Token was null or empty.\n"
                    + "Status: " + response.statusCode() + "\n"
                    + "Body:\n" + JsonUtils.pretty(response));
        }

        Assert.assertNotNull("Token is null - login likely failed", token);
        Assert.assertFalse("Token is empty - login likely failed", token.trim().isEmpty());
    }

    /**
     * Validates agency response matches original payload.
     *
     * Backend inconsistency:
     * - POST returns { "agency": {...} }
     * - GET returns  { "response": {...} }
     *
     * We dynamically detect the correct root object.
     * If structure is unexpected, we fail fast with full response logged.
     */
    public static void assertAgencyMatches(Response response, Map<String, String> expected) {

        Assert.assertNotNull("Response is null", response);
        Assert.assertNotNull("Expected map is null", expected);

        String root;

        // Detect correct root dynamically
        if (JsonUtils.getString(response, "agency.name") != null) {
            root = "agency";
        }
        else if (JsonUtils.getString(response, "response.name") != null) {
            root = "response";
        }
        else {
            logger.error("Unexpected response structure.\n"
                    + "Neither 'agency' nor 'response' found.\n"
                    + "Body:\n" + JsonUtils.pretty(response));

            Assert.fail("Unexpected response structure. Full response logged.");
            return;
        }

        String actualName = JsonUtils.getString(response, root + ".name");
        String actualAddress = JsonUtils.getString(response, root + ".address");
        String actualPhone = JsonUtils.getString(response, root + ".phone");
        String actualEmail = JsonUtils.getString(response, root + ".email");

        boolean mismatch =
                !expected.get("name").equals(actualName) ||
                        !expected.get("address").equals(actualAddress) ||
                        !expected.get("phone").equals(actualPhone) ||
                        !expected.get("email").equals(actualEmail);

        if (mismatch) {
            logger.error("Agency data mismatch.\n"
                    + "Expected: " + expected + "\n"
                    + "Actual: {name=" + actualName
                    + ", address=" + actualAddress
                    + ", phone=" + actualPhone
                    + ", email=" + actualEmail + "}\n"
                    + "Status: " + response.statusCode() + "\n"
                    + "Body:\n" + JsonUtils.pretty(response));
        }

        Assert.assertEquals("Agency name mismatch", expected.get("name"), actualName);
        Assert.assertEquals("Agency address mismatch", expected.get("address"), actualAddress);
        Assert.assertEquals("Agency phone mismatch", expected.get("phone"), actualPhone);
        Assert.assertEquals("Agency email mismatch", expected.get("email"), actualEmail);
    }
}
