// src/test/java/org/example/api/utils/JsonUtils.java
package org.example.api.utils;

import io.restassured.response.Response;

/**
 * Utility class for extracting values from API responses.
 *
 * Why this class exists:
 * - Avoid repeating response.jsonPath().getXXX() everywhere.
 * - Centralize null safety checks.
 * - Improve readability in step definitions and assertions.
 *
 * Design principle:
 * - Thin abstraction over RestAssured JsonPath.
 * - Fail fast if Response is null.
 * - Keep it lightweight and stateless.
 */
public class JsonUtils {

    /**
     * Private constructor to prevent instantiation.
     * This is a pure utility class with static methods.
     */
    private JsonUtils() {}

    /**
     * Extracts a String value from JSON response using JsonPath expression.
     *
     * @param response RestAssured response object
     * @param path     JsonPath expression (e.g., "tokens.access.token")
     * @return String value from JSON
     *
     * Example:
     * getString(response, "message")
     */
    public static String getString(Response response, String path) {
        validateResponse(response);
        return response.jsonPath().getString(path);
    }

    /**
     * Extracts an Integer value from JSON response.
     *
     * Useful for:
     * - Extracting IDs
     * - Status codes embedded in body
     */
    public static Integer getInt(Response response, String path) {
        validateResponse(response);
        return response.jsonPath().getInt(path);
    }

    /**
     * Extracts a Boolean value from JSON response.
     *
     * Useful when validating flags like:
     * - success
     * - isActive
     * - verified
     */
    public static Boolean getBoolean(Response response, String path) {
        validateResponse(response);
        return response.jsonPath().getBoolean(path);
    }

    /**
     * Returns a pretty-printed JSON string of the response body.
     *
     * Used mainly for:
     * - Debugging
     * - Logging
     * - Attaching response to test reports
     *
     * If response is null, returns string "null"
     * instead of throwing exception (used in failure reporting).
     */
    public static String pretty(Response response) {
        if (response == null) return "null";
        return response.asPrettyString();
    }

    /**
     * Internal validation helper.
     *
     * Why separate method?
     * - Avoid repeating null checks
     * - Keep methods clean
     */
    private static void validateResponse(Response response) {
        if (response == null) {
            throw new IllegalArgumentException("Response is null. API call likely failed or was not executed.");
        }
    }
}
