package pe.saly.core.shared.infrastructure;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * El mapeador de errores de la API: toda excepción sale como {@link ProblemDetail} (STD-BEQ-11, CHG-1131).
 *
 * <p>Un error de HTTP conserva su estado; cualquier otra excepción es un 500 {@code INTERNAL_ERROR}. Los 5xx van al log
 * con su {@code trace_code}; la respuesta nunca lleva la traza ni el mensaje de la excepción.
 *
 * <p>Los demás errores salen sin {@code code}: el catálogo de errores de Saly aún no tiene códigos vigentes para ellos, y
 * los códigos no se inventan (D2). Cuando la Fase 1 los publique, se asignan aquí.
 */
public class ProblemExceptionMappers {

    private static final Logger LOG = Logger.getLogger(ProblemExceptionMappers.class);
    private static final String TYPE = "about:blank";
    private static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    @ServerExceptionMapper
    public RestResponse<ProblemDetail> mapHttpError(WebApplicationException error, UriInfo uri) {
        return problem(error.getResponse().getStatus(), uri, error);
    }

    @ServerExceptionMapper
    public RestResponse<ProblemDetail> mapUnexpected(Exception error, UriInfo uri) {
        return problem(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), uri, error);
    }

    private static RestResponse<ProblemDetail> problem(int status, UriInfo uri, Exception error) {
        String traceCode =
                HexFormat.of().toHexDigits(ThreadLocalRandom.current().nextInt());
        if (status >= 500) {
            LOG.errorf(error, "trace_code=%s status=%d", traceCode, status);
        }
        Response.StatusType reason = Response.Status.fromStatusCode(status);
        String title = reason == null ? "HTTP " + status : reason.getReasonPhrase();
        String instance = uri.getRequestUri().getPath();
        String code = status == Response.Status.INTERNAL_SERVER_ERROR.getStatusCode() ? INTERNAL_ERROR : null;
        var body = new ProblemDetail(TYPE, title, status, null, instance, code, traceCode);
        return RestResponse.ResponseBuilder.<ProblemDetail>create(status)
                .entity(body)
                .type(ProblemDetail.MEDIA_TYPE)
                .build();
    }
}
