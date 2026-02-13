// src/test/java/org/example/stepdefinitions/api/AgencyApiSteps.java
package org.example.stepdefinitions.api;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import org.example.api.assertions.ApiAssertions;
import org.example.api.client.AgencyClient;
import org.example.api.client.AuthClient;
import org.example.api.context.ApiContext;
import org.example.api.spec.ApiEndpoints;
import org.example.api.utils.JsonUtils;
import org.example.utils.ConfigReader;
import org.junit.Assert;

import java.lang.reflect.Field;
import java.util.*;

public class AgencyApiSteps {

    private final AuthClient authClient = new AuthClient();
    private final AgencyClient agencyClient = new AgencyClient();

    /**
     * Resolve an endpoint key (e.g., "LOGIN") into the actual path string defined in ApiEndpoints.
     *
     * Why:
     * - Keeps endpoint strings centralized in ONE place (ApiEndpoints).
     * - Feature files/steps can refer to "LOGIN" / "AGENCY_CREATE" instead of repeating URL paths.
     * - If the backend path changes, you update ApiEndpoints only.
     *
     * Note:
     * - This uses reflection to map the key -> public static final String field.
     * - If you prefer not to use reflection, you can replace this with a simple Map<String,String>.
     */
    private String resolveEndpoint(String endpointKey) {
        try {
            String key = endpointKey.trim().toUpperCase(Locale.ROOT);
            Field field = ApiEndpoints.class.getField(key);
            return (String) field.get(null);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Invalid endpoint key: " + endpointKey +
                            ". Valid keys are defined in ApiEndpoints (e.g., LOGIN, AGENCY_CREATE, AGENCY_GET_BY_ID).",
                    e
            );
        }
    }

    @Given("I set base API url")
    public void i_set_base_api_url() {
        // This step is a guard: fail fast if config is wrong.
        // It prevents confusing RestAssured errors later (like MalformedURLException).
        String base = ConfigReader.getProperty("api.baseUrl");

        Assert.assertNotNull("api.baseUrl missing in config.properties", base);
        Assert.assertTrue("api.baseUrl must start with http/https. Found: " + base,
                base.startsWith("http://") || base.startsWith("https://"));
    }

    // ---------------------------------------------------------------------
    // Request steps (no hardcoded endpoint paths here)
    // ---------------------------------------------------------------------

    @When("I send POST request to {string} endpoint with email {string} and password {string}")
    public void i_send_post_request_to_endpoint_with_email_and_password(String endpointKey, String email, String password) {
        String endpoint = resolveEndpoint(endpointKey);

        // Build payload as Map so RestAssured serializes it into JSON
        Map<String, Object> payload = new HashMap<>();
        payload.put("email", email);
        payload.put("password", password);

        // Save for debugging/report attachments if a scenario fails
        ApiContext.get().setLastEndpoint(endpoint);
        ApiContext.get().setLastRequestPayload(payload);

        // ✅ endpoint is passed to client (so it REALLY uses the key)
        Response response = authClient.login(endpoint, payload);
        ApiContext.get().setResponse(response);
    }

    @When("I send POST request to {string} endpoint without auth using:")
    public void i_send_post_request_without_auth_using(String endpointKey, DataTable dataTable) {
        String endpoint = resolveEndpoint(endpointKey);

        Map<String, Object> payload = agencyPayloadFrom(dataTable);

        ApiContext.get().setLastEndpoint(endpoint);
        ApiContext.get().setLastRequestPayload(payload);

        Response response = agencyClient.createWithoutAuth(endpoint, payload);
        ApiContext.get().setResponse(response);
    }

    @And("I send POST request to {string} endpoint with auth using:")
    public void i_send_post_request_with_auth_using(String endpointKey, DataTable dataTable) {
        String endpoint = resolveEndpoint(endpointKey);

        String token = ApiContext.get().getToken();
        Assert.assertNotNull("Token missing in context. Did you store token from login response?", token);

        Map<String, Object> payload = agencyPayloadFrom(dataTable);

        // Store expected values (what we sent) so we can validate GET-by-id response later
        ApiContext.get().setCreatedAgencyPayload(toStringMap(payload));

        ApiContext.get().setLastEndpoint(endpoint);
        ApiContext.get().setLastRequestPayload(payload);

        Response response = agencyClient.createWithAuth(endpoint, token, payload);
        ApiContext.get().setResponse(response);
    }

    @When("I send GET request to {string} endpoint with stored id and auth")
    public void i_send_get_request_to_endpoint_with_stored_id_and_auth(String endpointKey) {
        String endpoint = resolveEndpoint(endpointKey);

        String token = ApiContext.get().getToken();
        Integer id = ApiContext.get().getAgencyId();

        Assert.assertNotNull("Token missing in context", token);
        Assert.assertNotNull("Agency id missing in context (did create succeed?)", id);

        ApiContext.get().setLastEndpoint(endpoint);
        ApiContext.get().setLastRequestPayload(Map.of("id", id));

        Response response = agencyClient.getById(endpoint, token, id);
        ApiContext.get().setResponse(response);
    }

    // ---------------------------------------------------------------------
    // Reusable validation / extraction steps
    // ---------------------------------------------------------------------

    @Then("response status code should be {int}")
    public void response_status_code_should_be(Integer expected) {
        ApiAssertions.assertStatusCode(ApiContext.get().getResponse(), expected);
    }

    @Then("response should contain message {string}")
    public void response_should_contain_message(String expectedMessage) {
        ApiAssertions.assertMessage(ApiContext.get().getResponse(), expectedMessage);
    }

    @And("I store access token from response")
    public void i_store_access_token_from_response() {
        Response response = ApiContext.get().getResponse();
        ApiAssertions.assertTokenPresent(response);

        String token = JsonUtils.getString(response, "tokens.access.token");
        ApiContext.get().setToken(token);
    }

    @And("I store agency id from response")
    public void i_store_agency_id_from_response() {
        Response response = ApiContext.get().getResponse();
        Assert.assertNotNull("Response is null", response);

        Integer id = JsonUtils.getInt(response, "agency.id");
        Assert.assertNotNull("Agency id is null - create likely failed", id);

        ApiContext.get().setAgencyId(id);
    }

    @Then("agency response should match created values")
    public void agency_response_should_match_created_values() {
        Response response = ApiContext.get().getResponse();
        Map<String, String> expected = ApiContext.get().getCreatedAgencyPayload();
        ApiAssertions.assertAgencyMatches(response, expected);
    }

    // ---------------------------------------------------------------------
    // Helpers: DataTable -> payload map + placeholder replacement
    // ---------------------------------------------------------------------

    private Map<String, Object> agencyPayloadFrom(DataTable dt) {
        // Supports BOTH formats:
        // 1) With headers: | field | value |
        // 2) Without headers: | name | YOUR_NAME |
        List<List<String>> raw = dt.asLists(String.class);
        Map<String, Object> payload = new HashMap<>();

        boolean hasHeader = raw.size() > 0
                && raw.get(0).size() >= 2
                && raw.get(0).get(0).toLowerCase().contains("field")
                && raw.get(0).get(1).toLowerCase().contains("value");

        int start = hasHeader ? 1 : 0;

        for (int i = start; i < raw.size(); i++) {
            List<String> row = raw.get(i);
            if (row.size() < 2) continue;

            String key = row.get(0).trim();
            String val = replacePlaceholders(row.get(1).trim());
            payload.put(key, val);
        }

        return payload;
    }

    private String replacePlaceholders(String value) {
        // Read from config so tests are configurable and do not require code changes
        String name = ConfigReader.getProperty("api.testName");
        String email = ConfigReader.getProperty("api.testEmail");

        if (name == null || name.trim().isEmpty()) name = "YOUR_NAME";
        if (email == null || email.trim().isEmpty()) email = "YOUR_EMAIL";

        // Support multiple common placeholder styles to reduce feature-file strictness
        return value
                .replace("{YOUR_NAME}", name)
                .replace("YOUR_NAME", name)
                .replace("{{yourName}}", name)
                .replace("{YOUR_EMAIL}", email)
                .replace("YOUR_EMAIL", email)
                .replace("{{yourEmail}}", email);
    }

    private Map<String, String> toStringMap(Map<String, Object> obj) {
        Map<String, String> out = new HashMap<>();
        for (Map.Entry<String, Object> e : obj.entrySet()) {
            out.put(e.getKey(), String.valueOf(e.getValue()));
        }
        return out;
    }
}
