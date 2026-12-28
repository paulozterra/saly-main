package pe.saly.core;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.ServiceUnavailableException;
import org.eclipse.microprofile.openapi.annotations.Operation;

/** Only in tests: operations that fail with a message that must never reach the response. */
@Path("/test-failure")
public class FailingResource {

    static final String SECRET = "SELECT * FROM accounts";

    @GET
    @Operation(hidden = true)
    public String fail() {
        throw new IllegalStateException(SECRET);
    }

    @GET
    @Path("/unavailable")
    @Operation(hidden = true)
    public String unavailable() {
        throw new ServiceUnavailableException(SECRET);
    }
}
