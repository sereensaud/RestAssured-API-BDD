package org.example.api.spec;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.example.utils.ConfigReader;

public class RequestSpecFactory {

    private RequestSpecFactory() {}

    public static RequestSpecification baseSpec() {
        String baseUrl = ConfigReader.getProperty("api.baseUrl");
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalStateException("api.baseUrl is missing in config.properties");
        }

        // Clean logging: request/response printed when validation fails
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();

        return new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setContentType(ContentType.JSON)
                .log(LogDetail.ALL)   // goes to console + your log file if console is captured
                .build();
    }

    public static RequestSpecification authSpec(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("Bearer token is missing/empty");
        }

        return new RequestSpecBuilder()
                .addRequestSpecification(baseSpec())
                .addHeader("Authorization", "Bearer " + token)
                .build();
    }
}
