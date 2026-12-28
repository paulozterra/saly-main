package pe.saly.core;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.openapi.annotations.Operation;

/** Only in tests: an operation that fails with a message that must never reach the response. */
@Path("/test-failure")
public class FailingResource {

    static final String SECRET = "SELECT * FROM accounts";

    @GET
    @Operation(hidden = true)
    public String fail() {
        throw new IllegalStateException(SECRET);
    }
}
