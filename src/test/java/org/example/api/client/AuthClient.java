// src/test/java/org/example/api/client/AuthClient.java
package org.example.api.client;

import io.restassured.response.Response;
import org.example.api.spec.RequestSpecFactory;

import java.util.Map;

import static io.restassured.RestAssured.given;

public class AuthClient {

    /**
     * Sends a login request to the provided endpoint.
     *
     * Why this exists:
     * - We don't want step-definitions to hardcode URL paths like "/api/v1/auth/login".
     * - We also don't want this client to hardcode ApiEndpoints.LOGIN internally.
     * - The endpoint is passed in, so the feature file/steps decide *which* endpoint to hit,
     *   while the client stays a reusable "HTTP sender" for auth-related calls.
     */
    public Response login(String endpoint, Map<String, Object> payload) {
        return given()
                .spec(RequestSpecFactory.baseSpec())  // base URL + JSON content type + logging behavior
                .body(payload)                        // Map will be serialized to JSON (Jackson/Gson must be on classpath)
                .when()
                .post(endpoint)                       // Endpoint is dynamic
                .then()
                .extract()
                .response();
    }
}
