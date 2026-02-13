// src/test/java/org/example/api/client/AgencyClient.java
package org.example.api.client;

import io.restassured.response.Response;
import org.example.api.spec.RequestSpecFactory;

import java.util.Map;

import static io.restassured.RestAssured.given;

public class AgencyClient {

    /**
     * Create agency WITHOUT auth.
     *
     * Why endpoint is a param:
     * - Prevent hardcoding "/api/v1/agencies/add" inside the client.
     * - Makes the client reusable if endpoint changes or you add more create-like endpoints.
     */
    public Response createWithoutAuth(String endpoint, Map<String, Object> payload) {
        return given()
                .spec(RequestSpecFactory.baseSpec())
                .body(payload)
                .when()
                .post(endpoint)
                .then()
                .extract()
                .response();
    }

    /**
     * Create agency WITH auth.
     *
     * Why token isn't handled in steps:
     * - Steps should describe behavior ("with auth") and keep HTTP mechanics inside the client/spec factory.
     * - RequestSpecFactory.authSpec(token) is the single place that builds the Authorization header.
     */
    public Response createWithAuth(String endpoint, String token, Map<String, Object> payload) {
        return given()
                .spec(RequestSpecFactory.authSpec(token))
                .body(payload)
                .when()
                .post(endpoint)
                .then()
                .extract()
                .response();
    }

    /**
     * GET agency by ID (with auth).
     *
     * Why endpoint is a param:
     * - Avoid hardcoding "/api/v1/agencies/{id}" in the client.
     * - Allows a single method to be used for any "{id}" style endpoint.
     */
    public Response getById(String endpoint, String token, int id) {
        return given()
                .spec(RequestSpecFactory.authSpec(token))
                .pathParam("id", id)     // binds to {id} in the endpoint path template
                .when()
                .get(endpoint)
                .then()
                .extract()
                .response();
    }
}
