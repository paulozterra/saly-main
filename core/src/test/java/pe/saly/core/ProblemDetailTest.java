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
 * Every API error is an RFC 9457 ProblemDetail with its trace_code, never the exception's text (CHG-1131). Codes are
 * provisional drafts of Saly's error catalog: SALY-SYS-TEMP for 500 and 503; no draft fits the others, and none is
 * invented.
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
                .body("code", equalTo("SALY-SYS-TEMP"))
                .body("trace_code", matchesPattern(TRACE_CODE))
                .body(not(containsString(FailingResource.SECRET)))
                .body(not(containsString("IllegalStateException")));
        System.out.println("PROBLEM_DETAIL:500:SALY-SYS-TEMP");
    }

    @Test
    void anUnavailableServiceIsATemporaryProblem() {
        given().basePath("")
                .when()
                .get("/api/test-failure/unavailable")
                .then()
                .statusCode(503)
                .contentType(PROBLEM)
                .body("code", equalTo("SALY-SYS-TEMP"))
                .body("trace_code", matchesPattern(TRACE_CODE))
                .body(not(containsString(FailingResource.SECRET)));
        System.out.println("PROBLEM_DETAIL:503:SALY-SYS-TEMP");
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
