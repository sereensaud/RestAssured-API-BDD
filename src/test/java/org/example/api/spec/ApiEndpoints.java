package org.example.api.spec;

/**
 * Central place for all API endpoint paths.
 *
 * Why this class exists:
 * - Prevents hardcoding endpoint strings inside step definitions or clients.
 * - If backend paths change, update here only.
 * - Keeps feature files readable by using endpoint keys (LOGIN, AGENCY_CREATE, etc.).
 *
 * Important:
 * - Endpoint keys must match the string passed in feature files.
 * - Example: "LOGIN" → maps to public static final String LOGIN.
 */
public final class ApiEndpoints {

    private ApiEndpoints() {
        // Prevent instantiation (utility class pattern)
    }

    // -----------------------------
    // API Versioning (Optional)
    // -----------------------------

    private static final String API_V1 = "/api/v1";

    // -----------------------------
    // Auth Endpoints
    // -----------------------------

    public static final String LOGIN = API_V1 + "/auth/login";

    // -----------------------------
    // Agency Endpoints
    // -----------------------------

    public static final String AGENCY_CREATE = API_V1 + "/agencies/add";

    public static final String AGENCY_GET_BY_ID = API_V1 + "/agencies/{id}";
}
