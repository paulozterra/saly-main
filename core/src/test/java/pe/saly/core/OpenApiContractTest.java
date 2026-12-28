package pe.saly.core;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The contract the app publishes: exactly the operations the code has, today only GET /api/info, each with its
 * ProblemDetail error response (CHG-1131).
 */
@QuarkusTest
class OpenApiContractTest {

    @Test
    void theContractHasOnlyTheInfoOperation() {
        Map<String, Map<String, Object>> paths = given().basePath("")
                .queryParam("format", "json")
                .when()
                .get("/api/q/openapi")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("paths");
        System.out.println(
                "OPENAPI_PATHS:" + paths.keySet() + ":" + paths.get("/api/info").keySet());
        assertEquals(List.of("/api/info"), List.copyOf(paths.keySet()));
        assertEquals(List.of("get"), List.copyOf(paths.get("/api/info").keySet()));
    }

    @Test
    void everyOperationDeclaresItsErrorsAsProblemDetail() {
        JsonPath contract = given().basePath("")
                .queryParam("format", "json")
                .when()
                .get("/api/q/openapi")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath();
        String ref = contract.getString(
                "paths.'/api/info'.get.responses.default.content.'application/problem+json'.schema.$ref");
        Map<String, Object> properties = contract.getMap("components.schemas.ProblemDetail.properties");
        System.out.println("OPENAPI_ERRORS:" + ref + ":" + properties.keySet());
        assertEquals("#/components/schemas/ProblemDetail", ref);
        assertTrue(properties.keySet().containsAll(List.of("type", "title", "status", "code", "trace_code")));
        assertEquals(
                List.of("type", "title", "status", "code", "trace_code"),
                contract.getList("components.schemas.ProblemDetail.required"));
    }
}
