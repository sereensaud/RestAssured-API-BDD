package org.example.api.context;

import io.restassured.response.Response;
import java.util.HashMap;
import java.util.Map;

/**
 * ApiContext acts as a shared state container for API test execution.
 *
 * Why this exists:
 * - Cucumber step definitions are stateless by default.
 * - API flows (login → create → getById) require passing data between steps.
 * - We must store values like token, response, agencyId across steps safely.
 *
 * Design choice:
 * - ThreadLocal is used to ensure isolation between parallel test executions.
 * - Each scenario/thread gets its own independent ApiContext instance.
 *
 * This prevents data leakage when tests are executed in parallel.
 */
public class ApiContext {

    /**
     * ThreadLocal ensures that each running test thread
     * has its own ApiContext instance.
     *
     * This is critical for:
     * - Parallel execution
     * - Avoiding cross-test data contamination
     */
    private static final ThreadLocal<ApiContext> CTX =
            ThreadLocal.withInitial(ApiContext::new);

    /**
     * Generic storage map for scenario-scoped data.
     *
     * Why a Map?
     * - Flexible
     * - Allows adding new stored objects without changing class structure
     * - Avoids creating too many fields for every stored variable
     */
    private final Map<String, Object> data = new HashMap<>();

    /**
     * Returns the ApiContext instance for the current thread.
     */
    public static ApiContext get() {
        return CTX.get();
    }

    /**
     * Clears the ThreadLocal context.
     *
     * Important:
     * Must be called after each scenario (@After hook)
     * to prevent memory leaks and stale data reuse.
     */
    public static void clear() {
        CTX.remove();
    }

    /**
     * Generic setter for storing arbitrary objects in context.
     */
    public void set(String key, Object value) {
        data.put(key, value);
    }

    /**
     * Generic getter with type casting.
     *
     * Suppressed warning because casting is controlled internally.
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        return (T) data.get(key);
    }

    // ------------------------------------------------------------------
    // Strongly-typed helper methods for common test data
    // ------------------------------------------------------------------

    /**
     * Stores the latest API response.
     * Used by assertion steps.
     */
    public void setResponse(Response response) {
        set("response", response);
    }

    public Response getResponse() {
        return get("response");
    }

    /**
     * Stores authentication token extracted from login response.
     */
    public void setToken(String token) {
        set("token", token);
    }

    public String getToken() {
        return get("token");
    }

    /**
     * Stores created agency ID for later GET validation.
     */
    public void setAgencyId(Integer id) {
        set("agencyId", id);
    }

    public Integer getAgencyId() {
        return get("agencyId");
    }

    /**
     * Stores the payload used during agency creation.
     *
     * Why?
     * - After GET by id, we validate returned fields
     *   against originally submitted values.
     */
    public void setCreatedAgencyPayload(Map<String, String> payload) {
        set("createdAgencyPayload", payload);
    }

    public Map<String, String> getCreatedAgencyPayload() {
        return get("createdAgencyPayload");
    }

    /**
     * Stores last endpoint called.
     *
     * Used for:
     * - Failure debugging
     * - Reporting in Hooks
     */
    public void setLastEndpoint(String endpoint) {
        set("lastEndpoint", endpoint);
    }

    public String getLastEndpoint() {
        return get("lastEndpoint");
    }

    /**
     * Stores last request payload.
     *
     * Used for:
     * - Debugging
     * - Attaching to Cucumber report on failure
     */
    public void setLastRequestPayload(Object payload) {
        set("lastRequestPayload", payload);
    }

    public Object getLastRequestPayload() {
        return get("lastRequestPayload");
    }
}
