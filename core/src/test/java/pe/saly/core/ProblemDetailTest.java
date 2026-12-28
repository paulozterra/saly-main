package pe.saly.core;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

/**
 * Every API error is an RFC 9457 ProblemDetail with its trace_code, never the exception's text (CHG-1131). Only a 500
 * has a code (INTERNAL_ERROR): no other error has a code in force in Saly's error catalog yet, and none is invented.
 */
@QuarkusTest
class ProblemDetailTest {

    private static final String PROBLEM = "application/problem+json";
    private static final String TRACE_CODE = "[0-9a-f]{8}";

    @Test
    void anUnknownPathIsANotFoundProblem() {
        given().basePath("")
                .when()
                .get("/api/does-not-exist")
                .then()
                .statusCode(404)
                .contentType(PROBLEM)
                .body("type", equalTo("about:blank"))
                .body("title", equalTo("Not Found"))
                .body("status", equalTo(404))
                .body("instance", equalTo("/api/does-not-exist"))
                .body("code", nullValue())
                .body("trace_code", matchesPattern(TRACE_CODE))
                .body("error_id", nullValue());
        System.out.println("PROBLEM_DETAIL:404:sin_code");
    }

    @Test
    void aWrongMethodKeepsItsStatus() {
        given().basePath("")
                .when()
                .post("/api/info")
                .then()
                .statusCode(405)
                .contentType(PROBLEM)
                .body("status", equalTo(405))
                .body("code", nullValue())
                .body("trace_code", matchesPattern(TRACE_CODE));
        System.out.println("PROBLEM_DETAIL:405:sin_code");
    }

    @Test
    void anUnexpectedFailureHidesTheException() {
        given().basePath("")
                .when()
                .get("/api/test-failure")
                .then()
                .statusCode(500)
                .contentType(PROBLEM)
                .body("title", equalTo("Internal Server Error"))
                .body("status", equalTo(500))
                .body("code", equalTo("INTERNAL_ERROR"))
                .body("trace_code", matchesPattern(TRACE_CODE))
                .body(not(containsString(FailingResource.SECRET)))
                .body(not(containsString("IllegalStateException")));
        System.out.println("PROBLEM_DETAIL:500:INTERNAL_ERROR");
    }

    @Test
    void healthKeepsItsOwnFormat() {
        given().basePath("")
                .when()
                .get("/api/q/health")
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("status", equalTo("UP"));
    }
}
