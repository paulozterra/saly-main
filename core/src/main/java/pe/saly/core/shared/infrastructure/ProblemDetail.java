package pe.saly.core.shared.infrastructure;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Cuerpo de todo error de la API: {@code ProblemDetail} de RFC 9457 (decisión del owner, CHG-1131).
 *
 * <p>Además de los miembros del RFC lleva {@code code}, el código de texto del error, y {@code trace_code}, la
 * referencia que se muestra al usuario y queda en el log (D2, STD-API-04). {@code code} falta mientras el error no tenga
 * un código vigente en el catálogo de errores. Nunca lleva el id interno del error, la
 * traza ni el mensaje de la excepción. {@code detail} queda vacío mientras falte el texto visible de la Fase 1.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProblemDetail(
        String type,
        String title,
        int status,
        String detail,
        String instance,
        String code,
        @JsonProperty("trace_code") String traceCode) {

    /** Tipo de contenido de RFC 9457. */
    public static final String MEDIA_TYPE = "application/problem+json";
}
