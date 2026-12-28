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
 * <p>Un error de HTTP conserva su estado; cualquier otra excepción es un 500. Los 5xx van al log con su
 * {@code trace_code}; la respuesta nunca lleva la traza ni el mensaje de la excepción.
 *
 * <p><b>Códigos provisionales</b> (decisión del owner, 28/12/2026): se usan los del catálogo de errores de Saly aunque
 * sigan en borrador, solo donde su significado coincide claramente con el error. {@code SALY-SYS-TEMP} ("inconveniente
 * temporal") cubre el 500 y el 503. Los demás errores salen sin {@code code}, porque ningún borrador les corresponde y
 * los códigos no se inventan (D2). Se revisan cuando la Fase 1 los publique como vigentes.
 */
public class ProblemExceptionMappers {

    private static final Logger LOG = Logger.getLogger(ProblemExceptionMappers.class);
    private static final String TYPE = "about:blank";
    private static final String SYSTEM_TEMPORARY = "SALY-SYS-TEMP";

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
        var body = new ProblemDetail(TYPE, title, status, null, instance, codeFor(status), traceCode);
        return RestResponse.ResponseBuilder.<ProblemDetail>create(status)
                .entity(body)
                .type(ProblemDetail.MEDIA_TYPE)
                .build();
    }

    /** El código provisional del catálogo de Saly que corresponde al estado, o ninguno. */
    private static String codeFor(int status) {
        return switch (status) {
            case 500, 503 -> SYSTEM_TEMPORARY;
            default -> null;
        };
    }
}
